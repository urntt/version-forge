package com.urntt.version.mixin.world;

import java.util.List;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What a generator of structures knows about chunks. */
@Mixin(MapGenStructure.class)
public interface StructureAccessor {
	/** Whether one starts in a chunk. */
	@Invoker("canSpawnStructureAtCoords")
	boolean version$isPlace(int chunkX, int chunkZ);

	@Invoker("getStructureStart")
	StructureStart version$start(int chunkX, int chunkZ);

	/** Reads those that are saved, once. */
	@Invoker("initializeStructureData")
	void version$load(World world);

	/** The structure that has a part at the place, or null. */
	@Invoker("func_175797_c")
	StructureStart version$startWithPartAt(BlockPos pos);

	/** Those of strongholds. */
	@Invoker("getCoordList")
	List<BlockPos> version$places();
}
