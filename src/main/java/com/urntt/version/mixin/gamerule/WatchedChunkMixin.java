package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.chunkio.ChunkIOExecutor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * For {@link SpectatorChunks}: the game loads a chunk as soon as anyone is to see it. This puts that off until someone who is
 * not ignored does. Forge loads chunks on another thread, which its version of the class waits for. OptiFine since L5 replaces
 * that with the game's own, which loads them at once, so some of this has no place there.
 */
@Mixin(targets = "net.minecraft.server.management.PlayerManager$PlayerInstance")
public abstract class WatchedChunkMixin implements SpectatorChunks.WatchedChunk {
	@Unique
	private static final String LOAD_LATER = "Lnet/minecraft/world/gen/ChunkProviderServer;loadChunk(IILjava/lang/Runnable;)Lnet/minecraft/world/chunk/Chunk;";
	@Unique
	private static final String LOAD_NOW = "Lnet/minecraft/world/gen/ChunkProviderServer;loadChunk(II)Lnet/minecraft/world/chunk/Chunk;";
	@Unique
	private static final String DROP = "Lnet/minecraftforge/common/chunkio/ChunkIOExecutor;dropQueuedChunkLoad(Lnet/minecraft/world/World;IILjava/lang/Runnable;)V";
	@Unique
	private static final String GET = "Lnet/minecraft/world/WorldServer;getChunkFromChunkCoords(II)Lnet/minecraft/world/chunk/Chunk;";

	@Shadow
	@Final
	private List<EntityPlayerMP> playersWatchingChunk;
	@Shadow
	@Final
	private ChunkCoordIntPair chunkCoords;
	@Shadow
	private int numBlocksToUpdate;
	@Shadow
	private int flagsYAreasToUpdate;
	@Shadow
	private long previousWorldTime;
	@Unique
	private ChunkProviderServer version$chunks;
	/** What Forge does once the chunk is loaded. */
	@Unique
	private Runnable version$onLoaded;
	/** What Forge then does for each of the players. */
	@Unique
	private final Map<EntityPlayerMP, Runnable> version$onLoadedFor = new LinkedHashMap<>();
	@Unique
	private boolean version$isWaiting;
	@Unique
	private boolean version$isReleasing;

	@Shadow
	public abstract void addPlayer(EntityPlayerMP player);

	@Shadow
	public abstract void removePlayer(EntityPlayerMP player);

	@Override
	public boolean version$isWaiting() {
		return this.version$isWaiting;
	}

