package com.urntt.version.client.creative;

import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** A page of {@link CreativePages}. Vanilla's own array of pages does not have it, so other mods do not find it. */
final class NewerTab extends CreativeTabs {
	private final CreativeCategory category;
	private final CreativePages pages;

	private NewerTab(final int index, final CreativeCategory category, final CreativePages pages) {
		super(index, category.id());
		this.category = category;
		this.pages = pages;
	}

	static NewerTab create(final int index, final CreativeCategory category, final CreativePages pages) {
		// The constructor puts the page into the array.
		CreativeTabs[] vanilla = CreativeTabs.creativeTabArray;
		CreativeTabs.creativeTabArray = new CreativeTabs[index + 1];
		try {
			return new NewerTab(index, category, pages);
		} finally {
			CreativeTabs.creativeTabArray = vanilla;
		}
	}

	CreativeCategory category() {
		return this.category;
	}

	@Override
	public String getTranslatedTabLabel() {
		return "itemGroup.version." + this.category.id();
	}

	@Override
	public ItemStack getIconItemStack() {
		return CreativeItems.stack(this.category.icon());
	}

	@Override
	public Item getTabIconItem() {
		return this.getIconItemStack().getItem();
	}

	@Override
	public void displayAllReleventItems(final List<ItemStack> items) {
		items.addAll(this.pages.items(this.category));
	}
}
