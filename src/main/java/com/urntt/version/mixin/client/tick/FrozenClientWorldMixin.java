package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.multiplayer.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The time of a frozen world stands still. */
@Mixin(WorldClient.class)
public abstract class FrozenClientWorldMixin {
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;setTotalWorldTime(J)V"))
	private void version$countTicks(final WorldClient world, final long time) {
		if (!Ticks.isFrozen(world)) {
			world.setTotalWorldTime(time);
		}
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;setWorldTime(J)V"))
	private void version$moveSun(final WorldClient world, final long time) {
		if (!Ticks.isFrozen(world)) {
			world.setWorldTime(time);
		}
	}
}
