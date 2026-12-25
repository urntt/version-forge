package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: blocks with water in them do not burn, and explosions do not break them, as water itself. */
@Mixin(Block.class)
public abstract class WetBlockMixin {
	@Inject(method = {"getFlammability", "getFireSpreadSpeed"}, at = @At("HEAD"), cancellable = true, remap = false)
	private void version$keepFromBurning(final IBlockAccess world, final BlockPos pos, final EnumFacing side, final CallbackInfoReturnable<Integer> cir) {
		if (Waterlogging.isIn(world, pos)) {
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "getExplosionResistance(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/entity/Entity;Lnet/minecraft/world/Explosion;)F",
			at = @At("RETURN"), cancellable = true, remap = false)
	private void version$resist(final World world, final BlockPos pos, final Entity source, final Explosion explosion,
			final CallbackInfoReturnable<Float> cir) {
		if (Waterlogging.isIn(world, pos)) {
			cir.setReturnValue(Math.max(cir.getReturnValue(), Blocks.water.getExplosionResistance(source)));
		}
	}
}
