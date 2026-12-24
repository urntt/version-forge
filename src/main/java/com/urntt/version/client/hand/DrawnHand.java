package com.urntt.version.client.hand;

import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemStack;

/**
 * Which hand is being drawn. 1.8.9 draws the right one, so for the offhand its code runs a second time, and for a left hand
 * it draws into a mirrored view. Without a holder, everything is as in 1.8.9.
 */
public final class DrawnHand {
	private static EntityLivingBase holder;
	private static boolean isOffhand;
	private static HeldMap map = HeldMap.NONE;

	private DrawnHand() {
	}

	public static void start(final EntityLivingBase drawn, final boolean offhand) {
		holder = drawn;
		isOffhand = offhand;
	}

	public static void end() {
		holder = null;
		isOffhand = false;
		map = HeldMap.NONE;
	}

	/** Tells how the player holds a map in the hand that is being drawn. */
	public static void hold(final HeldMap held) {
		map = held;
	}

	public static HeldMap map() {
		return map;
	}

	public static boolean isDrawing() {
		return holder != null;
	}

	public static boolean isOffhand() {
		return isOffhand;
	}

	public static boolean isLeft() {
		return holder != null && Hands.isLeftHanded(holder) != isOffhand;
	}

	/** The item in the hand of {@code drawn}. */
	public static ItemStack item(final EntityLivingBase drawn) {
		return isOffhand ? Hands.offhand((EntityPlayer) drawn) : drawn.getHeldItem();
	}

	/** Whether an item that {@code player} uses is in this hand. */
	public static boolean isUsed(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$usesOffhand() == isOffhand;
	}

	/** How long {@code player} still uses the item in this hand. */
	public static int useCount(final EntityPlayer player) {
		return isUsed(player) ? player.getItemInUseCount() : 0;
	}

	/** How far this hand swings. */
	public static float swing(final EntityPlayer player, final float partialTicks) {
		return ((TwoHandedPlayer) player).version$swingsOffhand() == isOffhand ? player.getSwingProgress(partialTicks) : 0.0F;
	}

	/** The bobber on the line of the rod in this hand. */
	public static EntityFishHook bobber(final EntityPlayer player) {
		return Hands.fishesWithOffhand(player) == isOffhand ? player.fishEntity : null;
	}

	/** Whether a map is in the drawn hand, and whether the other one holds it too. */
	public enum HeldMap {
		NONE,
		IN_ONE_HAND,
		IN_BOTH_HANDS
	}
}
