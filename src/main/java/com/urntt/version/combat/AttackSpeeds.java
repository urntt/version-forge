package com.urntt.version.combat;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;

/** How many attacks a second an item allows in 26.4.1, an attribute that 1.8.9 did not have ({@code Items}). */
public final class AttackSpeeds {
	public static final double HAND = 4.0;
	private static final double SWORD = -2.4;
	private static final double PICKAXE = -2.8;
	private static final double SHOVEL = -3.0;
	private static final double WOODEN_AXE = -3.2;
	private static final double IRON_AXE = -3.1;
	private static final double DIAMOND_AXE = -3.0;
	private static final double WOODEN_HOE = -3.0;
	/** What each level of Haste adds and of Mining Fatigue takes away. */
	private static final double EFFECT = 0.1;
	private static final double TICKS_PER_SECOND = 20.0;
	/** What {@link OtherEquipment} was told about the weapons of other mods. */
	private static final Map<Item, Double> OTHERS = new HashMap<>();

	private AttackSpeeds() {
	}

	/** How many ticks a player needs with what they hold until an attack has its full strength again. */
	public static double fullStrengthTicks(final EntityPlayer player) {
		double speed = HAND + bonus(player.getHeldItem());
		if (player.isPotionActive(Potion.digSpeed)) {
			speed *= 1.0 + EFFECT * (player.getActivePotionEffect(Potion.digSpeed).getAmplifier() + 1);
		}
		if (player.isPotionActive(Potion.digSlowdown)) {
			speed *= 1.0 - EFFECT * (player.getActivePotionEffect(Potion.digSlowdown).getAmplifier() + 1);
		}
		return speed <= 0.0 ? Double.POSITIVE_INFINITY : TICKS_PER_SECOND / speed;
	}

	static void add(final Item weapon, final double bonus) {
		OTHERS.put(weapon, bonus);
	}

	public static boolean hasGivenAttributes(final ItemStack stack) {
		return stack.hasTagCompound() && stack.getTagCompound().hasKey("AttributeModifiers");
	}

	/**
	 * What {@code stack} changes about the speed of an empty hand. Weapons and tools of other mods are as fast as vanilla's
	 * of the same kind. Attributes that a command or a server gave an item replace all of its own, so its speed, too.
	 */
	public static double bonus(final ItemStack stack) {
		Item item = stack == null || hasGivenAttributes(stack) ? null : stack.getItem();
		if (item instanceof ItemSword) {
			return SWORD;
		}
		if (item instanceof ItemPickaxe) {
			return PICKAXE;
		}
		if (item instanceof ItemSpade) {
			return SHOVEL;
		}
		if (item instanceof ItemAxe) {
			float material = ((ItemAxe) item).getToolMaterial().getDamageVsEntity();
			if (material >= Item.ToolMaterial.EMERALD.getDamageVsEntity() || item == Items.golden_axe) {
				return DIAMOND_AXE;
			}
			return material >= Item.ToolMaterial.IRON.getDamageVsEntity() ? IRON_AXE : WOODEN_AXE;
		}
		if (item instanceof ItemHoe) {
			return WOODEN_HOE + hoeMaterial((ItemHoe) item);
		}
		return OTHERS.getOrDefault(item, 0.0);
	}

	/** Hoes only tell the name of their material; the ones of other mods are as fast as a diamond hoe. */
	private static float hoeMaterial(final ItemHoe hoe) {
		for (Item.ToolMaterial material : Item.ToolMaterial.values()) {
			if (material.toString().equals(hoe.getMaterialName())) {
				return Math.min(material.getDamageVsEntity(), Item.ToolMaterial.EMERALD.getDamageVsEntity());
			}
		}
		return Item.ToolMaterial.EMERALD.getDamageVsEntity();
	}
}
