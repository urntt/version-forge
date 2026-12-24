package com.urntt.version.client.item;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/**
 * Items that change places without the inventory screen: {@link Features#PICK_INVENTORY} and {@link Features#ARMOR_SWAP}. In
 * 26.4.1 the server does it. In 1.8.9 the client can only ask for it as if the player pressed a number key over a slot of
 * their inventory, which every server understands.
 */
public final class InventorySwaps {
	private static final int HOTBAR = 9;
	/** The player's own inventory, and what a click with a number key is there. */
	private static final int OWN_WINDOW = 0;
	private static final int SWAP = 2;
	/** The slot of the head; those below it follow. {@link EntityLiving#getArmorPosition} counts from the feet, which are 1. */
	private static final int HEAD_SLOT = 5;
	private static final int HEAD = 4;

	private InventorySwaps() {
	}

	/**
	 * Gets what {@code target} is into the player's hand from the part of the inventory that is not the hotbar ({@code
	 * Inventory.pickSlot}). Answers with whether it was there. Like 1.8.9, it only knows blocks.
	 */
	public static boolean pick(final MovingObjectPosition target, final EntityPlayer player, final World world) {
		if (VersionRules.client(Features.PICK_INVENTORY) != GameVersion.V26_4_1 || !canSwap(player)
				|| target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
			return false;
		}
		BlockPos pos = target.getBlockPos();
		IBlockState state = world.getBlockState(pos);
		ItemStack picked = state.getBlock().isAir(world, pos) ? null : state.getBlock().getPickBlock(target, world, pos, player);
		int slot = picked == null ? -1 : find(player.inventory, picked);
		if (slot < HOTBAR) {
			return false;
		}
		int free = suitableSlot(player.inventory);
		swap(player, slot, free);
		player.inventory.currentItem = free;
		return true;
	}

	/** The first slot with {@code picked}, or -1. */
	private static int find(final InventoryPlayer inventory, final ItemStack picked) {
		for (int slot = 0; slot < inventory.mainInventory.length; slot++) {
			ItemStack stack = inventory.mainInventory[slot];
			if (stack != null && stack.isItemEqual(picked) && ItemStack.areItemStackTagsEqual(stack, picked)) {
				return slot;
			}
		}
		return -1;
	}

	/** Where a picked item goes: the next empty slot of the hotbar from the selected one on, else the next without an enchantment. */
	private static int suitableSlot(final InventoryPlayer inventory) {
		for (int i = 0; i < HOTBAR; i++) {
			int slot = (inventory.currentItem + i) % HOTBAR;
			if (inventory.mainInventory[slot] == null) {
				return slot;
			}
		}
		for (int i = 0; i < HOTBAR; i++) {
			int slot = (inventory.currentItem + i) % HOTBAR;
			if (!inventory.mainInventory[slot].isItemEnchanted()) {
				return slot;
			}
		}
		return inventory.currentItem;
	}

	/** Swaps the armor in the player's hand with what they wear in its place ({@code Equippable.swapWithEquipmentSlot}). */
	public static boolean putOn(final EntityPlayer player, final ItemStack held) {
		if (VersionRules.client(Features.ARMOR_SWAP) != GameVersion.V26_4_1 || !(held.getItem() instanceof ItemArmor) || !canSwap(player)
				|| player.isSpectator()) {
			return false;
		}
		int position = EntityLiving.getArmorPosition(held);
		ItemStack worn = player.getEquipmentInSlot(position);
		// Vanilla puts armor on when there is none.
		int slot = HEAD_SLOT + HEAD - position;
		if (worn == null || ItemStack.areItemStacksEqual(held, worn) || !player.inventoryContainer.getSlot(slot).canTakeStack(player)) {
			return false;
		}
		swap(player, slot, player.inventory.currentItem);
		return true;
	}

	/** Clicks only reach the player's own inventory while no other one is open. */
	private static boolean canSwap(final EntityPlayer player) {
		return player.openContainer == player.inventoryContainer;
	}

	private static void swap(final EntityPlayer player, final int slot, final int hotbarSlot) {
		Minecraft.getMinecraft().playerController.windowClick(OWN_WINDOW, slot, hotbarSlot, SWAP, player);
	}
}
