package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.enchantment.FrostWalker;
import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.TwoHandedItems;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionItems;
import com.urntt.version.potion.TipNames;
import com.urntt.version.potion.TippedArrow;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;

/**
 * Where other mods tell what 26.4.1 gives their weapons, armor, and potions, so that these follow the versions chosen here as well.
 * They call this by name while the game starts, so what is here has to stay as it is.
 */
public final class OtherEquipment {
	private static final Map<ItemArmor.ArmorMaterial, Armor> ARMOR = new HashMap<>();
	private static final Map<Integer, Float> HORSE_ARMOR = new HashMap<>();

	private OtherEquipment() {
	}

	/** What {@code weapon} adds to the damage of an empty hand when {@link Features#WEAPONS} is as in 26.4.1. */
	public static void addWeapon(final Item weapon, final double damage) {
		WeaponDamage.add(weapon, damage);
	}

	/** By how many attacks a second {@code weapon}, which is none of vanilla's kinds, is slower than an empty hand in 26.4.1. */
	public static void addWeaponSpeed(final Item weapon, final double slower) {
		AttackSpeeds.add(weapon, -slower);
	}

	/** Lets the attack of {@code player} charge again after one that only the other mod knows of. Called on both sides. */
	public static void recover(final EntityPlayer player) {
		AttackStrength.of(player).attack(player);
	}

	/**
	 * What each piece of {@code material} has besides its armor points. The other mod itself applies the resistance to
	 * knockback, which is only shown here. The {@code sound} is the full name of the event for {@link Features#ARMOR_SOUNDS}.
	 */
	public static void addArmor(final ItemArmor.ArmorMaterial material, final float toughness, final float knockbackResistance,
			final String sound) {
		ARMOR.put(material, new Armor(toughness, knockbackResistance, sound));
	}

	/** The toughness of the horse armor that horses know by the number {@code type}. */
	public static void addHorseArmor(final int type, final float toughness) {
		HORSE_ARMOR.put(type, toughness);
	}

	/**
	 * What {@code splash}, a splash potion, becomes with dragon's breath, or {@code null} while the server that the current
	 * thread belongs to has no lingering potions.
	 */
	public static ItemStack lingering(final ItemStack splash) {
		return VersionRules.here(Features.LINGERING_POTIONS) == GameVersion.V26_4_1 ? PotionItems.lingering(splash) : null;
	}

	/**
	 * What arrows are called that are tipped with a potion of the other mod: {@code names} tells the key of the text for
	 * the number of a potion, as {@code ItemPotion} counts them, or {@code null} for a potion that it does not know.
	 */
	public static void addArrowNames(final IntFunction<String> names) {
		TipNames.add(names);
	}

	/** Whether the boots of {@code walker} are enchanted with Frost Walker, so that no hot ground hurts them. */
	public static boolean standsHeat(final EntityLivingBase walker) {
		return NewerEnchantment.FROST_WALKER.level(walker.getEquipmentInSlot(FrostWalker.BOOTS), walker.worldObj) > 0;
	}

	/** Makes {@code entity} glow for {@code ticks} if there is glowing in its world. */
	public static void glow(final EntityLivingBase entity, final int ticks) {
		if (VersionRules.version(Features.GLOWING, entity) == GameVersion.V26_4_1) {
			entity.addPotionEffect(new PotionEffect(NewerEffect.GLOWING.id, ticks));
		}
	}

	/** Gives {@code arrow}, which the other mod lets fly, the potion of the arrow item {@code ammunition}, if it has one. */
	public static void tip(final EntityArrow arrow, final ItemStack ammunition) {
		if (PotionItems.isTippedHere(ammunition)) {
			ItemStack one = ammunition.copy();
			one.stackSize = 1;
			((CarriesPotion) arrow).version$setPotion(one);
		}
	}

	/** Gives {@code victim} what the potion of {@code arrow} does, after the other mod itself let the arrow hurt them. */
	public static void affect(final EntityArrow arrow, final EntityLivingBase victim) {
		((TippedArrow) arrow).version$affect(victim);
	}

	/**
	 * Lets {@code weapon} hide what is in the other hand from its holder, as a bow does while it is drawn. A weapon in the
	 * main hand also does so while it is not used, and one in the offhand is hidden while something else is, as long as
	 * {@code isLoaded} says so about it.
	 */
	public static void addTwoHanded(final Item weapon, final Predicate<ItemStack> isLoaded) {
		TwoHandedItems.add(weapon, isLoaded);
	}

	static float toughness(final ItemArmor.ArmorMaterial material) {
		return ARMOR.getOrDefault(material, Armor.PLAIN).toughness;
	}

	static float horseToughness(final int type) {
		return HORSE_ARMOR.getOrDefault(type, 0.0F);
	}

	public static float knockbackResistance(final ItemArmor.ArmorMaterial material) {
		return ARMOR.getOrDefault(material, Armor.PLAIN).knockbackResistance;
	}

	/** The sound of putting on {@code material}, or {@code null} if no mod named one. */
	public static String sound(final ItemArmor.ArmorMaterial material) {
		return ARMOR.getOrDefault(material, Armor.PLAIN).sound;
	}

	private static final class Armor {
		private static final Armor PLAIN = new Armor(0.0F, 0.0F, null);

		private final float toughness;
		private final float knockbackResistance;
		private final String sound;

		private Armor(final float toughness, final float knockbackResistance, final String sound) {
			this.toughness = toughness;
			this.knockbackResistance = knockbackResistance;
			this.sound = sound;
		}
	}
}
