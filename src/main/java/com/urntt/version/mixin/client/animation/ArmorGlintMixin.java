package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.Glint;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The shimmer of enchanted armor, see {@link Glint}. */
@Mixin(LayerArmorBase.class)
public abstract class ArmorGlintMixin {
	@Inject(method = "renderGlint", at = @At("HEAD"), cancellable = true)
	private void version$drawGlint(final EntityLivingBase wearer, final ModelBase model, final float limbSwing,
			final float limbSwingAmount, final float partialTicks, final float age, final float headYaw, final float headPitch,
			final float scale, final CallbackInfo ci) {
		if (Glint.drawOnArmor(() -> model.render(wearer, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale))) {
			ci.cancel();
		}
	}
}
