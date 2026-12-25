package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterTicks;
import com.urntt.version.water.Waterlogging;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: water in blocks flows when other water does. */
@Mixin(WorldServer.class)
public abstract class WaterTicksMixin {
	@Inject(method = "tickUpdates", at = @At("HEAD"))
	private void version$flow(final boolean runsAll, final CallbackInfoReturnable<Boolean> cir) {
		WaterTicks.run((World) (Object) this);
	}
}
