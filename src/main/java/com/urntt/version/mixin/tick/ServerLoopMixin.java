package com.urntt.version.mixin.tick;

import com.urntt.version.tick.ServerTicks;
import com.urntt.version.tick.Ticks;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets {@link ServerTicks} set the pace of the server's loop, whose name {@link Runnable} gives. */
@Mixin(MinecraftServer.class)
public abstract class ServerLoopMixin {
	@ModifyConstant(method = "run", remap = false, constant = @Constant(longValue = 50L))
	private long version$changePace(final long vanilla) {
		return Ticks.server().millisPerTick();
	}

	/** How far the loop may fall behind before it leaves out ticks: a second and 20 ticks, as in 26.4.1. */
	@ModifyConstant(method = "run", remap = false, constant = @Constant(longValue = 2000L))
	private long version$limitDelay(final long vanilla) {
		return 1000L + 20L * Ticks.server().millisPerTick();
	}

	@Redirect(method = "run", remap = false, at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/server/MinecraftServer;tick()V"))
	private void version$tick(final MinecraftServer server) {
		Ticks.server().run(server);
	}

	@Redirect(method = "run", remap = false, at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
	private void version$wait(final long millis) throws InterruptedException {
		Ticks.server().idle((MinecraftServer) (Object) this, millis);
	}
}
