package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ROD_HIT}: the bobber hooks whom it hits if this answers that they were hurt. */
@Mixin(EntityFishHook.class)
public abstract class FishHookMixin {
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
	private boolean version$hook(final Entity target, final DamageSource source, final float damage) {
		return !target.worldObj.isRemote && VersionRules.server(Features.ROD_HIT) == GameVersion.V26_4_1
				|| target.attackEntityFrom(source, damage);
	}
}
