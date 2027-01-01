package com.urntt.version.mixin.world;

import com.urntt.version.world.SimulationDistance;
import java.util.Set;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets mobs appear only within the {@link SimulationDistance}, as they could not move elsewhere. */
@Mixin(SpawnerAnimals.class)
public abstract class SimulatedSpawnsMixin {
	@Redirect(method = "findChunksForSpawning", at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", remap = false))
	private boolean version$chooseChunk(final Set<Object> chosen, final Object chunk, final WorldServer world, final boolean hostile, final boolean peaceful,
			final boolean animals) {
		return SimulationDistance.runsEntitiesIn(world, (ChunkCoordIntPair) chunk) && chosen.add(chunk);
	}
}
