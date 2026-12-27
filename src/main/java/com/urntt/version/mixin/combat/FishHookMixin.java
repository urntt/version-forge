package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ROD_HIT}: the bobber hooks whom it hits if this answers that they were hurt. And {@link Features#HOOK_ITEMS}. */
@Mixin(EntityFishHook.class)
public abstract class FishHookMixin {
	@Shadow
	public Entity caughtEntity;

	@Redirect(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
	private boolean version$hook(final Entity target, final DamageSource source, final float damage) {
		return !target.worldObj.isRemote && (target instanceof EntityItem || VersionRules.server(Features.ROD_HIT) == GameVersion.V26_4_1)
				|| target.attackEntityFrom(source, damage);
	}

	/** Whether the bobber hits something ({@code FishingHook.canHitEntity}). Only the server knows what it has hooked. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;canBeCollidedWith()Z"))
	private boolean version$hitItems(final Entity target) {
		return target.canBeCollidedWith() || target instanceof EntityItem && target.isEntityAlive() && !target.worldObj.isRemote
				&& VersionRules.server(Features.HOOK_ITEMS) == GameVersion.V26_4_1;
	}

	/** How much higher than towards the player something hooked flies, which items do not ({@code FishingHook.pullEntity}). */
	@Redirect(method = "handleHookRetraction",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MathHelper;sqrt_double(D)F", ordinal = 1))
	private float version$lift(final double distance) {
		return this.caughtEntity instanceof EntityItem ? 0.0F : MathHelper.sqrt_double(distance);
	}
}
