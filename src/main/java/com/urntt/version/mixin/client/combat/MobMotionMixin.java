package com.urntt.version.mixin.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link Features#MOB_MOTION}: in 1.7.10 the client moved mobs by their speed too, with gravity, friction, and collisions,
 * after following the server's position. The server sends the speed when it changes, for example after a hit.
 */
@Mixin(EntityLivingBase.class)
public abstract class MobMotionMixin {
	@Redirect(method = "moveEntityWithHeading", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isServerWorld()Z"))
	private boolean version$movesItself(final EntityLivingBase entity) {
		return entity.isServerWorld() || entity.worldObj.isRemote && entity instanceof EntityLiving && !((EntityLiving) entity).isAIDisabled()
				&& VersionRules.client(Features.MOB_MOTION) == GameVersion.V1_7_10;
	}
}
