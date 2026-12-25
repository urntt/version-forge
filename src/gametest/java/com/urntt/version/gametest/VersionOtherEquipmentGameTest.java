package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.hud.AttributeLines;
import com.urntt.version.client.sound.ArmorSounds;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.combat.OtherEquipment;
import com.urntt.version.combat.WeaponDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.PotionItems;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.util.EnumHelper;

/** Checks that the weapons and the armor of other mods follow the chosen versions once their mods tell about them. */
final class VersionOtherEquipmentGameTest implements ClientGameTest {
	private static final String SOUND = "item.armor.equip_";
	private static final int SPLASH_HEALING = 16453;
	private static final float HIT = 10.0F;
	private static final float PRECISION = 1.0E-4F;
	/** How long an entity has to be there until a change of its armor counts as putting it on. */
	private static final int KNOWN_TICKS = 10;
	private static final int NEW_HORSE_ARMOR = 9;
	private static final int CHEST = 3;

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

	private static void checkLingering(final ClientGameTestContext context) {
		ItemStack splash = new ItemStack(Items.potionitem, 1, SPLASH_HEALING);
		context.runOnServer(server -> check(PotionItems.isLingering(OtherEquipment.lingering(splash)), "a splash potion should linger with dragon's breath"));
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.VANILLA);
		waitForAnswer(context, 2);
		context.runOnServer(server -> check(OtherEquipment.lingering(splash) == null, "in 1.8.9, there should be no lingering potions"));
	}
}
