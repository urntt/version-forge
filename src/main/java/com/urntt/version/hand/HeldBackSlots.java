package com.urntt.version.hand;

import com.urntt.version.mixin.hand.SlotPacketAccessor;
import com.urntt.version.mixin.hand.WindowPacketAccessor;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S30PacketWindowItems;
import org.apache.commons.lang3.ArrayUtils;

/**
 * What the server sends a player about the slots of their inventory. Clients without the mod do not have the offhand's,
 * and while a player acts with the offhand, the items of the hands are in each other's place, so they are only sent
 * afterwards.
 */
public final class HeldBackSlots {
	private static final int INVENTORY_WINDOW = 0;
	private static final int FIRST_HOTBAR_SLOT = 36;

	private boolean hasChanges;
	private boolean hasLoudChanges;
	private boolean hasWindow;
	private boolean hasMainHand;
	private boolean hasOffhand;
	private int mainSlot;

	/** Whether {@code packet} must not be sent. May change it. */
	public boolean holdsBack(final EntityPlayerMP player, final Packet<?> packet) {
		if (packet instanceof S2FPacketSetSlot) {
			SlotPacketAccessor slot = (SlotPacketAccessor) packet;
			return this.holdsBackSlot(player, slot.version$getWindow(), slot.version$getSlot());
		}
		if (!(packet instanceof S30PacketWindowItems)) {
			return false;
		}
		if (Offhand.isActing(player)) {
			this.hasWindow = true;
			return true;
		}
		WindowPacketAccessor window = (WindowPacketAccessor) packet;
		ItemStack[] stacks = window.version$getStacks();
		if (window.version$getWindow() == INVENTORY_WINDOW && stacks.length > Offhand.WINDOW_SLOT && !VersionNetworking.hasMod(player)) {
			window.version$setStacks(ArrayUtils.remove(stacks, Offhand.WINDOW_SLOT));
		}
		return false;
	}

	private boolean holdsBackSlot(final EntityPlayerMP player, final int window, final int number) {
		if (window == INVENTORY_WINDOW && number == Offhand.WINDOW_SLOT && !VersionNetworking.hasMod(player)) {
			return true;
		}
		Container container = window == INVENTORY_WINDOW ? player.inventoryContainer : player.openContainer;
		if (!Offhand.isActing(player) || container.windowId != window || number < 0 || number >= container.inventorySlots.size()) {
			return false;
		}
		Slot slot = container.getSlot(number);
		if (slot.inventory != player.inventory) {
			return false;
		}
		this.mainSlot = ((TwoHandedPlayer) player).version$offhandSlot();
		boolean isMain = slot.getSlotIndex() == Offhand.SLOT;
		boolean isOffhand = slot.getSlotIndex() == this.mainSlot;
		this.hasMainHand |= isMain;
		this.hasOffhand |= isOffhand;
		return isMain || isOffhand;
	}

	/** The changes of a window are looked for when the player is done. */
	public void holdBackChanges(final EntityPlayerMP player) {
		this.hasChanges = true;
		// Set when the client has made the changes itself.
		this.hasLoudChanges |= !player.isChangingQuantityOnly;
	}

	public void send(final EntityPlayerMP player) {
		boolean hadWindow = this.hasWindow;
		boolean hadMainHand = this.hasMainHand;
		boolean hadOffhand = this.hasOffhand;
		this.hasWindow = false;
		this.hasMainHand = false;
		this.hasOffhand = false;
		if (this.hasChanges) {
			boolean wasQuiet = player.isChangingQuantityOnly;
			player.isChangingQuantityOnly = !this.hasLoudChanges;
			this.hasChanges = false;
			this.hasLoudChanges = false;
			player.openContainer.detectAndSendChanges();
			player.isChangingQuantityOnly = wasQuiet;
		}
		if (hadWindow) {
			player.sendContainerToPlayer(player.inventoryContainer);
			if (player.openContainer != player.inventoryContainer) {
				player.sendContainerToPlayer(player.openContainer);
			}
			return;
		}
		if (hadMainHand) {
			player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(INVENTORY_WINDOW, FIRST_HOTBAR_SLOT + this.mainSlot,
					player.inventory.getStackInSlot(this.mainSlot)));
		}
		if (hadOffhand) {
			player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(INVENTORY_WINDOW, Offhand.WINDOW_SLOT, Offhand.get(player)));
		}
	}
}
