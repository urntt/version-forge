package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import java.util.Collection;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The entities of a chunk leave the world with it. Those whom {@link SpectatorChunks} ignores stay, unlike any other player in a chunk that goes. */
@Mixin(Chunk.class)
public abstract class UnloadedChunkMixin {
	@Redirect(method = "onChunkUnload", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;unloadEntities(Ljava/util/Collection;)V"))
	private void version$keepSpectators(final World world, final Collection<Entity> entities) {
		world.unloadEntities(world.isRemote ? entities : SpectatorChunks.leave(entities));
	}
}
