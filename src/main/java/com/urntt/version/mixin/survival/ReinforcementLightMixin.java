package com.urntt.version.mixin.survival;

import com.urntt.version.survival.MonsterLight;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link MonsterLight} for the zombies that a hurt one calls. Vanilla wants a light below 10 for them. */
@Mixin(EntityZombie.class)
public abstract class ReinforcementLightMixin {
	@Unique
	private static final int version$BRIGHTEST = 15;

	@Redirect(method = "attackEntityFrom",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getLightFromNeighbors(Lnet/minecraft/util/BlockPos;)I"))
	private int version$light(final World world, final BlockPos pos) {
		return MonsterLight.forbids(world, pos) ? version$BRIGHTEST : world.getLightFromNeighbors(pos);
	}
}
