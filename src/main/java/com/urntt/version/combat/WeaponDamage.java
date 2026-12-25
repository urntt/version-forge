package com.urntt.version.combat;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.urntt.version.feature.Features;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * {@link Features#WEAPONS}: what a weapon adds to a player's own damage of 1 in 26.4.1 ({@code Items}, {@code
 * ToolMaterial}). Weapons of other mods, and those whose damage a command or a server chose, keep theirs.
 */
public final class WeaponDamage {
	private static final String DAMAGE = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
	/** The id that every weapon's own damage has ({@code Item.itemModifierUUID}). */
	private static final UUID WEAPON_MODIFIER = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
	private static final Map<Item, Double> NEWER = new HashMap<>();

	static {
		add(3.0, 4.0, 5.0, 6.0, 3.0, Items.wooden_sword, Items.stone_sword, Items.iron_sword, Items.diamond_sword, Items.golden_sword);
		add(6.0, 8.0, 8.0, 8.0, 6.0, Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe, Items.golden_axe);
		add(1.0, 2.0, 3.0, 4.0, 1.0, Items.wooden_pickaxe, Items.stone_pickaxe, Items.iron_pickaxe, Items.diamond_pickaxe,
				Items.golden_pickaxe);
		add(1.5, 2.5, 3.5, 4.5, 1.5, Items.wooden_shovel, Items.stone_shovel, Items.iron_shovel, Items.diamond_shovel,
				Items.golden_shovel);
	}

	private WeaponDamage() {
	}

	private static void add(final double wood, final double stone, final double iron, final double diamond, final double gold,
			final Item... items) {
		double[] damages = {wood, stone, iron, diamond, gold};
		for (int index = 0; index < items.length; index++) {
			NEWER.put(items[index], damages[index]);
		}
	}

	static void add(final Item weapon, final double damage) {
		NEWER.put(weapon, damage);
	}

	/** Whether a modifier of {@code attribute} is the damage that a weapon has by itself. */
	public static boolean isWeapons(final String attribute, final AttributeModifier modifier) {
		return attribute.equals(DAMAGE) && modifier.getID().equals(WEAPON_MODIFIER);
	}

	/** The attributes of {@code stack} with the damage of 26.4.1. */
	public static Multimap<String, AttributeModifier> newerAttributes(final ItemStack stack) {
		Multimap<String, AttributeModifier> vanilla = stack.getAttributeModifiers();
		Double damage = NEWER.get(stack.getItem());
		if (damage == null || AttackSpeeds.hasGivenAttributes(stack)) {
			return vanilla;
		}
		Multimap<String, AttributeModifier> newer = HashMultimap.create();
		for (Map.Entry<String, AttributeModifier> entry : vanilla.entries()) {
			AttributeModifier modifier = entry.getValue();
			newer.put(entry.getKey(), isWeapons(entry.getKey(), modifier)
					? new AttributeModifier(modifier.getID(), modifier.getName(), damage, modifier.getOperation()) : modifier);
		}
		return newer;
	}
}
