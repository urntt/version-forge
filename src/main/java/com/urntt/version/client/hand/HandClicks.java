package com.urntt.version.client.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemRedstone;
import net.minecraft.item.ItemReed;
import net.minecraft.item.ItemSeedFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

/**
 * Right clicks with two hands ({@code Minecraft.startUseItem}): the main hand's comes first, and the offhand's only if that
 * did nothing. 1.8.9 does not say so in one place, so whoever knows calls {@link #settle}.
 *
 * <p>The newer game has no blocking with swords, so there the other hand uses its item. A sword only blocks if that does
 * nothing.
 */
public final class HandClicks {
	private static boolean isClick;
	private static boolean isSettled;
	private static boolean isSwordWaiting;

	private HandClicks() {
	}

	/** Called when one hand's click starts. */
	public static void start(final EntityPlayerSP player) {
		isClick = true;
		isSettled = false;
		if (!Offhand.isActing(player)) {
			isSwordWaiting = false;
		}
	}

	/** Called when a hand did something, or when what it tried may not be tried with the other one. */
	public static void settle() {
		isSettled = true;
	}

	/**
	 * Called when a hand clicked on a block with {@code stack}.
	 *
	 * @param succeeded whether that did something; a block that could not be placed ends the click too
	 */
	public static void clickBlock(final ItemStack stack, final boolean succeeded) {
		if (succeeded || stack != null && isPlaced(stack.getItem())) {
			settle();
		}
	}

	/** Whether {@code item} is a block in the newer game. */
	private static boolean isPlaced(final Item item) {
		return item instanceof ItemBlock || item instanceof ItemReed || item instanceof ItemDoor || item instanceof ItemBed
				|| item instanceof ItemSign || item instanceof ItemSkull || item instanceof ItemRedstone || item instanceof ItemSeeds
				|| item instanceof ItemSeedFood;
	}

	/** Whether the main hand's {@code stack} is only used after the offhand's. */
	public static boolean waits(final EntityPlayerSP player, final ItemStack stack) {
		// Something else that blocks, such as another mod's shield, has its use in the newer game.
		boolean waits = !Offhand.isActing(player) && Offhand.usable(player) != null && stack.getItem() instanceof ItemSword;
		isSwordWaiting |= waits;
		return waits;
	}

	/**
	 * Called at the end of each hand's click.
	 *
	 * @param click    the click of one hand
	 * @param useSword uses the item in the main hand
	 */
	public static void finish(final EntityPlayerSP player, final Runnable click, final Runnable useSword) {
		if (!isClick) {
			return;
		}
		isClick = false;
		if (player.isSpectator() || Offhand.isActing(player) || isSettled || Offhand.usable(player) == null) {
			return;
		}
		Offhand.act(player, click);
		if (isSwordWaiting && !isSettled) {
			useSword.run();
		}
	}
}
