package com.urntt.version.client.hand;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedItems;
import com.urntt.version.hand.TwoHandedPlayer;
import com.urntt.version.network.ArmsPayload;
import com.urntt.version.network.HandsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;

/** What the client shows of the hands of those it draws. */
public final class Hands {
	private Hands() {
	}

	/** Whether the main hand is the left one. */
	public static boolean isLeftHanded(final EntityLivingBase holder) {
		return holder == Minecraft.getMinecraft().thePlayer ? NewerOption.MAIN_HAND.isOn()
				: holder instanceof EntityPlayer && ((TwoHandedPlayer) holder).version$isLeftHanded();
	}

	/** What {@code player} holds in the offhand, or {@code null} if that is nothing or the hand does not count. */
	public static ItemStack offhand(final EntityPlayer player) {
		return player == Minecraft.getMinecraft().thePlayer ? Offhand.usable(player) : Offhand.get(player);
	}

	/** Whether the left arm swings, or swung last. */
	public static boolean swingsLeft(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$swingsOffhand() != isLeftHanded(player);
	}

	/** Whether the item in use is in the left hand. */
	public static boolean usesLeft(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$usesOffhand() != isLeftHanded(player);
	}

	/**
	 * Whether {@code player} sees that hand of theirs: a drawn bow hides the other, and so does a loaded crossbow
	 * ({@code evaluateWhichHandsToRender}).
	 */
	public static boolean isInView(final EntityPlayer player, final boolean isOffhand) {
		ItemStack offhand = offhand(player);
		if (offhand == null) {
			return true;
		}
		if (player.getItemInUseCount() <= 0) {
			return !isOffhand || !TwoHandedItems.isLoaded(player.inventory.getCurrentItem());
		}
		boolean usesOffhand = ((TwoHandedPlayer) player).version$usesOffhand();
		ItemStack used = player.getItemInUse();
		if (used.getItemUseAction() == EnumAction.BOW || TwoHandedItems.isOne(used)) {
			return usesOffhand == isOffhand;
		}
		return !isOffhand || usesOffhand || !TwoHandedItems.isLoaded(offhand);
	}

	/** Whether a fishing line comes from the offhand: only if there is no rod in the main hand ({@code FishingHookRenderer.getHoldingArm}). */
	public static boolean fishesWithOffhand(final EntityPlayer player) {
		return !isRod(player.inventory.getCurrentItem()) && isRod(offhand(player));
	}

	private static boolean isRod(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemFishingRod;
	}

	/** Called when the server tells about the hands of another player. */
	public static void onTold(final HandsPayload hands) {
		EntityPlayer player = other(hands.entityId());
		if (player != null) {
			hands.applyTo(player);
		}
	}

	/** Called when a newer server tells how another player acts with their arms. */
	public static void onTold(final ArmsPayload arms) {
		EntityPlayer player = other(arms.entityId());
		if (player != null) {
			arms.applyTo((TwoHandedPlayer) player);
		}
	}

	/** Called when the server tells that the entity with the {@code number} holds {@code stack}. A newer one means an offhand by some. */
	public static void onHeld(final int number, final ItemStack stack) {
		EntityPlayer player = number < 0 ? other(ArmsPayload.holder(number)) : null;
		if (player != null) {
			Offhand.set(player, stack);
		}
	}

	/** The player with the {@code number}, if it is not the client's own, or {@code null}. */
	private static EntityPlayer other(final int number) {
		Minecraft client = Minecraft.getMinecraft();
		Entity entity = client.theWorld == null ? null : client.theWorld.getEntityByID(number);
		return entity instanceof EntityPlayer && entity != client.thePlayer ? (EntityPlayer) entity : null;
	}
}
