package com.urntt.version.mixin.block;

import com.urntt.version.block.Aim;
import net.minecraft.item.Item;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Buckets, bottles, spawn eggs, and lily pads look for their block again on both sides, see {@link Aim}. */
@Mixin(Item.class)
public abstract class ItemAimMixin {
	@Redirect(method = "getMovingObjectPositionFromPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;ZZZ)Lnet/minecraft/util/MovingObjectPosition;"))
	private MovingObjectPosition version$aim(final World world, final Vec3 start, final Vec3 end, final boolean hitsFluids,
			final boolean needsCollision, final boolean returnsMiss) {
		return Aim.trace(world, start, end, hitsFluids, needsCollision, returnsMiss);
	}
}
