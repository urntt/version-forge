package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerManager;
import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells the chunks who {@link SpectatorChunks} ignores. */
@Mixin(PlayerManager.class)
public abstract class WatchingPlayersMixin implements SpectatorChunks.WatchedChunks {
	@Shadow
	@Final
	private List<EntityPlayerMP> players;
	@Shadow
	@Final
	private LongHashMap<Object> playerInstances;
	@Shadow
	@Final
	private List<Object> playerInstanceList;
	@Shadow
	private int playerViewRadius;

	@Inject(method = "addPlayer", at = @At("HEAD"))
	private void version$look(final EntityPlayerMP player, final CallbackInfo ci) {
		SpectatorChunks.update(player);
	}

	@Inject(method = "removePlayer", at = @At("RETURN"))
	private void version$forget(final EntityPlayerMP player, final CallbackInfo ci) {
		SpectatorChunks.forget(player);
	}

	@Inject(method = "updatePlayerInstances", at = @At("HEAD"))
	private void version$lookAgain(final CallbackInfo ci) {
		for (EntityPlayerMP player : new ArrayList<>(this.players)) {
			if (SpectatorChunks.update(player)) {
				int x = (int) player.managedPosX >> 4;
				int z = (int) player.managedPosZ >> 4;
				for (int i = -this.playerViewRadius; i <= this.playerViewRadius; i++) {
					for (int j = -this.playerViewRadius; j <= this.playerViewRadius; j++) {
						SpectatorChunks.WatchedChunk chunk = this.version$chunk(x + i, z + j);
						if (chunk != null) {
							chunk.version$update();
						}
					}
				}
			}
		}
	}

	@Unique
	private SpectatorChunks.WatchedChunk version$chunk(final int x, final int z) {
		return (SpectatorChunks.WatchedChunk) this.playerInstances.getValueByKey(version$key(x, z));
	}

	@Unique
	private static long version$key(final int x, final int z) {
		return x + 2147483647L | z + 2147483647L << 32;
	}

	@Override
	public void version$keep(final ChunkCoordIntPair place, final SpectatorChunks.WatchedChunk chunk) {
		this.playerInstances.add(version$key(place.chunkXPos, place.chunkZPos), chunk);
		this.playerInstanceList.add(chunk);
	}

	/** The game does not keep a chunk that only waits. */
	@Inject(method = "hasPlayerInstance", at = @At("RETURN"), cancellable = true)
	private void version$keepNone(final int x, final int z, final CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValue() && this.version$chunk(x, z).version$isWaiting()) {
			info.setReturnValue(false);
		}
	}

	@Inject(method = "isPlayerWatchingChunk", at = @At("RETURN"), cancellable = true)
	private void version$showNone(final EntityPlayerMP player, final int x, final int z, final CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValue() && this.version$chunk(x, z).version$isWaiting()) {
			info.setReturnValue(false);
		}
	}
}
