package com.urntt.version.hand;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * The offhand in the window of the inventory. It is always there, so that both sides count the same slots, and the
 * server leaves it out of what it tells clients without the mod. Where it does nothing, it is out of sight.
 */
public final class OffhandSlot extends Slot {
	/** Next to the picture of the player, which is 3 pixels wider in 1.8.9. */
	private static final int LEFT = 80;
	private static final int TOP = 62;
	private static final int HIDDEN = -2000;

	private final InventoryPlayer hands;

	public OffhandSlot(final InventoryPlayer hands) {
		super(hands, Offhand.SLOT, HIDDEN, TOP);
		this.hands = hands;
	}

	@Override
	public boolean isItemValid(final ItemStack stack) {
		return Offhand.applies(this.hands.player);
	}

	/** Called on the client before it draws the window. */
	public void show(final boolean isShown) {
		this.xDisplayPosition = isShown ? LEFT : HIDDEN;
	}
}
