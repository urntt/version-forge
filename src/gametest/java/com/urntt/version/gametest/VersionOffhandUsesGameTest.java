package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionHandsGameTest.click;
import static com.urntt.version.gametest.VersionHandsGameTest.describe;
import static com.urntt.version.gametest.VersionHandsGameTest.expect;
import static com.urntt.version.gametest.VersionHandsGameTest.hold;
import static com.urntt.version.gametest.VersionHandsGameTest.look;
import static com.urntt.version.gametest.VersionHandsGameTest.setLeftHanded;
import static com.urntt.version.gametest.VersionHandsGameTest.use;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBeg;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.storage.MapData;

/** What else in the game knows of the item in the offhand, and of the main hand. */
final class VersionOffhandUsesGameTest implements ClientGameTest {
	private static final int NOTICE_TICKS = 3;
	private static final int DRAW_TICKS = 25;
	private static final int STEER_TICKS = 40;
	private static final int MAP_TICKS = 200;
	private static final int OTHER_SLOT = 9;
	private static final int SKY = -90;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		new Course(context).stand(0.5, GROUND, 0.5, 0.0F);
		Settings.choose(context, Features.OFFHAND, GameVersion.V26_4_1);
		checkArrows(context);
		checkSearches(context);
		checkAnimals(context);
		checkPig(context);
		checkWrittenBook(context);
		checkMap(context);
		checkMainHand(context);
		context.leaveWorld();
	}

	private static void checkArrows(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(OTHER_SLOT, new ItemStack(Items.arrow, 5)));
		hold(context, new ItemStack(Items.bow), new ItemStack(Items.arrow, 3));
		look(context, SKY);
		use(context, DRAW_TICKS);
		context.releaseKey(settings -> settings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		expect(context, "1 bow@1 | 2 arrow", "the arrows in the offhand should be shot first");
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(OTHER_SLOT, null));
	}

	private static void checkSearches(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 3));
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			check(player.inventory.hasItem(Items.apple) && player.inventory.hasItemStack(new ItemStack(Items.apple)),
					"whoever looks for an item should find that in the offhand");
			check(!player.inventory.hasItem(Items.bone) && !player.inventory.hasItemStack(new ItemStack(Items.bone)), "there should be no bone");
		});
	}

	/** Cows follow wheat, and wolves beg for bones. */
	private static void checkAnimals(final ClientGameTestContext context) {
		check(!isFollowed(context, new ItemStack(Items.stick), new ItemStack(Items.apple)), "a cow should not follow an apple");
		check(isFollowed(context, new ItemStack(Items.wheat), null), "a cow should follow wheat");
		check(isFollowed(context, new ItemStack(Items.stick), new ItemStack(Items.wheat)), "a cow should follow wheat in the offhand");
		check(!isBegged(context, new ItemStack(Items.stick), new ItemStack(Items.apple)), "a wolf should not beg for an apple");
		check(isBegged(context, new ItemStack(Items.bone), null), "a wolf should beg for a bone");
		check(isBegged(context, new ItemStack(Items.stick), new ItemStack(Items.bone)), "a wolf should beg for a bone in the offhand");
	}

	private static boolean isFollowed(final ClientGameTestContext context, final ItemStack main, final ItemStack offhand) {
		hold(context, main, offhand);
		return context.computeOnServer(server -> {
			EntityCow cow = new EntityCow(world(server));
			cow.setPosition(0.5, GROUND, 3.5);
			return new EntityAITempt(cow, 1.0, Items.wheat, false).shouldExecute();
		});
	}

	private static boolean isBegged(final ClientGameTestContext context, final ItemStack main, final ItemStack offhand) {
		hold(context, main, offhand);
		return context.computeOnServer(server -> {
			EntityWolf wolf = new EntityWolf(world(server));
			wolf.setPosition(0.5, GROUND, 3.5);
			return new EntityAIBeg(wolf, 8.0F).shouldExecute();
		});
	}

	/** A pig runs where the stick points, and a click makes it faster and wears the stick down. */
	private static void checkPig(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.carrot_on_a_stick));
		int id = context.computeOnServer(server -> {
			EntityPig pig = new EntityPig(world(server));
			pig.setPosition(0.5, GROUND, 0.5);
			pig.setSaddled(true);
			// A pig that has never walked by itself has no speed to carry anyone with.
			pig.setAIMoveSpeed((float) pig.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
			world(server).spawnEntityInWorld(pig);
			player(server).mountEntity(pig);
			check(pig.canBeSteered(), "a stick in the offhand should steer a pig");
			return pig.getEntityId();
		});
		GameRuleValues.waitForServer(context, STEER_TICKS);
		context.runOnServer(server -> {
			EntityPig pig = (EntityPig) world(server).getEntityByID(id);
			double way = Math.hypot(pig.posX - 0.5, pig.posZ - 0.5);
			LOGGER.info("The pig ran {} blocks", way);
			check(way > 0.5, "the pig should run");
			ItemStack stick = Offhand.get(player(server));
			check(describe(stick).equals("1 carrot_on_a_stick"), "the stick should still be in the offhand, not " + describe(stick));
			player(server).mountEntity(null);
			pig.setDead();
		});
	}

	private static void checkWrittenBook(final ClientGameTestContext context) {
		ItemStack book = new ItemStack(Items.written_book);
		book.setTagCompound(new NBTTagCompound());
		NBTTagList pages = new NBTTagList();
		pages.appendTag(new NBTTagString("{\"text\":\"Left\"}"));
		book.getTagCompound().setTag("pages", pages);
		book.getTagCompound().setString("title", "Title");
		book.getTagCompound().setString("author", "Author");
		click(context, "a written book", new ItemStack(Items.stick), book, SKY, "1 stick | 1 written_book");
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiScreenBook), "the written book should open");
		context.runOnClient(client -> client.displayGuiScreen(null));
	}

	/** Players only learn what is on a map that they hold. */
	private static void checkMap(final ClientGameTestContext context) {
		ItemStack map = context.computeOnServer(server -> {
			ItemStack stack = new ItemStack(Items.filled_map, 1, world(server).getUniqueDataId("map"));
			MapData data = new MapData("map_" + stack.getMetadata());
			world(server).setItemData(data.mapName, data);
			data.scale = 0;
			data.calculateMapCenter(player(server).posX, player(server).posZ, data.scale);
			data.markDirty();
			return stack;
		});
		hold(context, new ItemStack(Items.stick), map);
		for (int ticks = 0; !context.computeOnClient(client -> {
			MapData data = (MapData) client.theWorld.loadItemData(MapData.class, "map_" + map.getMetadata());
			boolean isDrawn = false;
			for (int i = 0; data != null && i < data.colors.length; i++) {
				isDrawn |= data.colors[i] != 0;
			}
			return isDrawn;
		}); ticks++) {
			check(ticks < MAP_TICKS, "a map in the offhand should show where the player is");
			context.waitTick();
		}
	}

	private static void checkMainHand(final ClientGameTestContext context) {
		check(!isLeftHanded(context), "players should be right-handed at first");
		context.runOnClient(client -> setLeftHanded(true));
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		check(isLeftHanded(context), "the server should learn of the main hand");
		context.runCommand("kill @p");
		context.waitFor("the end", client -> client.currentScreen instanceof GuiGameOver);
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("another life", client -> client.thePlayer.getHealth() > 0.0F && client.currentScreen == null);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		check(isLeftHanded(context), "the server should still know it after a respawn");
		context.runOnClient(client -> setLeftHanded(false));
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		check(!isLeftHanded(context), "the server should learn that the main hand changed back");
		context.runOnServer(server -> world(server).getEntities(Entity.class, entity -> !(entity instanceof EntityPlayerMP)).forEach(Entity::setDead));
		LOGGER.info("Bows, animals, books, and maps know the offhand");
	}

	private static boolean isLeftHanded(final ClientGameTestContext context) {
		return context.computeOnServer(server -> ((TwoHandedPlayer) player(server)).version$isLeftHanded());
	}
}
