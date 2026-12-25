package com.urntt.version.client.hud;

import com.google.common.collect.Multimap;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.combat.OtherEquipment;
import com.urntt.version.combat.WeaponDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/**
 * {@link Features#TOOLTIP_ATTRIBUTES}: how the tooltips of 26.4.1 list what an item does for its holder ({@code
 * ItemStack.addAttributeTooltips}).
 */
public final class AttributeLines {
	private static final String DAMAGE = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
	private static final String KNOCKBACK_RESISTANCE = SharedMonsterAttributes.knockbackResistance.getAttributeUnlocalizedName();
	private static final String VANILLA_NAME = "attribute.name.";
	private static final String[] ARMOR_SLOTS = {TooltipTexts.HEAD, TooltipTexts.CHEST, TooltipTexts.LEGS, TooltipTexts.FEET};
	/** The operation that adds a modifier's amount; the others multiply. */
	private static final int ADD = 0;
	/** In tooltips, full resistance to knockback counts as this many points. */
	private static final double KNOCKBACK_POINTS = 10.0;
	private static final double PLAYER_DAMAGE = 1.0;

	private AttributeLines() {
	}

	/** The attributes of {@code stack}, with the damage of the version chosen for {@link Features#WEAPONS}. */
	public static Multimap<String, AttributeModifier> attributes(final ItemStack stack) {
		return VersionRules.client(Features.WEAPONS) == GameVersion.V26_4_1 ? WeaponDamage.newerAttributes(stack)
				: stack.getAttributeModifiers();
	}

	public static boolean areNewer() {
		return VersionRules.client(Features.TOOLTIP_ATTRIBUTES) == GameVersion.V26_4_1;
	}

	/** The newer lines. {@code player} may be null. */
	public static List<String> of(final ItemStack stack, final EntityPlayer player) {
		boolean isArmor = stack.getItem() instanceof ItemArmor;
		// Attributes that a command or a server gave an item apply wherever 1.8.9 lets the item have some.
		boolean hasOwn = AttackSpeeds.hasGivenAttributes(stack);
		List<String> own = new ArrayList<>();
		if (!hasOwn && !isArmor) {
			addWeapon(own, stack, player);
		}
		for (Map.Entry<String, AttributeModifier> entry : attributes(stack).entries()) {
			if (!isWeapons(entry) || hasOwn) {
				addModifier(own, entry.getKey(), entry.getValue());
			}
		}
		List<String> armor = new ArrayList<>();
		if (isArmor) {
			addArmor(armor, (ItemArmor) stack.getItem());
		}
		List<String> lines = new ArrayList<>();
		addSection(lines, hasOwn ? TooltipTexts.ANY_SLOT : isArmor ? armorSlot(stack) : TooltipTexts.MAIN_HAND, own);
		addSection(lines, isArmor ? armorSlot(stack) : "", armor);
		return lines;
	}

	private static String armorSlot(final ItemStack stack) {
		return ARMOR_SLOTS[((ItemArmor) stack.getItem()).armorType];
	}

	private static void addSection(final List<String> lines, final String slot, final List<String> section) {
		if (!section.isEmpty()) {
			String heading = EnumChatFormatting.GRAY + StatCollector.translateToLocal(slot);
			if (!lines.contains(heading)) {
				lines.add("");
				lines.add(heading);
			}
			lines.addAll(section);
		}
	}

	private static boolean isWeapons(final Map.Entry<String, AttributeModifier> entry) {
		return WeaponDamage.isWeapons(entry.getKey(), entry.getValue());
	}

	/** The damage and the speed of attacks with {@code stack}, with those of an empty hand added. */
	private static void addWeapon(final List<String> lines, final ItemStack stack, final EntityPlayer player) {
		boolean isSlower = VersionRules.client(Features.ATTACK_COOLDOWN) == GameVersion.V26_4_1 && AttackSpeeds.bonus(stack) != 0.0;
		boolean isWeapon = false;
		double damage = player == null ? PLAYER_DAMAGE : player.getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
		for (Map.Entry<String, AttributeModifier> entry : attributes(stack).entries()) {
			if (isWeapons(entry)) {
				isWeapon = true;
				damage += entry.getValue().getAmount();
			}
		}
		// Hoes hit as hard as an empty hand, and 26.4.1 says so.
		if (isWeapon || isSlower) {
			lines.add(total(damage, StatCollector.translateToLocal(VANILLA_NAME + DAMAGE)));
		}
		if (isSlower) {
			lines.add(total(AttackSpeeds.HAND + AttackSpeeds.bonus(stack), StatCollector.translateToLocal(TooltipTexts.ATTACK_SPEED)));
		}
	}

	private static String total(final double amount, final String name) {
		return EnumChatFormatting.DARK_GREEN + " " + number(amount) + " " + name;
	}

	private static void addModifier(final List<String> lines, final String attribute, final AttributeModifier modifier) {
		double amount = modifier.getAmount();
		double shown = modifier.getOperation() != ADD ? amount * 100.0 : attribute.equals(KNOCKBACK_RESISTANCE) ? amount * KNOCKBACK_POINTS : amount;
		if (amount != 0.0) {
			lines.add((amount > 0.0 ? EnumChatFormatting.BLUE : EnumChatFormatting.RED) + StatCollector.translateToLocalFormatted(
					"attribute.modifier." + (amount > 0.0 ? "plus." : "take.") + modifier.getOperation(), number(Math.abs(shown)),
					StatCollector.translateToLocal(VANILLA_NAME + attribute)));
		}
	}

	/** Armor points, which were no attribute in 1.8.9, the toughness, if it counts, and what other mods' armor has. */
	private static void addArmor(final List<String> lines, final ItemArmor armor) {
		addPoints(lines, armor.damageReduceAmount, TooltipTexts.ARMOR);
		if (VersionRules.client(Features.ARMOR) == GameVersion.V26_4_1) {
			addPoints(lines, DamageRules.toughness(armor), TooltipTexts.ARMOR_TOUGHNESS);
		}
		addPoints(lines, OtherEquipment.knockbackResistance(armor.getArmorMaterial()) * KNOCKBACK_POINTS, VANILLA_NAME + KNOCKBACK_RESISTANCE);
	}

	private static void addPoints(final List<String> lines, final double points, final String name) {
		if (points > 0.0) {
			lines.add(EnumChatFormatting.BLUE + StatCollector.translateToLocalFormatted("attribute.modifier.plus." + ADD, number(points),
					StatCollector.translateToLocal(name)));
		}
	}

	private static String number(final double number) {
		return new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(number);
	}
}
