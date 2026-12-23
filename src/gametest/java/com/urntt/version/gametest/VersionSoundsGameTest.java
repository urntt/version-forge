package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.world.WorldEvent;

/** Checks when putting on armor is heard, for the player and for others, and which sound it has. */
final class VersionSoundsGameTest implements ClientGameTest {
	private static final String SOUND = "item.armor.equip_";
	/** Enough for the server's answer to arrive. */
	private static final int ANSWER_TICKS = 5;
	/** After the client has known an entity for this long, a change of its armor is no longer its first armor. */
	private static final int KNOWN_TICKS = 10;
	private static final int FEET = 0;
	private static final int LEGS = 1;
	private static final int CHEST = 2;
	private static final int HEAD = 3;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		wear(context, HEAD, new ItemStack(Items.leather_helmet), "");
		Settings.choose(context, Features.ARMOR_SOUNDS, GameVersion.V26_4_1);
		checkOwnArmor(context);
		checkRespawn(context);
		checkLateInventory(context);
		checkJoin(context);
		checkArmorOfOthers(context);
		Settings.choose(context, Features.ARMOR_SOUNDS, GameVersion.VANILLA);
		context.leaveWorld();
	}

	private static void checkOwnArmor(final ClientGameTestContext context) {
		wear(context, HEAD, null, "");
		wear(context, HEAD, new ItemStack(Items.leather_helmet), "leather");
		wear(context, CHEST, new ItemStack(Items.chainmail_chestplate), "chain");
		wear(context, LEGS, new ItemStack(Items.iron_leggings), "iron");
		wear(context, FEET, new ItemStack(Items.golden_boots), "gold");
		wear(context, HEAD, new ItemStack(Items.diamond_helmet), "diamond");
		wear(context, HEAD, new ItemStack(Item.getItemFromBlock(Blocks.pumpkin)), "generic");
		wear(context, HEAD, new ItemStack(Items.skull), "generic");
		// What is only worn out by hits was not put on, but another piece of the same kind was.
		wear(context, HEAD, new ItemStack(Items.iron_helmet), "iron");
		wear(context, HEAD, new ItemStack(Items.iron_helmet, 1, 5), "");
		wear(context, HEAD, new ItemStack(Items.iron_helmet, 1, 4), "iron");
		ItemStack enchanted = new ItemStack(Items.iron_helmet, 1, 4);
		enchanted.addEnchantment(Enchantment.protection, 1);
		wear(context, HEAD, enchanted, "iron");
		// Only a command gets it there.
		wear(context, HEAD, new ItemStack(Items.iron_boots), "");
		context.runCommand("gamemode spectator @a");
		context.waitFor("the player to be a spectator", client -> client.thePlayer.isSpectator());
		wear(context, HEAD, new ItemStack(Items.iron_helmet), "");
		context.runCommand("gamemode survival @a");
		context.waitFor("the player to be back", client -> !client.thePlayer.isSpectator());
	}

	/** Changes the player's armor on the server and checks what the client plays. */
	private static void wear(final ClientGameTestContext context, final int piece, final ItemStack stack, final String expected) {
		PlayedSounds.take(context);
		context.runOnServer(server -> player(server).inventory.armorInventory[piece] = stack);
		context.waitFor("the player to wear " + stack,
				client -> ItemStack.areItemStacksEqual(client.thePlayer.getCurrentArmor(piece), stack));
		waitForAnswer(context, ANSWER_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		LOGGER.info("Putting on {} sounds like \"{}\"", stack, heard);
		check(heard.equals(expected), "putting on " + stack + " should sound like \"" + expected + "\", was \"" + heard + "\"");
	}

	/** After a respawn, the player still wears the armor and has not put it on. */
	private static void checkRespawn(final ClientGameTestContext context) {
		context.runCommand("gamerule keepInventory true");
		EntityPlayerSP before = context.computeOnClient(client -> client.thePlayer);
		context.runCommand("kill @a");
		context.waitFor("the player's death", client -> client.thePlayer.getHealth() <= 0.0F);
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("the player's respawn", client -> client.thePlayer != before && client.thePlayer.getCurrentArmor(LEGS) != null);
		context.setScreen(() -> null);
		waitForAnswer(context, ANSWER_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		check(heard.isEmpty(), "a respawn should not sound like putting on armor, was \"" + heard + "\"");
		wear(context, LEGS, new ItemStack(Items.golden_leggings), "gold");
	}

	/** Until the server has sent the player's whole inventory after they joined, no change to it is putting something on. */
	private static void checkLateInventory(final ClientGameTestContext context) {
		context.runOnClient(client -> ClientProxy.armorSounds().onWorldUnload(new WorldEvent.Unload(client.theWorld)));
		wear(context, CHEST, new ItemStack(Items.diamond_chestplate), "");
		context.runOnServer(server -> player(server).sendContainerToPlayer(player(server).inventoryContainer));
		waitForAnswer(context, ANSWER_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		check(heard.isEmpty(), "the player's inventory should not sound like putting on armor, was \"" + heard + "\"");
		wear(context, CHEST, new ItemStack(Items.golden_chestplate), "gold");
	}

	/** What a player wears when they join a server was not put on. */
	private static void checkJoin(final ClientGameTestContext context) {
		// The client does not hear of the last piece, so what it knows about the armor is outdated when it joins again.
		context.runOnClient(client -> client.getNetHandler().getNetworkManager().disableAutoRead());
		context.runOnServer(server -> player(server).inventory.armorInventory[CHEST] = new ItemStack(Items.diamond_chestplate));
		context.leaveWorld();
		PlayedSounds.take(context);
		context.reopenWorld();
		context.waitFor("the diamond chestplate", client -> {
			ItemStack stack = client.thePlayer.getCurrentArmor(CHEST);
			return stack != null && stack.getItem() == Items.diamond_chestplate;
		});
		waitForAnswer(context, ANSWER_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		check(heard.isEmpty(), "joining should not sound like putting on armor, was \"" + heard + "\"");
		wear(context, CHEST, new ItemStack(Items.golden_chestplate), "gold");
	}

	private static void checkArmorOfOthers(final ClientGameTestContext context) {
		EntityPigZombie zombie = context.computeOnServer(server -> {
			EntityPigZombie entity = new EntityPigZombie(world(server));
			entity.setNoAI(true);
			entity.setPosition(player(server).posX + 3.0, player(server).posY, player(server).posZ);
			entity.setCurrentItemOrArmor(1 + HEAD, new ItemStack(Items.iron_helmet));
			world(server).spawnEntityInWorld(entity);
			return entity;
		});
		context.waitFor("the zombie", client -> client.theWorld.getEntityByID(zombie.getEntityId()) != null);
		waitForAnswer(context, KNOWN_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		check(heard.isEmpty(), "armor that a new entity wears should not be heard, was \"" + heard + "\"");
		equip(context, zombie, CHEST, new ItemStack(Items.diamond_chestplate), "diamond");
		equip(context, zombie, CHEST, new ItemStack(Items.diamond_chestplate, 1, 5), "");
		equip(context, zombie, CHEST, null, "");
		context.runOnServer(server -> zombie.setSilent(true));
		equip(context, zombie, CHEST, new ItemStack(Items.diamond_chestplate), "");
		context.runOnServer(server -> world(server).removeEntity(zombie));
	}

	private static void equip(final ClientGameTestContext context, final EntityPigZombie zombie, final int piece, final ItemStack stack,
			final String expected) {
		context.runOnServer(server -> zombie.setCurrentItemOrArmor(1 + piece, stack));
		waitForAnswer(context, ANSWER_TICKS);
		String heard = PlayedSounds.takeNames(context, SOUND);
		LOGGER.info("A zombie that puts on {} sounds like \"{}\"", stack, heard);
		check(heard.equals(expected), "a zombie that puts on " + stack + " should sound like \"" + expected + "\", was \"" + heard + "\"");
	}
}
