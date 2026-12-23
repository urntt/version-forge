package com.urntt.version.mixin.world;

import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.gen.MapGenBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What a generator works with. It only gets its world with the first chunk. */
@Mixin(MapGenBase.class)
public interface MapGenAccessor {
	@Accessor("rand")
	Random version$random();

	@Accessor("worldObj")
	void version$setWorld(World world);
}
