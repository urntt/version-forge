package com.urntt.version.mixin.client.camera;

import com.urntt.version.client.camera.CameraLook;
import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#TARGET_LAG} for the block the player aims at; {@link EntityRendererMixin} does it for the entity. */
@Mixin(Entity.class)
public abstract class TargetedBlockMixin {
	@Redirect(method = "rayTrace", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getLook(F)Lnet/minecraft/util/Vec3;"))
	private Vec3 version$look(final Entity entity, final float partialTicks) {
		return CameraLook.of(entity, partialTicks);
	}
}
