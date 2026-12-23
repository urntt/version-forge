package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.DrawnMob;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells {@link DrawnMob} where an entity is drawn. */
@Mixin(RenderManager.class)
public abstract class RenderManagerMixin {
	@Inject(method = "renderEntityWithPosYaw", at = @At("HEAD"))
	private void version$record(final Entity entity, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfoReturnable<Boolean> info) {
		DrawnMob.record(entity, x, y, z);
	}
}
