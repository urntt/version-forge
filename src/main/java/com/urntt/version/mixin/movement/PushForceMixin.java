package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.EntityPush;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#ENTITY_PUSH}: which of two entities that push each other moves. The force is the same in both versions
 * ({@code Entity.applyEntityCollision}, {@code Entity.push}), but in 26.4.1 it does not move whoever cannot be pushed,
 * sleeps, or rides the same vehicle ({@code LivingEntity.push}).
 */
@Mixin(Entity.class)
public abstract class PushForceMixin {
	@Inject(method = "applyEntityCollision", at = @At("HEAD"), cancellable = true)
	private void version$leaveAlone(final Entity other, final CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (version$isNewer(self) && (EntityPush.shareVehicle(self, other)
				|| self instanceof EntityLivingBase && ((EntityLivingBase) self).isPlayerSleeping())) {
			ci.cancel();
		}
	}

	@Redirect(method = "applyEntityCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
	private void version$move(final Entity pushed, final double x, final double y, final double z) {
		if (!version$isNewer(pushed) || EntityPush.isPushable(pushed)) {
			pushed.addVelocity(x, y, z);
		}
	}

	@Unique
	private static boolean version$isNewer(final Entity entity) {
		return VersionRules.version(Features.ENTITY_PUSH, entity) == GameVersion.V26_4_1;
	}
}
