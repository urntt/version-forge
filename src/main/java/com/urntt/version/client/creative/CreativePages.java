package com.urntt.version.client.creative;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.creative.CreativeWindowAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

/**
 * {@link Features#CREATIVE_TABS} and {@link NewerOption#OPERATOR_TAB}: the pages that the creative inventory has while it
 * is open.
 *
 * <p>26.4.1's ten pages take the places of vanilla's in a copy of its array, so the search, the inventory, and the pages of
 * other mods stay where they are. The saved hotbars and the operator's page come after all of them, with a gap that keeps
 * vanilla from drawing them; {@link CreativeTabLayout} does that.
 */
public final class CreativePages {
	/** How many pages vanilla shows at once, and how many of other mods. */
	private static final int VANILLA_COUNT = 12;
	private static final int OTHERS_PER_SCREEN = 10;
	private static CreativePages current = new CreativePages(false, false);

	private final boolean isNewer;
	private final CreativeTabs[] tabs;
	private final int counted;
	private final List<NewerTab> extra = new ArrayList<>();
	private final CreativeItems items;

	private CreativePages(final boolean isNewer, final boolean hasOperator) {
		CreativeTabs[] vanilla = CreativeTabs.creativeTabArray;
		this.isNewer = isNewer;
		Set<CreativeCategory> categories = isNewer ? EnumSet.allOf(CreativeCategory.class) : EnumSet.noneOf(CreativeCategory.class);
		if (hasOperator) {
			categories.add(CreativeCategory.OPERATOR);
		} else {
			categories.remove(CreativeCategory.OPERATOR);
		}
		if (isNewer) {
			if (VersionRules.client(Features.SAVED_HOTBARS) != GameVersion.V26_4_1) {
				categories.remove(CreativeCategory.HOTBARS);
			}
			this.counted = vanilla.length;
			int screens = vanilla.length > VANILLA_COUNT ? (vanilla.length - VANILLA_COUNT) / OTHERS_PER_SCREEN + 2 : 1;
			int next = screens * OTHERS_PER_SCREEN + 2;
			this.tabs = Arrays.copyOf(vanilla, next + 2);
			for (CreativeCategory category : categories) {
				if (category == CreativeCategory.HOTBARS || category == CreativeCategory.OPERATOR) {
					NewerTab tab = NewerTab.create(next++, category, this);
					this.tabs[tab.getTabIndex()] = tab;
					this.extra.add(tab);
				} else {
					int index = category.column() + (category.isTop() ? 0 : CreativeTabs.tabAllSearch.getTabIndex() + 1);
					this.tabs[index] = NewerTab.create(index, category, this);
				}
			}
			this.items = new CreativeItems(categories, Arrays.asList(vanilla).subList(VANILLA_COUNT, vanilla.length));
		} else if (hasOperator) {
			this.tabs = Arrays.copyOf(vanilla, vanilla.length + 1);
			this.tabs[vanilla.length] = NewerTab.create(vanilla.length, CreativeCategory.OPERATOR, this);
			this.counted = this.tabs.length;
			this.items = new CreativeItems(categories, new ArrayList<>());
		} else {
			this.tabs = vanilla;
			this.counted = vanilla.length;
			this.items = null;
		}
	}

	/** The creative inventory opens. */
	public static void open() {
		current = new CreativePages(VersionRules.client(Features.CREATIVE_TABS) == GameVersion.V26_4_1, NewerOption.OPERATOR_TAB.isOn());
	}

	/** Whether the pages are 26.4.1's. */
	public static boolean isNewer() {
		return current.isNewer;
	}

	/** The pages by their index, with {@code null} for none. */
	public static CreativeTabs[] tabs() {
		return current.items == null ? CreativeTabs.creativeTabArray : current.tabs;
	}

	/** The index of the page to open instead of {@code index}. */
	public static int existing(final int index) {
		CreativeTabs[] tabs = tabs();
		return index >= 0 && index < tabs.length && tabs[index] != null ? index : 0;
	}

	/** The number of pages that vanilla puts on its screens. */
	public static int counted() {
		return current.items == null ? CreativeTabs.creativeTabArray.length : current.counted;
	}

	/** The screen to show instead of {@code screen}. */
	public static int existingScreen(final int screen) {
		return counted() > VANILLA_COUNT ? screen : 0;
	}

	/** The pages that vanilla does not draw. */
	public static List<? extends CreativeTabs> extra() {
		return current.extra;
	}

	/** Whether {@code tab} is there on each screen. */
	static boolean isAlwaysThere(final CreativeTabs tab) {
		return tab == CreativeTabs.tabAllSearch || tab == CreativeTabs.tabInventory || current.extra.contains(tab);
	}

	/** Puts what 26.4.1's search goes through into the creative inventory's {@code window}. */
	public static void listSearched(final Container window) {
		List<ItemStack> list = ((CreativeWindowAccessor) window).version$items();
		list.clear();
		list.addAll(current.items.searched());
	}

	List<ItemStack> items(final CreativeCategory category) {
		return category == CreativeCategory.HOTBARS ? ClientProxy.savedHotbars().list() : this.items.of(category);
	}

	/** Whether 26.4.1 names the pages that have an item when {@code tab} is open, also for one that the page offers. */
	public static boolean namesPages(final CreativeTabs tab) {
		return tab == CreativeTabs.tabAllSearch || tab == CreativeTabs.tabInventory
				|| tab instanceof NewerTab && ((NewerTab) tab).category() == CreativeCategory.HOTBARS;
	}

	/** The names of the pages that have {@code stack}. */
	public static List<String> pagesOf(final ItemStack stack) {
		List<String> names = new ArrayList<>();
		for (CreativeCategory category : current.items.placesOf(stack)) {
			names.add(I18n.format("itemGroup.version." + category.id()));
		}
		for (CreativeTabs tab : stack.getItem().getCreativeTabs()) {
			if (tab != null && tab.getTabIndex() >= VANILLA_COUNT) {
				names.add(I18n.format(tab.getTranslatedTabLabel()));
			}
		}
		return names;
	}
}
