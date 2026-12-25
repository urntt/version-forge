package com.urntt.version.mixin.water;

import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The world whose blocks a cache shows. */
@Mixin(ChunkCache.class)
public interface ChunkCacheAccessor {
	@Accessor("worldObj")
	World version$world();
}
