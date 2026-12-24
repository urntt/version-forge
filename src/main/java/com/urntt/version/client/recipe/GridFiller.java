package com.urntt.version.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Puts what a recipe takes into the crafting grid, with the clicks that a player would need for it: 1.8.9's servers know no
 * other way. How much that is, and when nothing happens, is as 26.4.1's servers do it ({@code ServerPlaceRecipe}).
 */
final class GridFiller {
	private static final int OUTSIDE = -999;
	private static final int LEFT = 0;
	private static final int RIGHT = 1;
	private static final int PICK_UP = 0;
	private static final int QUICK_MOVE = 1;
	private static final int DRAG = 5;
	private static final int MOST_ROUNDS = 64;

	private final Container container;
	private final List<Slot> grid;
	private final int width;
	private final int height;
	/** The slots of the player's inventory without armor, from the hotbar on. */
	private final Slot[] inventory = new Slot[InventoryPlayer.getHotbarSize() * 4];

	GridFiller(final Container container, final InventoryCrafting grid) {
		this.container = container;
		this.width = grid.getWidth();
		this.height = grid.getHeight();
		this.grid = new ArrayList<>();
		for (Slot slot : container.inventorySlots) {
			if (slot.inventory == grid) {
				this.grid.add(slot);
			} else if (slot.inventory instanceof InventoryPlayer && slot.getSlotIndex() < this.inventory.length) {
				this.inventory[slot.getSlotIndex()] = slot;
			}
		}
	}

	private static EntityPlayer player() {
		return Minecraft.getMinecraft().thePlayer;
	}

	private static ItemStack held() {
		return player().inventory.getItemStack();
	}

	int width() {
		return this.width;
	}

	int height() {
		return this.height;
	}

	Slot gridSlot(final int index) {
		return this.grid.get(index);
	}

	/** What there is to craft with: the inventory and what is in the grid already. */
	Supplies supplies() {
		Supplies supplies = new Supplies();
		this.grid.forEach(slot -> supplies.add(slot.getStack()));
		for (Slot slot : this.inventory) {
			supplies.add(slot.getStack());
		}
		return supplies;
	}

	/**
	 * Places {@code recipe} once, or once more if it is there already, or as often as possible. Answers with whether there was
	 * enough for it. If not, the grid is only emptied.
	 */
	boolean place(final BookRecipe recipe, final boolean asMuchAsPossible) {
		Supplies supplies = this.supplies();
		int most = supplies.most(recipe);
		if (!this.canEmpty()) {
			return true;
		}
		if (most == 0) {
			this.withEmptyHand(() -> this.keep(new ItemStack[this.grid.size()], 0));
			return false;
		}
		int times = asMuchAsPossible ? most : 1;
		if (recipe.matches((InventoryCrafting) this.grid.get(0).inventory, player().worldObj)) {
			int fewest = Integer.MAX_VALUE;
			for (Slot slot : this.grid) {
				if (slot.getHasStack()) {
					if (Math.min(most, slot.getStack().getMaxStackSize()) <= slot.getStack().stackSize) {
						return true;
					}
					fewest = Math.min(fewest, slot.getStack().stackSize);
				}
			}
			times = asMuchAsPossible ? most : fewest + 1;
		}
		ItemStack[] chosen = supplies.choose(recipe, times);
		if (chosen == null) {
			return true;
		}
		int limit = times;
		for (ItemStack stack : chosen) {
			limit = stack == null ? limit : Math.min(limit, stack.getMaxStackSize());
		}
		if (limit < times) {
			chosen = supplies.choose(recipe, limit);
		}
		ItemStack[] wanted = new ItemStack[this.grid.size()];
		for (int cell = 0; cell < chosen.length; cell++) {
			if (chosen[cell] != null) {
				wanted[recipe.slot(cell, this.width, this.height)] = chosen[cell];
			}
		}
		int amount = limit;
		this.withEmptyHand(() -> {
			if (this.keep(wanted, amount)) {
				this.fill(wanted, amount);
			}
		});
		return true;
	}

	/** Whether everything in the grid has room in the inventory. */
	private boolean canEmpty() {
		int free = 0;
		for (Slot slot : this.inventory) {
			free += slot.getHasStack() ? 0 : 1;
		}
		for (Slot slot : this.grid) {
			if (slot.getHasStack() && !this.hasRoom(slot.getStack())) {
				free--;
			}
		}
		return free >= 0;
	}

