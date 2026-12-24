package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import net.minecraft.block.BlockSoulSand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla slows a boat once for each block of soul sand that it touches, {@link RowedBoat} only once. */
@Mixin(BlockSoulSand.class)
public abstract class SoulSandBoatMixin {
	@Inject(method = "onEntityCollidedWithBlock", at = @At("HEAD"), cancellable = true)
	private void version$slowOnce(final World world, final BlockPos pos, final IBlockState state, final Entity entity,
			final CallbackInfo ci) {
		if (entity instanceof EntityBoat && Boats.isNewer(world)) {
			ci.cancel();
		}
	}
}
