package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.EntityCramming;
import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link NewerGameRule#MAX_ENTITY_CRAMMING}: the server checks it where it lets entities push each other. */
@Mixin(EntityLivingBase.class)
public abstract class EntityCrammingMixin {
	@Inject(method = "collideWithNearbyEntities", at = @At("RETURN"))
	private void version$suffocate(final CallbackInfo ci) {
		EntityCramming.check((EntityLivingBase) (Object) this);
	}
}
