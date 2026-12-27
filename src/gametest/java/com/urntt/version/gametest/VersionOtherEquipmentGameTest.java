package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.hand.Hands;
import com.urntt.version.client.hud.ActiveEffects;
import com.urntt.version.client.hud.AttributeLines;
import com.urntt.version.client.hud.EffectPictures;
import com.urntt.version.client.sound.ArmorSounds;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.combat.OtherEquipment;
import com.urntt.version.combat.WeaponDamage;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import com.urntt.version.potion.PotionItems;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.EnumHelper;
import org.lwjgl.opengl.GL11;

/** Checks that the weapons and the armor of other mods follow the chosen versions once their mods tell about them. */
final class VersionOtherEquipmentGameTest implements ClientGameTest {
	private static final String SOUND = "item.armor.equip_";
	private static final int SPLASH_HEALING = 16453;
	private static final int SPLASH_SLOWNESS = 16394;
	/** A bit that 1.8.9 has no use for. */
	private static final int OTHER_MODS_POTION = 256;
	private static final int GLOWING_TICKS = 77;
	private static final float HIT = 10.0F;
	private static final float PRECISION = 1.0E-4F;
	/** How long an entity has to be there until a change of its armor counts as putting it on. */
	private static final int KNOWN_TICKS = 10;
	private static final int NEW_HORSE_ARMOR = 9;
	private static final int CHEST = 3;
	private static final int OTHER_MODS_EFFECT = 120;
	/** An eighth of the 90 seconds that {@link #SPLASH_SLOWNESS} lasts for when drunk. */
	private static final int SLOW_TICKS = 225;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		ItemArmor.ArmorMaterial material = EnumHelper.addArmorMaterial("VERSIONTEST", "versiontest", 10, new int[] {3, 8, 6, 3}, 1);
		Item sword = new ItemSword(EnumHelper.addToolMaterial("VERSIONTEST", 1, 10, 1.0F, 16.0F, 1));
		Item chestplate = new ItemArmor(material, 0, 1);
		Settings.choose(context, Features.ARMOR, GameVersion.V26_4_1);
		Settings.choose(context, Features.WEAPONS, GameVersion.V26_4_1);
		Settings.choose(context, Features.ARMOR_SOUNDS, GameVersion.V26_4_1);
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.V26_4_1);
		waitForAnswer(context, 2);
		// Before their mod tells about them, they are as in 1.8.9. 8 points take 8 - 10 / 2 of 25 parts off a hit of 10.
		checkEquipment(context, sword, chestplate, 20.0, 8.8F, "+8 Armor", "generic");
		OtherEquipment.addWeapon(sword, 7.0);
		OtherEquipment.addArmor(material, 8.0F, 0.1F, "version:item.armor.equip_chain");
		// With a toughness of 8, it is 8 - 10 / 4 parts.
		checkEquipment(context, sword, chestplate, 7.0, 7.8F, "+8 Armor|+8 Armor Toughness|+1 Knockback Resistance", "chain");
		checkHorse(context);
		checkLingering(context);
		checkArrowNames(context);
		checkGlowing(context);
		checkTippedArrow(context);
		checkSpeed(context);
		checkTwoHanded(context);
		checkPicture(context);
		Settings.choose(context, Features.ARMOR, GameVersion.VANILLA);
		String without = context.computeOnClient(client -> lines(chestplate));
		check(without.equals("+8 Armor|+1 Knockback Resistance"), "toughness should only be listed where it counts, not " + without);
		context.leaveWorld();
	}

	private static void checkEquipment(final ClientGameTestContext context, final Item sword, final Item chestplate, final double damage,
			final float left, final String expectedLines, final String sound) {
		context.runOnServer(server -> {
			double hit = WeaponDamage.newerAttributes(new ItemStack(sword)).get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName())
					.stream().mapToDouble(modifier -> modifier.getAmount()).sum();
			EntitySkeleton skeleton = new EntitySkeleton(world(server));
			skeleton.setCurrentItemOrArmor(CHEST, new ItemStack(chestplate));
			float taken = DamageRules.afterArmor(skeleton, HIT);
			LOGGER.info("Another mod's sword adds {} damage, and its chestplate leaves {} of {}", hit, taken, HIT);
			check(hit == damage, "the sword should add " + damage + " damage, not " + hit);
			check(Math.abs(taken - left) < PRECISION, "the chestplate should leave " + left + ", not " + taken);
		});
		String lines = context.computeOnClient(client -> lines(chestplate));
		check(lines.equals(expectedLines), "the chestplate should have the lines " + expectedLines + ", not " + lines);
		PlayedSounds.take(context);
		context.runOnClient(client -> {
			EntitySkeleton skeleton = new EntitySkeleton(client.theWorld);
			skeleton.setPosition(client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ);
			skeleton.ticksExisted = KNOWN_TICKS;
			ArmorSounds.onEquipment(skeleton, CHEST, new ItemStack(chestplate));
		});
		String heard = PlayedSounds.takeNames(context, SOUND);
		check(heard.equals(sound), "putting the chestplate on should sound like " + sound + ", not \"" + heard + "\"");
	}

	private static String lines(final Item armor) {
		List<String> lines = AttributeLines.of(new ItemStack(armor), null);
		return lines.stream().map(EnumChatFormatting::getTextWithoutFormattingCodes).filter(line -> line.startsWith("+")).collect(Collectors.joining("|"));
	}

	/** Diamond horse armor is as tough as a piece of diamond armor; that of another mod is as tough as it says. */
	private static void checkHorse(final ClientGameTestContext context) {
		OtherEquipment.addHorseArmor(NEW_HORSE_ARMOR, 3.0F);
		context.runOnServer(server -> {
			EntityHorse horse = new EntityHorse(world(server));
			horse.setHorseType(0);
			horse.setHorseArmorStack(new ItemStack(Items.iron_horse_armor));
			// 5 points take off 5 - 10 / 2 points, but at least a fifth of them.
			checkLeft(horse, 9.6F, "iron");
			horse.setHorseArmorStack(new ItemStack(Items.diamond_horse_armor));
			// 11 points take off 11 - 10 / 2.5 points.
			checkLeft(horse, 7.2F, "diamond");
			check(Math.abs(toughness(NEW_HORSE_ARMOR) - 3.0F) < PRECISION && toughness(NEW_HORSE_ARMOR + 1) == 0.0F, "other horse armor should be known by its number");
		});
	}

	private static float toughness(final int type) {
		return (float) Internals.call(Internals.method(OtherEquipment.class, "horseToughness", int.class), null, type);
	}

	private static void checkLeft(final EntityHorse horse, final float expected, final String name) {
		float left = DamageRules.afterArmor(horse, HIT);
		LOGGER.info("A horse's armor of {} leaves {} of {}", name, left, HIT);
		check(Math.abs(left - expected) < PRECISION, "a horse's armor of " + name + " should leave " + expected + ", not " + left);
	}

	/** Another mod's potion is known by its number, unless the arrow has effects of its own. */
	private static void checkArrowNames(final ClientGameTestContext context) {
		Settings.choose(context, Features.TIPPED_ARROWS, GameVersion.V26_4_1);
		waitForAnswer(context, 2);
		OtherEquipment.addArrowNames(potion -> (potion & OTHER_MODS_POTION) != 0 ? "item.apple.name" : null);
		context.runOnServer(server -> {
			ItemStack known = PotionItems.tipped(new ItemStack(Items.potionitem, 1, SPLASH_SLOWNESS), 1);
			ItemStack other = PotionItems.tipped(new ItemStack(Items.potionitem, 1, SPLASH_SLOWNESS | OTHER_MODS_POTION), 1);
			ItemStack custom = other.copy();
			NBTTagList effects = new NBTTagList();
			effects.appendTag(new PotionEffect(Potion.poison.id, 100).writeCustomPotionEffectToNBT(new NBTTagCompound()));
			custom.setTagInfo(PotionItems.CUSTOM_EFFECTS, effects);
			String names = known.getDisplayName() + ", " + other.getDisplayName() + ", " + custom.getDisplayName();
			LOGGER.info("Arrows with the potions of the game, another mod, and nobody are called {}", names);
			check(names.equals("Arrow of Slowness, Apple, Arrow of Poison"), "each arrow should have the name of its potion, not " + names);
		});
	}

	private static void checkGlowing(final ClientGameTestContext context) {
		Settings.choose(context, Features.GLOWING, GameVersion.VANILLA);
		waitForAnswer(context, 2);
		context.runOnServer(server -> check(glow(server) == 0, "in 1.8.9, nothing should glow"));
		Settings.choose(context, Features.GLOWING, GameVersion.V26_4_1);
		waitForAnswer(context, 2);
		context.runOnServer(server -> check(glow(server) == GLOWING_TICKS, "another mod should make mobs glow"));
	}

	/** For how long a mob glows that another mod makes glow. */
	private static int glow(final MinecraftServer server) {
		EntitySkeleton skeleton = new EntitySkeleton(world(server));
		OtherEquipment.glow(skeleton, GLOWING_TICKS);
		PotionEffect effect = skeleton.getActivePotionEffect(NewerEffect.GLOWING);
		return effect == null ? 0 : effect.getDuration();
	}

	/** Another mod lets the arrow fly and hurt someone, and only hands over the potion. */
	private static void checkTippedArrow(final ClientGameTestContext context) {
		context.runOnServer(server -> check(slowed(server) == SLOW_TICKS, "the arrow should have the potion of its item, but slows for " + slowed(server)));
		Settings.choose(context, Features.TIPPED_ARROWS, GameVersion.VANILLA);
		waitForAnswer(context, 2);
		context.runOnServer(server -> check(slowed(server) == 0, "in 1.8.9, arrows should have no potions"));
	}

	/** For how long another mod's arrow slows a mob. */
	private static int slowed(final MinecraftServer server) {
		EntityArrow arrow = new EntityArrow(world(server));
		OtherEquipment.tip(arrow, PotionItems.tipped(new ItemStack(Items.potionitem, 1, SPLASH_SLOWNESS), 5));
		EntitySkeleton skeleton = new EntitySkeleton(world(server));
		OtherEquipment.affect(arrow, skeleton);
		EntityArrow plain = new EntityArrow(world(server));
		OtherEquipment.tip(plain, new ItemStack(Items.arrow));
		EntitySkeleton other = new EntitySkeleton(world(server));
		OtherEquipment.affect(plain, other);
		check(other.getActivePotionEffects().isEmpty(), "a plain arrow should have no potion");
		PotionEffect effect = skeleton.getActivePotionEffect(Potion.moveSlowdown);
		return effect == null ? 0 : effect.getDuration();
	}

	/** A slow weapon takes its time, which starts over when the other mod says so. */
	private static void checkSpeed(final ClientGameTestContext context) {
		Item hammer = new Item();
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(hammer));
			double before = AttackSpeeds.fullStrengthTicks(player);
			OtherEquipment.addWeaponSpeed(hammer, 3.0);
			double after = AttackSpeeds.fullStrengthTicks(player);
			AttackStrength strength = AttackStrength.of(player);
			strength.tick(player);
			for (int tick = 0; tick < 10; tick++) {
				strength.tick(player);
			}
			float half = strength.scale(player, 0.0F);
			OtherEquipment.recover(player);
			float none = strength.scale(player, 0.0F);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
			LOGGER.info("Another mod's weapon needs {} ticks before and {} after it told of its speed, is at {} in 10 ticks, and at {} after an attack",
					before, after, half, none);
			check(before == 5.0 && after == 20.0 && Math.abs(half - 0.5F) < PRECISION && none == 0.0F, "that should not be how another mod's weapon recovers");
		});
	}

	/** What is in the main and in the other hand, and which of them is in use, and whether the player sees each of them. */
	private static void checkTwoHanded(final ClientGameTestContext context) {
		Settings.choose(context, Features.OFFHAND, GameVersion.V26_4_1);
		waitForAnswer(context, 2);
		Item crossbow = new Item();
		ItemStack loaded = new ItemStack(crossbow, 1, 1);
		ItemStack empty = new ItemStack(crossbow);
		ItemStack apple = new ItemStack(Items.apple);
		String before = context.computeOnClient(client -> views(client.thePlayer, loaded, apple));
		OtherEquipment.addTwoHanded(crossbow, stack -> stack.getMetadata() == 1);
		String after = context.computeOnClient(client -> views(client.thePlayer, loaded, apple) + "; " + views(client.thePlayer, empty, apple) + "; "
				+ views(client.thePlayer, apple, loaded) + "; " + views(client.thePlayer, apple, empty));
		LOGGER.info("Which hands the player sees with something loaded before another mod tells about it: {}, and then with it and unloaded in either hand: {}",
				before, after);
		check(before.equals("both both both"), "both hands should be seen, not " + before);
		check(after.equals("main main both; both main both; both main offhand; both both offhand"), "the hands should not be seen as " + after);
	}

	/** Which hands {@code player} sees while they use neither, the item in the main hand, and that in the other. */
	private static String views(final EntityPlayer player, final ItemStack main, final ItemStack offhand) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, main);
		Offhand.set(player, offhand);
		StringBuilder views = new StringBuilder(view(player));
		player.setItemInUse(main, 100);
		((TwoHandedPlayer) player).version$setUsesOffhand(false);
		views.append(' ').append(view(player));
		player.setItemInUse(offhand, 100);
		((TwoHandedPlayer) player).version$setUsesOffhand(true);
		views.append(' ').append(view(player));
		player.clearItemInUse();
		((TwoHandedPlayer) player).version$setUsesOffhand(false);
		Offhand.set(player, null);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
		return views.toString();
	}

	private static String view(final EntityPlayer player) {
		boolean isMain = Hands.isInView(player, false);
		return Hands.isInView(player, true) ? isMain ? "both" : "offhand" : isMain ? "main" : "none";
	}

	/** Its texture is drawn as a whole, and vanilla's list has it, too. */
	private static void checkPicture(final ClientGameTestContext context) {
		ResourceLocation icon = new ResourceLocation("textures/items/apple.png");
		context.runOnClient(client -> {
			Potion potion = new Potion(OTHER_MODS_EFFECT, new ResourceLocation("versiontest", "effect"), false, 0) {
			};
			try {
				check(picture(client, potion) == null && EffectPictures.of(Potion.poison) == null, "without a picture, nothing should be drawn");
				EffectPictures.add(potion, icon);
				client.getTextureManager().bindTexture(new ResourceLocation("textures/gui/icons.png"));
				List<DrawnVertices.Vertex> drawn = picture(client, potion);
				check(drawn != null && drawn.size() == 4, "the picture should be drawn");
				StringBuilder corners = new StringBuilder();
				drawn.forEach(corner -> corners.append(String.format(Locale.ROOT, "%.0f %.0f %.0f %.0f; ", corner.x, corner.y, corner.u, corner.v)));
				int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
				check(bound == client.getTextureManager().getTexture(icon).getGlTextureId(), "its own texture should be drawn");
				check(corners.toString().equals("5 25 0 1; 23 25 1 1; 23 7 1 0; 5 7 0 0; "), "the whole texture should be drawn 18 pixels wide, not " + corners);
			} finally {
				Potion.potionTypes[OTHER_MODS_EFFECT] = null;
			}
		});
	}

	/** What is drawn of the picture of {@code potion}, or {@code null} if that is nothing. */
	private static List<DrawnVertices.Vertex> picture(final Minecraft client, final Potion potion) {
		List<DrawnVertices.Vertex> drawn = DrawnVertices.of(() -> ActiveEffects.drawIcon(potion, 5, 7, 1.0F));
		return drawn.isEmpty() ? null : drawn;
	}

	private static void checkLingering(final ClientGameTestContext context) {
		ItemStack splash = new ItemStack(Items.potionitem, 1, SPLASH_HEALING);
		context.runOnServer(server -> check(PotionItems.isLingering(OtherEquipment.lingering(splash)), "a splash potion should linger with dragon's breath"));
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.VANILLA);
		waitForAnswer(context, 2);
		context.runOnServer(server -> check(OtherEquipment.lingering(splash) == null, "in 1.8.9, there should be no lingering potions"));
	}
}
