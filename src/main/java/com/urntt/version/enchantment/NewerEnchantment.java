package com.urntt.version.enchantment;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/**
 * An enchantment that 1.8.9 lacks. 1.8.9 leaves out those it does not know, so neither players without the mod nor worlds
 * opened without it have trouble with one. While its feature follows 1.8.9, nobody can get it and it does nothing.
 */
public final class NewerEnchantment extends Enchantment {
	private static final List<NewerEnchantment> ALL = new ArrayList<>();

	public static final NewerEnchantment MENDING = new NewerEnchantment(Features.MENDING, 70, "mending", 2, EnumEnchantmentType.BREAKABLE,
			1, 25, 25, 50, Source.TREASURE, Enchantment.infinity);
	public static final NewerEnchantment SWEEPING_EDGE = new NewerEnchantment(Features.SWEEPING_EDGE, 22, "sweeping_edge", 2,
			EnumEnchantmentType.WEAPON, 3, 5, 9, 15, Source.ENCHANTING, null);
	public static final NewerEnchantment FROST_WALKER = new NewerEnchantment(Features.WALKER_ENCHANTS, 9, "frost_walker", 2,
			EnumEnchantmentType.ARMOR_FEET, 2, 10, 10, 15, Source.TREASURE, Enchantment.depthStrider);
	public static final NewerEnchantment SOUL_SPEED = new NewerEnchantment(Features.WALKER_ENCHANTS, 11, "soul_speed", 1,
			EnumEnchantmentType.ARMOR_FEET, 3, 10, 10, 15, Source.STRUCTURES, null);
	public static final NewerEnchantment SWIFT_SNEAK = new NewerEnchantment(Features.WALKER_ENCHANTS, 12, "swift_sneak", 1,
			EnumEnchantmentType.ARMOR_LEGS, 3, 25, 25, 50, Source.STRUCTURES, null);
	public static final NewerEnchantment BINDING_CURSE = new NewerEnchantment(Features.CURSES, 10, "binding_curse", 1,
			EnumEnchantmentType.ARMOR, 1, 25, 0, 25, Source.TREASURE, null);
	public static final NewerEnchantment VANISHING_CURSE = new NewerEnchantment(Features.CURSES, 71, "vanishing_curse", 1,
			EnumEnchantmentType.BREAKABLE, 1, 25, 0, 25, Source.TREASURE, null);

	private static final int ARMOR_SLOTS = 4;

	/** Where 26.4.1's players find an enchantment. */
	private enum Source {
		/** At enchanting tables and everywhere else. */
		ENCHANTING,
		/** From librarians and by fishing. */
		TREASURE,
		/** Only in structures that 1.8.9 does not have, so here only with commands and in creative mode. */
		STRUCTURES
	}

	private final Feature feature;
	private final int maxLevel;
	private final int minCost;
	private final int costPerLevel;
	private final int costRange;
	private final Source source;
	/** What an item cannot have together with this one, if anything. */
	private final Enchantment excluded;

	/** @param id the number that 1.9 to 1.12 used, or a free one for newer enchantments. Another mod may already have it. */
	private NewerEnchantment(final Feature feature, final int id, final String name, final int weight, final EnumEnchantmentType type,
			final int maxLevel, final int minCost, final int costPerLevel, final int costRange, final Source source,
			final Enchantment excluded) {
		super(free(id), new ResourceLocation(name), weight, type);
		this.setName("version." + name);
		this.feature = feature;
		this.maxLevel = maxLevel;
		this.minCost = minCost;
		this.costPerLevel = costPerLevel;
		this.costRange = costRange;
		this.source = source;
		this.excluded = excluded;
		ALL.add(this);
	}

	private static int free(final int wanted) {
		int id = wanted;
		while (getEnchantmentById(id) != null) {
			id++;
		}
		return id;
	}

