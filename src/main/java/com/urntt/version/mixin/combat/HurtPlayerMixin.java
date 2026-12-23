package com.urntt.version.mixin.combat;

import com.urntt.version.combat.HurtDirection;
import com.urntt.version.feature.Features;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#HURT_TILT}: tells the client of a hurt player where the hit came from, right after vanilla has told it that
 * the player was hurt.
 */
@Mixin(EntityLivingBase.class)
public abstract class HurtPlayerMixin {
	@Inject(method = "attackEntityFrom", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/World;setEntityState(Lnet/minecraft/entity/Entity;B)V"))
	private void version$tellDirection(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> info) {
		if ((Object) this instanceof EntityPlayerMP) {
			EntityPlayerMP player = (EntityPlayerMP) (Object) this;
			HurtDirection.of(source, player).ifPresent(direction -> VersionNetworking.sendHurt(player, (float) direction));
		}
	}
}
