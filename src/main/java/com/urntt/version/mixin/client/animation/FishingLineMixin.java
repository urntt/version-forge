package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.FishingLine;
import net.minecraft.client.renderer.entity.RenderFish;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where a fishing line starts, see {@link FishingLine}. */
@Mixin(RenderFish.class)
public abstract class FishingLineMixin {
	@Unique
	private static final String DO_RENDER = "doRender(Lnet/minecraft/entity/projectile/EntityFishHook;DDDFF)V";

	/** The first turn of the point in first person. */
	@Redirect(method = DO_RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Vec3;rotatePitch(F)Lnet/minecraft/util/Vec3;",
			ordinal = 0))
	private Vec3 version$turnStart(final Vec3 vanilla, final float pitch) {
		return FishingLine.start(vanilla).rotatePitch(pitch);
	}

	@ModifyConstant(method = DO_RENDER, constant = @Constant(doubleValue = 0.8))
	private double version$ahead(final double vanilla) {
		return FishingLine.ahead(vanilla);
	}

	@ModifyConstant(method = DO_RENDER, constant = @Constant(doubleValue = -0.1875))
	private double version$sneakingDrop(final double vanilla) {
		return FishingLine.sneakingDrop(vanilla);
	}
}
