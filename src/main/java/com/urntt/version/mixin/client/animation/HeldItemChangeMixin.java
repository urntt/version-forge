package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#HELD_COUNT} and {@link Features#HELD_WEAR}: which changes of the held item the hand does not show. */
@Mixin(ItemRenderer.class)
public abstract class HeldItemChangeMixin {
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	private ItemStack itemToRender;
	@Shadow
	private int equippedItemSlot;

	/** Compares the item in the hand with the one that the player holds now, and lets the hand take that at once if it may. */
	@Redirect(method = "updateEquippedItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemStack;getIsItemStackEqual(Lnet/minecraft/item/ItemStack;)Z"))
	private boolean version$keepsHandUp(final ItemStack shown, final ItemStack held) {
		if (shown.getIsItemStackEqual(held)) {
			return true;
		}
		if (version$hasOnlyNewCount(shown, held) || version$hasOnlyNewWear(shown, held)) {
			this.itemToRender = held;
			this.equippedItemSlot = this.mc.thePlayer.inventory.currentItem;
			return true;
		}
		return false;
	}

	/** 1.7.10 looked at the kind of item and its damage only. */
	@Unique
	private static boolean version$hasOnlyNewCount(final ItemStack shown, final ItemStack held) {
		return VersionRules.client(Features.HELD_COUNT) == GameVersion.V1_7_10 && shown.isItemEqual(held);
	}

	@Unique
	private static boolean version$hasOnlyNewWear(final ItemStack shown, final ItemStack held) {
		return VersionRules.client(Features.HELD_WEAR) == GameVersion.V26_4_1 && shown.getItem() == held.getItem()
				&& shown.getItem().isDamageable() && shown.stackSize == held.stackSize
				&& ItemStack.areItemStackTagsEqual(shown, held);
	}
}
