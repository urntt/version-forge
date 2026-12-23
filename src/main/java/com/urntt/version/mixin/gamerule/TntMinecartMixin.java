package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link NewerGameRule#TNT_EXPLODES}: while it is off, a minecart with TNT cannot be lit, and one that was lit before
 * disappears.
 */
@Mixin(EntityMinecartTNT.class)
public abstract class TntMinecartMixin {
	@Shadow
	public abstract boolean isIgnited();

	@Inject(method = "ignite", at = @At("HEAD"), cancellable = true)
	private void version$doNotIgnite(final CallbackInfo ci) {
		if (!NewerGameRule.TNT_EXPLODES.isOn(((Entity) (Object) this).worldObj)) {
			ci.cancel();
		}
	}

	@Inject(method = "explodeCart", at = @At("HEAD"), cancellable = true)
	private void version$doNotExplode(final double speedSquared, final CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (!self.worldObj.isRemote && !NewerGameRule.TNT_EXPLODES.isOn(self.worldObj)) {
			if (this.isIgnited()) {
				self.setDead();
			}
			ci.cancel();
		}
	}
}
