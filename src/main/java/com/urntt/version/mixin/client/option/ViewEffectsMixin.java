package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.EntityRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerOption#FOV_EFFECTS}: how much dying and water narrow the field of view. {@link NewerOption#DISTORTION}: how
 * much nausea and portals distort the view.
 */
@Mixin(EntityRenderer.class)
public abstract class ViewEffectsMixin {
	/** Dying divides the field of view by 1 more than a number that grows up to this one. */
	@ModifyConstant(method = "getFOVModifier", constant = @Constant(floatValue = 2.0F))
	private float version$weakenDeath(final float zoom) {
		return zoom * NewerOption.FOV_EFFECTS.share();
	}

	/** Water leaves 60 of 70 parts. */
	@ModifyConstant(method = "getFOVModifier", constant = @Constant(floatValue = 60.0F))
	private float version$weakenWater(final float parts) {
		return parts + (1.0F - NewerOption.FOV_EFFECTS.share()) * 10.0F;
	}

	@Redirect(method = "setupCameraTransform", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;timeInPortal:F"))
	private float version$weakenDistortion(final EntityPlayerSP player) {
		return version$weaken(player.timeInPortal);
	}

	@Redirect(method = "setupCameraTransform", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;prevTimeInPortal:F"))
	private float version$weakenLastDistortion(final EntityPlayerSP player) {
		return version$weaken(player.prevTimeInPortal);
	}

	@Unique
	private static float version$weaken(final float strength) {
		float share = NewerOption.DISTORTION.share();
		return strength * (share * share);
	}
}
