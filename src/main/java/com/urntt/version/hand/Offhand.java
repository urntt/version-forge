package com.urntt.version.hand;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.HandsPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

/**
 * {@link Features#OFFHAND}: the second hand of a player, and what they do with it.
 *
 * <p>All of 1.8.9's code, and that of other mods, uses the item in the selected slot of the hotbar. So while a player
 * {@linkplain #act acts} with the offhand, its item is there, and the main hand's is in the offhand.
 */
public final class Offhand {
	/** Its number in the player's inventory, after the armor, and in the window of the inventory, after the hotbar, as in the newer game. */
	public static final int SLOT = 40;
	public static final int WINDOW_SLOT = 45;
	/** The mode of a click that swaps a slot with one of the player's, which is the button. */
	public static final int SWAP_MODE = 2;

	private Offhand() {
	}

	/** Whether {@code player} can hold something in the offhand, which takes a client and a server that know of it. */
	public static boolean applies(final EntityPlayer player) {
		return VersionRules.version(Features.OFFHAND, player) == GameVersion.V26_4_1
				&& (player instanceof EntityPlayerMP ? VersionNetworking.hasMod((EntityPlayerMP) player)
						: VersionMod.proxy.isServers(Features.OFFHAND, GameVersion.V26_4_1));
	}

	/** What {@code player} can use with the offhand, or {@code null}. */
	public static ItemStack usable(final EntityPlayer player) {
		ItemStack stack = get(player);
		return stack != null && applies(player) ? stack : null;
	}

	public static ItemStack get(final EntityPlayer player) {
		return ((OffhandHolder) player.inventory).version$getOffhand();
	}

	public static void set(final EntityPlayer player, final ItemStack stack) {
		((OffhandHolder) player.inventory).version$setOffhand(stack);
	}

	/** The item that {@code player} uses, or would use: that of the hand in which an item is in use. */
	public static ItemStack inUse(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$usesOffhand() && !isActing(player) ? get(player) : player.inventory.getCurrentItem();
	}

	/** The item in the hand that {@code player} swings, or swung last. Other mods ask for it by name. */
	public static ItemStack swung(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$swingsOffhand() && !isActing(player) ? get(player) : player.inventory.getCurrentItem();
	}

	/** The stack of {@code item} that {@code player} holds, for things that either hand is good for, or that of the main hand. */
	public static ItemStack held(final EntityPlayer player, final Item item) {
		ItemStack main = player.inventory.getCurrentItem();
		ItemStack offhand = get(player);
		return (main == null || main.getItem() != item) && offhand != null && offhand.getItem() == item ? offhand : main;
	}

	/** Whether {@code player} acts with the offhand right now. */
	public static boolean isActing(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$offhandSlot() != TwoHandedPlayer.NO_SLOT;
	}

	/** Lets {@code player} do something with the item in the offhand. */
	public static void act(final EntityPlayer player, final Runnable action) {
		boolean started = start(player);
		try {
			action.run();
		} finally {
			if (started) {
				end(player);
			}
		}
	}

	/** Starts what {@link #end} ends. Prefer {@link #act}. Answers with whether it was not going on already. */
	public static boolean start(final EntityPlayer player) {
		if (isActing(player)) {
			return false;
		}
		int slot = player.inventory.currentItem;
		exchange(player, slot);
		((TwoHandedPlayer) player).version$setOffhandSlot(slot);
		return true;
	}

