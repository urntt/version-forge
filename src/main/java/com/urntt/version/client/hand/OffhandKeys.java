package com.urntt.version.client.hand;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.creative.CreativePages;
import com.urntt.version.client.hud.SavedHotbars;
import com.urntt.version.hand.Offhand;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** The key that swaps the hands, pressed while the cursor is at a slot ({@code AbstractContainerScreen.checkHotbarKeyPressed}). */
public final class OffhandKeys {
	private OffhandKeys() {
	}

	/**
	 * Swaps {@code slot} with the offhand if {@code keyCode} says so.
	 *
	 * @param clickSlot lets the screen click the slot, with a button
	 * @return whether it did
	 */
	public static boolean press(final GuiContainer screen, final EntityPlayer player, final Slot slot, final int keyCode,
			final Clicker clickSlot) {
		if (slot == null || !ClientProxy.ownHands().isSwapKey(keyCode) || player.inventory.getItemStack() != null
				|| !Offhand.applies(player)) {
			return false;
		}
		if (!(screen instanceof GuiContainerCreative)) {
			clickSlot.click(Offhand.SLOT, Offhand.SWAP_MODE);
			return true;
		}
		CreativeTabs tab = CreativePages.tabs()[((GuiContainerCreative) screen).getSelectedTabIndex()];
		if (tab.hasSearchBar()) {
			// The key types a letter.
			return false;
		}
		if (tab == CreativeTabs.tabInventory || slot.inventory == player.inventory) {
			clickSlot.click(Offhand.SLOT, Offhand.SWAP_MODE);
		} else if (slot.getHasStack() && !SavedHotbars.isHint(slot.getStack())) {
			ItemStack stack = slot.getStack().copy();
			stack.stackSize = stack.getMaxStackSize();
			Offhand.set(player, stack);
		}
		// Tells the server about the offhand, which decides nothing in creative mode.
		player.inventoryContainer.detectAndSendChanges();
		return true;
	}

	/** Clicks the slot at the cursor. */
	public interface Clicker {
		void click(int button, int mode);
	}
}
