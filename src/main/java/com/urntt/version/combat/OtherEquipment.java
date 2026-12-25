package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.PotionItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/**
 * Where other mods tell what 26.4.1 gives their weapons and armor, so that these follow the versions chosen here as well.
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
