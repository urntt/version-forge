package com.urntt.version.mixin.client.option;

import com.urntt.version.client.camera.MouseTurn;
import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.MouseHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies the options for how the view turns and tilts. */
@Mixin(EntityRenderer.class)
public abstract class CameraOptionsMixin {
	@ModifyConstant(method = "hurtCameraEffect", constant = @Constant(floatValue = 14.0F))
	private float version$tilt(final float degrees) {
		return degrees * NewerOption.DAMAGE_TILT.share();
	}

	@Redirect(method = "updateCameraAndRender",
			at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/util/MouseHelper;deltaX:I"))
	private int version$turnSideways(final MouseHelper mouse) {
		return MouseTurn.sideways(mouse);
	}
}
