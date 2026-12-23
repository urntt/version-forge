package com.urntt.version.mixin.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.profiler.Profiler;
import net.minecraft.server.management.PlayerManager;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A frozen world of the server only loads and unloads chunks and tells players about changed blocks. */
@Mixin(WorldServer.class)
public abstract class FrozenServerWorldMixin extends World {
	@Shadow
	@Final
	private PlayerManager thePlayerManager;

	private FrozenServerWorldMixin(final ISaveHandler saveHandler, final WorldInfo info, final WorldProvider provider, final Profiler profiler,
			final boolean isRemote) {
		super(saveHandler, info, provider, profiler, isRemote);
	}

	@Inject(method = "tick", cancellable = true, at = @At("HEAD"))
	private void version$freeze(final CallbackInfo info) {
		if (Ticks.isFrozen(this)) {
			this.chunkProvider.unloadQueuedChunks();
			this.thePlayerManager.updatePlayerInstances();
			info.cancel();
		}
	}
}
