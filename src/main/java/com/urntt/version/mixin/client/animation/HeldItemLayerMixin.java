package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.HeldItems;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Items in the hand seen from outside: {@link Features#SNEAK_HELD_ITEM}, and 1.7.10's fishing rods and blocking swords. */
@Mixin(LayerHeldItem.class)
public abstract class HeldItemLayerMixin {
	/** How far the model of a sneaking player is drawn lower, of which the layers know nothing. */
	@Unique
	private static final float SNEAKING_DROP = 0.2F;

	@Inject(method = "doRenderLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;postRenderArm(F)V"))
	private void version$followHand(final EntityLivingBase holder, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float age, final float headYaw, final float headPitch, final float scale,
			final CallbackInfo ci) {
		if (holder.isSneaking() && version$staysInHand()) {
			GlStateManager.translate(0.0F, SNEAKING_DROP, 0.0F);
		}
	}

	/** How far the item of a sneaking player slides along the arm. */
	@ModifyConstant(method = "doRenderLayer", constant = @Constant(floatValue = 0.203125F))
	private float version$slide(final float vanilla) {
		return version$staysInHand() ? 0.0F : vanilla;
	}

	@Redirect(method = "doRenderLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem("
			+ "Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
			+ "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"))
	private void version$drawOlderItem(final ItemRenderer renderer, final EntityLivingBase holder, final ItemStack stack,
			final ItemCameraTransforms.TransformType view) {
		HeldItems.turnBlockingSword(holder, stack);
		renderer.renderItem(holder, HeldItems.shownInThirdPerson(stack, holder), view);
	}

	@Unique
	private static boolean version$staysInHand() {
		return VersionRules.client(Features.SNEAK_HELD_ITEM) == GameVersion.V26_4_1;
	}
}
