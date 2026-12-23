package com.urntt.version.mixin.world;

import java.util.List;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.gen.structure.MapGenStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The structures of a superflat world. */
@Mixin(ChunkProviderFlat.class)
public interface FlatStructuresAccessor {
	@Accessor("structureGenerators")
	List<MapGenStructure> version$structures();
}
