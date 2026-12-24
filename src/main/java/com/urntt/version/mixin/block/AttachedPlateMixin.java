package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: pressure plates. */
@Mixin(BlockBasePressurePlate.class)
public abstract class AttachedPlateMixin {
	@Inject(method = "canBePlacedOn", at = @At("HEAD"), cancellable = true)
	private void version$hold(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (Supports.isNewer(world)) {
			cir.setReturnValue(Supports.RIGID.isGivenBy(world, pos, EnumFacing.UP) || Supports.CENTER.isGivenBy(world, pos, EnumFacing.UP));
		}
	}
}
