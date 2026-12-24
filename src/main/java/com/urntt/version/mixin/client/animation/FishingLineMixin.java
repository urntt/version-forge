package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.FishingLine;
import net.minecraft.client.renderer.entity.RenderFish;
import net.minecraft.entity.projectile.EntityFishHook;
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
	private Vec3 version$turnStart(final Vec3 vanilla, final float pitch, final EntityFishHook hook, final double x, final double y,
			final double z, final float yaw, final float partialTicks) {
		return FishingLine.start(vanilla, hook.angler).rotatePitch(pitch);
	}

	/** How far to the right of the body it starts in third person, along both axes. The first such numbers are not about that. */
	@ModifyConstant(method = DO_RENDER, constant = {@Constant(doubleValue = 0.35, ordinal = 2), @Constant(doubleValue = 0.35, ordinal = 3)})
	private double version$right(final double vanilla, final EntityFishHook hook, final double x, final double y, final double z,
			final float yaw, final float partialTicks) {
		return FishingLine.isLeft(hook.angler) ? -vanilla : vanilla;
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
