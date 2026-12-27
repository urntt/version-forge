package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hand.HandClicks;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.Offhand;
import com.urntt.version.mixin.client.animation.ArmSwingInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.IShearable;

/**
 * What the hand does when the player uses or drops an item or uses one on an entity, for {@link Features#USE_DIP},
 * {@link Features#USE_SWING}, and {@link Features#DROP_SWING}.
 *
 * <p>In the newer game, every use tells whether it succeeded. 1.8.9's only tell what became of the item, so this also
 * takes a use for successful if it was counted in the player's statistics or started something that takes time. A few
 * items do neither on the client and are looked at one by one.
 *
 * <p>These swings are only drawn. The server is not told, because it would show other players and its plugins a swing
 * that 1.8.9 does not have.
 */
public final class ItemUses {
	private static boolean counted;
	private static boolean wasUsing;

	private ItemUses() {
	}

	/** Called before the player uses an item in the air. */
	public static void start(final EntityPlayer player) {
		counted = false;
		wasUsing = player.isUsingItem();
	}

	/** Called when a use did something, which the game may not tell otherwise. */
	public static void count(final EntityPlayer player) {
		counted = counted || player == Minecraft.getMinecraft().thePlayer;
	}

	/**
	 * Swings the arm after the player used {@code item} in the air, if the newer game would.
	 *
	 * @param changed whether the use changed the item, which lets the hand dip in 1.8.9
	 * @return whether the hand dips
	 */
	public static boolean finish(final EntityPlayer player, final ItemStack item, final boolean changed) {
		if (player.isSpectator()) {
			return changed;
		}
		boolean started = !wasUsing && player.isUsingItem();
		boolean succeeded = item.getItem() != Items.carrot_on_a_stick && (changed || started || counted || succeedsUncounted(player, item));
		if (succeeded) {
			HandClicks.settle();
		}
		if (succeeded && !started && isNewer(Features.USE_SWING)) {
			swing(player);
		}
		return isNewer(Features.USE_DIP) ? succeeded : changed;
	}

	/** Whether the use of an item succeeds of which 1.8.9 only knows on the server, or does not count it. */
	private static boolean succeedsUncounted(final EntityPlayer player, final ItemStack stack) {
		Item item = stack.getItem();
		if (item instanceof ItemFishingRod) {
			return true;
		}
		if (item == Items.ender_eye) {
			MovingObjectPosition target = target(player, false);
			return target == null || player.worldObj.getBlockState(target.getBlockPos()).getBlock() != Blocks.end_portal_frame;
		}
		return item instanceof ItemMonsterPlacer && target(player, true) != null;
	}

	/** The block that the player looks at, or null. */
	private static MovingObjectPosition target(final EntityPlayer player, final boolean liquids) {
		Vec3 eyes = player.getPositionEyes(1.0F);
		Vec3 look = player.getLook(1.0F);
		double reach = Minecraft.getMinecraft().playerController.getBlockReachDistance();
		Vec3 end = eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
		MovingObjectPosition target = player.worldObj.rayTraceBlocks(eyes, end, liquids);
		return target != null && target.typeOfHit == MovingObjectType.BLOCK ? target : null;
	}

	/** Swings the arm after the player used {@code target}, if the newer game would. {@code succeeded} is what the client knows. */
	public static void swingAt(final EntityPlayer player, final Entity target, final boolean succeeded) {
		if (!player.isSpectator() && (succeeded ? !isEmptyHanded(player, target) : succeedsOnServer(player, target))) {
			HandClicks.settle();
			if (isNewer(Features.USE_SWING)) {
				swing(player);
			}
		}
	}

	/** An empty item frame does nothing for an empty hand, but 1.8.9 says it did. */
	private static boolean isEmptyHanded(final EntityPlayer player, final Entity target) {
		return target instanceof EntityItemFrame && ((EntityItemFrame) target).getDisplayedItem() == null && player.getHeldItem() == null;
	}

	/** Whether the player shears, sits on, or tells to sit {@code target}, which only 1.8.9's server knows. */
	private static boolean succeedsOnServer(final EntityPlayer player, final Entity target) {
		ItemStack held = player.getHeldItem();
		if (held != null && held.getItem() instanceof ItemShears && target instanceof IShearable) {
			return ((IShearable) target).isShearable(held, target.worldObj, target.getPosition());
		}
		if (target instanceof EntityPig) {
			return ((EntityPig) target).getSaddled() && target.riddenByEntity == null;
		}
		if (target instanceof EntityTameable) {
			EntityTameable pet = (EntityTameable) target;
			return pet.isTamed() && pet.isOwner(player) && !pet.isBreedingItem(held);
		}
		return false;
	}

	/** Called when the player drops {@code item}. */
	public static void drop(final EntityPlayer player, final ItemStack item) {
		if (player instanceof EntityPlayerSP && item != null && !player.isSpectator() && isNewer(Features.DROP_SWING)) {
			swing(player);
		}
	}

	/** Called while the player uses an item, before the game throws away the clicks, for {@link NewerOption#SWING_ON_CLICKS}. */
	public static void click(final EntityPlayer player) {
		if (NewerOption.SWING_ON_CLICKS.isOn() && VersionRules.client(Features.SWING_WHILE_USING) == GameVersion.V1_7_10) {
			swing(player);
		}
	}

	private static void swing(final EntityPlayer player) {
		// As the game starts a swing: not again in the first half of another one.
		if (!player.isSwingInProgress || player.swingProgressInt < 0
				|| player.swingProgressInt >= ((ArmSwingInvoker) player).version$getSwingDuration() / 2) {
			player.swingProgressInt = -1;
			player.isSwingInProgress = true;
			Offhand.swing(player);
		}
	}

	private static boolean isNewer(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}
}