	/** Loads this class and so registers the enchantments. After other mods', whose numbers are their own choice. */
	public static void register() {
	}

	/** Whether players can use it on the side that the current thread belongs to. */
	public boolean exists() {
		return VersionRules.here(this.feature) == GameVersion.V26_4_1;
	}

	public static boolean exists(final Enchantment enchantment) {
		return !(enchantment instanceof NewerEnchantment) || ((NewerEnchantment) enchantment).exists();
	}

	/** The level that {@code stack} has in {@code world}, and 0 if there is none or the enchantment does nothing. */
	public int level(final ItemStack stack, final World world) {
		int level = EnchantmentHelper.getEnchantmentLevel(this.effectId, stack);
		return level > 0 && VersionRules.version(this.feature, world) == GameVersion.V26_4_1 ? level : 0;
	}

	/** What an enchanting table, a fished item, or a mob's equipment chooses from. */
	public static Enchantment[] forEnchanting(final Enchantment[] vanilla) {
		LootSource loot = LootSource.current();
		return loot == LootSource.CHEST ? vanilla : with(vanilla, enchantment -> enchantment.source == Source.ENCHANTING
				|| enchantment.source == Source.TREASURE && loot == LootSource.FISHING);
	}

	public static Enchantment[] forTrades(final Enchantment[] vanilla) {
		return with(vanilla, enchantment -> enchantment.source != Source.STRUCTURES);
	}

	/** What the creative inventory has books of. */
	public static Enchantment[] forCreative(final Enchantment[] vanilla) {
		return with(vanilla, enchantment -> true);
	}

	private static Enchantment[] with(final Enchantment[] vanilla, final Predicate<NewerEnchantment> isWanted) {
		List<NewerEnchantment> newer = ALL.stream().filter(enchantment -> enchantment.exists() && isWanted.test(enchantment))
				.collect(Collectors.toList());
		if (newer.isEmpty()) {
			return vanilla;
		}
		List<Enchantment> all = new ArrayList<>(Arrays.asList(vanilla));
		all.addAll(newer);
		return all.toArray(new Enchantment[0]);
	}

	/** Whether librarians ask double the price for it. */
	public boolean isTreasure() {
		return this.source != Source.ENCHANTING;
	}

	public static List<NewerEnchantment> all() {
		return Collections.unmodifiableList(ALL);
	}

	@Override
	public int getMaxLevel() {
		return this.maxLevel;
	}

	@Override
	public int getMinEnchantability(final int level) {
		return this.minCost + this.costPerLevel * (level - 1);
	}

	@Override
	public int getMaxEnchantability(final int level) {
		return this.getMinEnchantability(level) + this.costRange;
	}

	/** 1.8.9 has no types for everything that players wear, and for everything that is worth to vanish. */
	@Override
	public boolean canApplyAtEnchantingTable(final ItemStack stack) {
		return super.canApplyAtEnchantingTable(stack) || this == BINDING_CURSE && isWorn(stack) || this == VANISHING_CURSE
				&& (stack.getItem() == Items.compass || stack.getItem() == Items.skull || stack.getItem() == Item.getItemFromBlock(Blocks.pumpkin));
	}

	private static boolean isWorn(final ItemStack stack) {
		// Only which slot it is matters, not who asks.
		return IntStream.range(0, ARMOR_SLOTS).anyMatch(slot -> stack.getItem().isValidArmor(stack, slot, null));
	}

	@Override
	public boolean canApplyTogether(final Enchantment other) {
		return super.canApplyTogether(other) && other != this.excluded;
	}

	/** Without the level if there is only one, and curses in red ({@code Enchantment.getFullname}). */
	@Override
	public String getTranslatedName(final int level) {
		String name = this.maxLevel == 1 && level == 1 ? StatCollector.translateToLocal(this.getName()) : super.getTranslatedName(level);
		return this.feature == Features.CURSES ? EnumChatFormatting.RED + name : name;
	}
}
