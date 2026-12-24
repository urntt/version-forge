package com.urntt.version.mixin.world;

import net.minecraft.world.gen.ChunkProviderHell;
import net.minecraft.world.gen.structure.MapGenNetherBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The structures of the Nether. */
@Mixin(ChunkProviderHell.class)
public interface NetherStructuresAccessor {
	@Accessor("genNetherBridge")
	MapGenNetherBridge version$fortresses();

	@Accessor("field_177466_i")
	boolean version$hasStructures();
}
