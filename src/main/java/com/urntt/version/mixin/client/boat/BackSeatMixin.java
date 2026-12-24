package com.urntt.version.mixin.client.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla draws whoever rides on a mob or player facing the same way. The second passenger of {@link Boats} faces the boat's. */
@Mixin(RendererLivingEntity.class)
public abstract class BackSeatMixin {
	@Unique
	private Entity version$carrier;

	@Inject(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At("HEAD"))
	private void version$start(final EntityLivingBase entity, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		this.version$carrier = entity.ridingEntity;
		entity.ridingEntity = Boats.vehicle(entity);
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At("RETURN"))
	private void version$end(final EntityLivingBase entity, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		entity.ridingEntity = this.version$carrier;
	}
}
