package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.HeldItems;
import com.urntt.version.client.hand.DrawnHand;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Items in use in first person: {@link Features#SWING_WHILE_USING}, and how 1.7.10 stretched a drawn bow. */
@Mixin(ItemRenderer.class)
public abstract class UsedItemPoseMixin {
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	private ItemStack itemToRender;

	@Shadow
	protected abstract void transformFirstPersonItem(float equipProgress, float swingProgress);

	@Redirect(method = "renderItemInFirstPerson", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemRenderer;transformFirstPersonItem(FF)V"))
	private void version$swingUsedItem(final ItemRenderer renderer, final float equipProgress, final float swingProgress,
			final float partialTicks) {
		AbstractClientPlayer player = this.mc.thePlayer;
		boolean swings = VersionRules.client(Features.SWING_WHILE_USING) == GameVersion.V1_7_10 && DrawnHand.useCount(player) > 0
				&& this.itemToRender.getItemUseAction() != EnumAction.NONE;
		this.transformFirstPersonItem(equipProgress, swings ? DrawnHand.swing(player, partialTicks) : swingProgress);
	}

	@Redirect(method = "doBowTransformations",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;scale(FFF)V"))
	private void version$stretchBow(final float x, final float y, final float z) {
		HeldItems.stretchBow(x, y, z);
	}
}