	private boolean hasRoom(final ItemStack stack) {
		int room = 0;
		for (Slot slot : this.inventory) {
			if (slot.getHasStack() && stack.isStackable() && Supplies.isSameKind(slot.getStack(), stack)) {
				room += slot.getStack().getMaxStackSize() - slot.getStack().stackSize;
			}
		}
		return room >= stack.stackSize;
	}

	/** Puts what the player holds with the mouse aside while something is done, if there is room. */
	private void withEmptyHand(final Runnable action) {
		Slot aside = null;
		if (held() != null) {
			for (Slot slot : this.inventory) {
				if (!slot.getHasStack()) {
					aside = slot;
				}
			}
			if (aside == null) {
				return;
			}
			this.click(aside, LEFT, PICK_UP);
		}
		action.run();
		if (aside != null) {
			this.click(aside, LEFT, PICK_UP);
		}
	}

	/** Takes out of the grid what is not wanted there. Answers with whether that worked. */
	private boolean keep(final ItemStack[] wanted, final int amount) {
		for (int index = 0; index < wanted.length; index++) {
			Slot slot = this.grid.get(index);
			if (slot.getHasStack() && (wanted[index] == null || !Supplies.isSameKind(slot.getStack(), wanted[index])
					|| slot.getStack().stackSize > amount)) {
				this.click(slot, LEFT, QUICK_MOVE);
				if (slot.getHasStack()) {
					return false;
				}
			}
		}
		return true;
	}

	private void fill(final ItemStack[] wanted, final int amount) {
		for (Slot source : this.inventory) {
			for (int index = 0; index < wanted.length; index++) {
				if (wanted[index] != null && source.getHasStack() && Supplies.isSameKind(source.getStack(), wanted[index])) {
					this.moveFrom(source, wanted, wanted[index], amount);
				}
			}
		}
	}

	/** The slots that are to get more of {@code kind}. */
	private List<Slot> open(final ItemStack[] wanted, final ItemStack kind, final int amount) {
		List<Slot> open = new ArrayList<>();
		for (int index = 0; index < wanted.length; index++) {
			if (wanted[index] == kind && missing(this.grid.get(index), amount) > 0) {
				open.add(this.grid.get(index));
			}
		}
		return open;
	}

	private static int missing(final Slot slot, final int amount) {
		return amount - (slot.getHasStack() ? slot.getStack().stackSize : 0);
	}

	/** Spreads a stack over the slots that need it, and puts the rest back. */
	private void moveFrom(final Slot source, final ItemStack[] wanted, final ItemStack kind, final int amount) {
		List<Slot> open = this.open(wanted, kind, amount);
		if (open.isEmpty()) {
			return;
		}
		int total = open.stream().mapToInt(slot -> missing(slot, amount)).sum();
		int half = (source.getStack().stackSize + 1) / 2;
		this.click(source, total <= half ? RIGHT : LEFT, PICK_UP);
		// More rounds than that would mean that the clicks do nothing.
		for (int round = 0; round < MOST_ROUNDS && held() != null && !open.isEmpty(); round++) {
			int fewest = open.stream().mapToInt(slot -> missing(slot, amount)).min().getAsInt();
			int each = held().stackSize / open.size();
			int surplus = held().stackSize - fewest * open.size();
			if (each > 0 && surplus <= 0) {
				this.spread(open);
			} else if (each > 0 && surplus < fewest * open.size()) {
				for (int item = 0; item < surplus; item++) {
					this.click(source, RIGHT, PICK_UP);
				}
			} else {
				for (Slot slot : open) {
					if (held() != null) {
						this.click(slot, RIGHT, PICK_UP);
					}
				}
			}
			open = this.open(wanted, kind, amount);
		}
		if (held() != null) {
			this.click(source, LEFT, PICK_UP);
		}
	}

	/** Gives each slot the same amount, as dragging over them does. */
	private void spread(final List<Slot> slots) {
		if (slots.size() == 1) {
			this.click(slots.get(0), LEFT, PICK_UP);
			return;
		}
		this.click(OUTSIDE, Container.func_94534_d(0, LEFT), DRAG);
		slots.forEach(slot -> this.click(slot, Container.func_94534_d(1, LEFT), DRAG));
		this.click(OUTSIDE, Container.func_94534_d(2, LEFT), DRAG);
	}

	private void click(final Slot slot, final int button, final int mode) {
		this.click(slot.slotNumber, button, mode);
	}

	private void click(final int slot, final int button, final int mode) {
		Minecraft.getMinecraft().playerController.windowClick(this.container.windowId, slot, button, mode, player());
	}
}
