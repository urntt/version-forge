package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.movement.MovedPlayer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the local player, whose class does not declare the method, about each of its movements. */
@Mixin(Entity.class)
public abstract class LocalPlayerMoveMixin {
	/** Vanilla shortens its own parameters by the collisions, so at the end they are how far the player got. */
	@Inject(method = "moveEntity", at = @At("RETURN"))
	private void version$moved(final double x, final double y, final double z, final CallbackInfo ci) {
		if (this instanceof MovedPlayer) {
			((MovedPlayer) this).version$moved(x, z);
		}
	}
}
