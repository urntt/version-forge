package com.urntt.version.combat;

import com.urntt.version.feature.Features;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.ISpecialArmor;

/** How armor and its enchantments reduce damage in 26.4.1 ({@code CombatRules}, {@code EnchantmentHelper}). */
public final class DamageRules {
	private static final float ARMOR_POINTS = 25.0F;
	private static final float MOST_ARMOR = 20.0F;
	/** The toughness of each piece of diamond armor, also a horse's, the only armor of 1.8.9 that has any in 26.4.1. */
	private static final float DIAMOND_TOUGHNESS = 2.0F;
	/** How horses know diamond armor. */
	private static final int DIAMOND_HORSE_ARMOR = 3;
	private static final float LEAST_ARMOR = 0.2F;
	private static final int ALL = 0;
	private static final int FALLING = 2;

	private DamageRules() {
	}

	/** {@link Features#ARMOR}: what is left of {@code damage}. The harder the hit, the less armor helps. */
	public static float afterArmor(final EntityLivingBase entity, final float damage) {
		float armor = entity.getTotalArmorValue();
		float toughness = 0.0F;
		for (ItemStack stack : entity.getInventory()) {
			if (stack != null && stack.getItem() instanceof ItemArmor) {
				toughness += toughness((ItemArmor) stack.getItem());
			}
		}
		if (entity instanceof EntityHorse) {
			int armorType = ((EntityHorse) entity).getHorseArmorIndexSynced();
			toughness += armorType == DIAMOND_HORSE_ARMOR ? DIAMOND_TOUGHNESS : OtherEquipment.horseToughness(armorType);
		}
		float effective = MathHelper.clamp_float(armor - damage / (2.0F + toughness / 4.0F), armor * LEAST_ARMOR, MOST_ARMOR);
		return damage * (1.0F - effective / ARMOR_POINTS);
	}

	/** The toughness that {@code armor} has in 26.4.1. */
	public static float toughness(final ItemArmor armor) {
		ItemArmor.ArmorMaterial material = armor.getArmorMaterial();
		return material == ItemArmor.ArmorMaterial.DIAMOND ? DIAMOND_TOUGHNESS : OtherEquipment.toughness(material);
	}

	/** Whether another mod's armor among {@code armor} decides itself how it protects. */
	public static boolean isSpecial(final ItemStack[] armor) {
		for (ItemStack stack : armor) {
			if (stack != null && stack.getItem() instanceof ISpecialArmor) {
				return true;
			}
		}
		return false;
	}

	/**
	 * {@link Features#PROTECTION}: how much the enchantments of {@code armor} protect from {@code source}, in 25ths of the
	 * damage: a fixed amount for each level.
	 */
	public static int protection(final ItemStack[] armor, final DamageSource source) {
		int protection = 0;
		for (ItemStack stack : armor) {
			NBTTagList enchantments = stack == null ? null : stack.getEnchantmentTagList();
			for (int index = 0; enchantments != null && index < enchantments.tagCount(); index++) {
				NBTTagCompound tag = enchantments.getCompoundTagAt(index);
				Enchantment enchantment = Enchantment.getEnchantmentById(tag.getShort("id"));
				if (enchantment != null) {
					protection += protection(enchantment, tag.getShort("lvl"), source);
				}
			}
		}
		return protection;
	}

	private static int protection(final Enchantment enchantment, final int level, final DamageSource source) {
		// Vanilla also decides which damage an enchantment is for.
		int older = enchantment.calcModifierDamage(level, source);
		if (older <= 0 || !(enchantment instanceof EnchantmentProtection)) {
			return older;
		}
		int type = ((EnchantmentProtection) enchantment).protectionType;
		return type == ALL ? level : type == FALLING ? 3 * level : 2 * level;
	}
}
