package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who asks for a chunk that is not loaded gets an empty one while {@link SpectatorChunks#isLoading} is false. */
@Mixin(ChunkProviderServer.class)
public abstract class LoadedChunksMixin {
	@Shadow
	private Chunk dummyChunk;

	@Shadow
	public abstract boolean chunkExists(int x, int z);

	@Inject(method = "provideChunk(II)Lnet/minecraft/world/chunk/Chunk;", at = @At("HEAD"), cancellable = true)
	private void version$loadNothing(final int x, final int z, final CallbackInfoReturnable<Chunk> info) {
		if (!SpectatorChunks.isLoading() && !this.chunkExists(x, z)) {
			info.setReturnValue(this.dummyChunk);
		}
	}
}
