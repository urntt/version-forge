package com.urntt.version.client.creative;

import net.minecraft.creativetab.CreativeTabs;

/** 26.4.1's pages of the creative inventory, in the order in which the search goes through them. */
public enum CreativeCategory {
	BUILDING_BLOCKS("building_blocks", true, 0, "brick_block", CreativeTabs.tabBlock),
	COLORED_BLOCKS("colored_blocks", true, 1, "wool:9"),
	NATURAL_BLOCKS("natural_blocks", true, 2, "grass"),
	FUNCTIONAL_BLOCKS("functional_blocks", true, 3, "sign", CreativeTabs.tabDecorations),
	REDSTONE_BLOCKS("redstone_blocks", true, 4, "redstone", CreativeTabs.tabRedstone),
	/** The hotbars that the player has saved. */
	HOTBARS("hotbars", true, 5, "bookshelf"),
	TOOLS("tools_and_utilities", false, 0, "diamond_pickaxe", CreativeTabs.tabTools, CreativeTabs.tabTransport),
	COMBAT("combat", false, 1, "diamond_sword", CreativeTabs.tabCombat),
	FOOD("food_and_drinks", false, 2, "golden_apple", CreativeTabs.tabFood),
	INGREDIENTS("ingredients", false, 3, "iron_ingot", CreativeTabs.tabMaterials, CreativeTabs.tabBrewing, CreativeTabs.tabMisc),
	SPAWN_EGGS("spawn_eggs", false, 4, "spawn_egg:50"),
	/** What only commands give in 1.8.9. */
	OPERATOR("op_blocks", false, 5, "command_block");

	/** The column of the search, and below it, of the inventory. */
	static final int LAST_COLUMN = 6;

	private final String id;
	private final boolean isTop;
	private final int column;
	private final String icon;
	private final CreativeTabs[] older;

	CreativeCategory(final String id, final boolean isTop, final int column, final String icon, final CreativeTabs... older) {
		this.id = id;
		this.isTop = isTop;
		this.column = column;
		this.icon = icon;
		this.older = older;
	}

	/** The name of its list in {@code creative_tabs.json} and in the translations. */
	public String id() {
		return this.id;
	}

	boolean isTop() {
		return this.isTop;
	}

	int column() {
		return this.column;
	}

	/** The name of an item, as in {@link CreativeItems}. */
	String icon() {
		return this.icon;
	}

	/** Whether items of vanilla's page {@code tab} that no newer page has, such as those of other mods, go here. */
	boolean replaces(final CreativeTabs tab) {
		for (CreativeTabs replaced : this.older) {
			if (replaced == tab) {
				return true;
			}
		}
		return false;
	}
}