	/** It is not known yet who will see the chunk. */
	@Unique
	private boolean version$waits(final ChunkProviderServer chunks) {
		this.version$chunks = chunks;
		this.version$isWaiting = SpectatorChunks.isAnyoneIgnored() && !this.version$isKept();
		return this.version$isWaiting;
	}

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = LOAD_LATER, remap = false), require = 0)
	private Chunk version$wait(final ChunkProviderServer chunks, final int x, final int z, final Runnable onLoaded) {
		this.version$onLoaded = onLoaded;
		return this.version$waits(chunks) ? null : chunks.loadChunk(x, z, onLoaded);
	}

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = LOAD_NOW), require = 0)
	private Chunk version$wait(final ChunkProviderServer chunks, final int x, final int z) {
		return this.version$waits(chunks) ? null : chunks.loadChunk(x, z);
	}

	@Inject(method = "addPlayer", at = @At("HEAD"))
	private void version$loadFor(final EntityPlayerMP player, final CallbackInfo ci) {
		if (this.version$isWaiting && !SpectatorChunks.isIgnored(player)) {
			this.version$load();
		}
	}

	@Redirect(method = "addPlayer", at = @At(value = "INVOKE", target = LOAD_LATER, remap = false), require = 0)
	private Chunk version$waitFor(final ChunkProviderServer chunks, final int x, final int z, final Runnable onLoaded, final EntityPlayerMP player) {
		if (this.version$isWaiting) {
			this.version$onLoadedFor.put(player, onLoaded);
			return null;
		}
		return chunks.loadChunk(x, z, onLoaded);
	}

	/** The chunk was loaded before, so the player is to be sent it as soon as it is loaded again, even for someone else. */
	@Inject(method = "addPlayer", at = @At("RETURN"))
	private void version$sendNothing(final EntityPlayerMP player, final CallbackInfo ci) {
		if (this.version$isWaiting && !this.version$onLoadedFor.containsKey(player)) {
			player.loadedChunks.remove(this.chunkCoords);
		}
	}

	@Redirect(method = "removePlayer", at = @At(value = "INVOKE", target = DROP, remap = false), require = 0)
	private void version$dropOnlyWhatLoads(final World world, final int x, final int z, final Runnable onLoaded) {
		if (!this.version$isWaiting) {
			ChunkIOExecutor.dropQueuedChunkLoad(world, x, z, onLoaded);
		}
	}

	/** Asking for the chunk would load it. An empty one is not taken from the player's client, which does not have it. */
	@Redirect(method = "removePlayer", at = @At(value = "INVOKE", target = GET))
	private Chunk version$loadNothing(final WorldServer world, final int x, final int z) {
		return this.version$isWaiting ? new Chunk(world, x, z) : world.getChunkFromChunkCoords(x, z);
	}

	@Inject(method = "removePlayer", at = @At("RETURN"))
	private void version$releaseAfter(final EntityPlayerMP player, final CallbackInfo ci) {
		this.version$onLoadedFor.remove(player);
		if (!this.version$isReleasing) {
			this.version$update();
		}
	}

	/** Both would load the chunk. */
	@Inject(method = {"processChunk", "onUpdate"}, at = @At("HEAD"), cancellable = true)
	private void version$leaveAlone(final CallbackInfo ci) {
		if (this.version$isWaiting) {
			ci.cancel();
		}
	}

	@Inject(method = "flagChunkForUpdate", at = @At("HEAD"), cancellable = true)
	private void version$keepUnseen(final int x, final int y, final int z, final CallbackInfo ci) {
		if (this.version$isWaiting) {
			ci.cancel();
		}
	}

	@Unique
	private boolean version$isKept() {
		return SpectatorChunks.isKept(this.version$chunks.worldObj, this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos);
	}

	@Override
	public void version$update() {
		boolean isNeeded = false;
		for (EntityPlayerMP player : this.playersWatchingChunk) {
			isNeeded |= !SpectatorChunks.isIgnored(player);
		}
		if (this.version$isWaiting && isNeeded) {
			this.version$load();
		} else if (!this.version$isWaiting && !isNeeded && !this.playersWatchingChunk.isEmpty() && !this.version$isKept()) {
			this.version$release();
		}
	}

	@Unique
	private void version$load() {
		this.version$isWaiting = false;
		this.previousWorldTime = this.version$chunks.worldObj.getTotalWorldTime();
		this.version$chunks.loadChunk(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos, this.version$onLoaded);
		for (EntityPlayerMP player : this.playersWatchingChunk) {
			Runnable onLoaded = this.version$onLoadedFor.get(player);
			if (onLoaded != null) {
				this.version$chunks.loadChunk(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos, onLoaded);
			} else if (!player.loadedChunks.contains(this.chunkCoords)) {
				player.loadedChunks.add(this.chunkCoords);
			}
		}
		this.version$onLoadedFor.clear();
	}

	/** Lets everyone leave, which drops the chunk, and come back to one that waits. */
	@Unique
	private void version$release() {
		this.version$isReleasing = true;
		List<EntityPlayerMP> players = new ArrayList<>(this.playersWatchingChunk);
		players.forEach(this::removePlayer);
		this.numBlocksToUpdate = 0;
		this.flagsYAreasToUpdate = 0;
		this.version$isWaiting = true;
		((SpectatorChunks.WatchedChunks) this.version$chunks.worldObj.getPlayerManager()).version$keep(this.chunkCoords, this);
		players.forEach(this::addPlayer);
		this.version$isReleasing = false;
	}
}