	public static void end(final EntityPlayer player) {
		TwoHandedPlayer hands = (TwoHandedPlayer) player;
		exchange(player, hands.version$offhandSlot());
		hands.version$setOffhandSlot(TwoHandedPlayer.NO_SLOT);
		if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
			((HandConnection) ((EntityPlayerMP) player).playerNetServerHandler).version$sendHeldBack();
		}
	}

	private static void exchange(final EntityPlayer player, final int slot) {
		ItemStack main = player.inventory.mainInventory[slot];
		player.inventory.mainInventory[slot] = get(player);
		set(player, main);
	}

	/** Lets the hands of {@code player} change their items ({@code ServerGamePacketListenerImpl.handlePlayerAction}). */
	public static void swapHands(final EntityPlayerMP player) {
		if (!player.isSpectator() && applies(player)) {
			exchange(player, player.inventory.currentItem);
			player.clearItemInUse();
		}
	}

	/** Swaps what is in a slot of {@code window} with the offhand's ({@code AbstractContainerMenu.doClick}). */
	public static void swapWithSlot(final EntityPlayer player, final Container window, final int number) {
		if (!applies(player) || number < 0 || number >= window.inventorySlots.size()) {
			return;
		}
		Slot slot = window.inventorySlots.get(number);
		ItemStack own = get(player);
		ItemStack other = slot.getStack();
		if (slot instanceof OffhandSlot || other != null && !slot.canTakeStack(player) || own != null && !slot.isItemValid(own)) {
			return;
		}
		int limit = own == null ? 0 : Math.min(slot.getItemStackLimit(own), own.getMaxStackSize());
		if (own != null && own.stackSize > limit) {
			slot.putStack(own.splitStack(limit));
			if (other != null) {
				slot.onPickupFromSlot(player, other);
				giveBack(player, other);
			}
			return;
		}
		set(player, other);
		if (own != null || other != null) {
			slot.putStack(own);
		}
		if (other != null) {
			slot.onPickupFromSlot(player, other);
		}
	}

	private static void giveBack(final EntityPlayer player, final ItemStack stack) {
		int empty = player.inventory.getFirstEmptyStack();
		if (empty >= 0) {
			player.inventory.mainInventory[empty] = stack;
		} else {
			player.dropPlayerItemWithRandomChoice(stack, false);
		}
	}

	/** Remembers which hand {@code player} swings, and tells those who see it before the game does. */
	public static void swing(final EntityPlayer player) {
		if (isDecidedHere(player)) {
			((TwoHandedPlayer) player).version$setSwingsOffhand(isActing(player));
			tell(player);
		}
	}

	/** Remembers in which hand {@code player} uses an item, and tells those who see it. */
	public static void use(final EntityPlayer player) {
		if (isDecidedHere(player)) {
			((TwoHandedPlayer) player).version$setUsesOffhand(isActing(player));
			tell(player);
		}
	}

	/** {@code player} no longer uses an item. Those who see it learn of it with the next tick, which is early enough. */
	public static void stopUsing(final EntityPlayer player) {
		if (isDecidedHere(player)) {
			((TwoHandedPlayer) player).version$setUsesOffhand(false);
		}
	}

	/** Whether this side knows what {@code player} does; a client is only told about other players. */
	private static boolean isDecidedHere(final EntityPlayer player) {
		return !player.worldObj.isRemote || VersionMod.proxy.isOwnPlayer(player);
	}

	/** Called on the server after each tick of a player. */
	static void tick(final EntityPlayerMP player) {
		if (isActing(player)) {
			// Another mod's error ended what the player did.
			end(player);
		}
		ItemStack stack = get(player);
		if (stack != null && !applies(player)) {
			set(player, null);
			giveBack(player, stack);
		}
		tell(player);
	}

	/** Tells everyone who sees {@code player} about their hands, if anything about them changed. */
	private static void tell(final EntityPlayer player) {
		if (!(player instanceof EntityPlayerMP) || ((EntityPlayerMP) player).playerNetServerHandler == null) {
			return;
		}
		HandConnection connection = (HandConnection) ((EntityPlayerMP) player).playerNetServerHandler;
		HandsPayload told = connection.version$toldHands();
		if (told == null || !told.describes(player)) {
			HandsPayload hands = HandsPayload.of(player);
			connection.version$setToldHands(hands);
			((WorldServer) player.worldObj).getEntityTracker().getTrackingPlayers(player)
					.forEach(viewer -> VersionNetworking.sendHands((EntityPlayerMP) viewer, hands));
		}
	}
}
