package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.block.ClimbingWire;
import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: redstone wire. */
@Mixin(BlockRedstoneWire.class)
public abstract class AttachedWireMixin {
	@Inject(method = "canPlaceBlockAt", at = @At("HEAD"), cancellable = true)
	private void version$hold(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (Supports.isNewer(world)) {
			cir.setReturnValue(Supports.holdsWire(world, pos.down()));
		}
	}

	@Inject(method = "getActualState", at = @At("RETURN"), cancellable = true)
	private void version$climb(final IBlockState state, final IBlockAccess world, final BlockPos pos, final CallbackInfoReturnable<IBlockState> cir) {
		if (VersionRules.here(Features.ATTACHING) == GameVersion.V26_4_1) {
			cir.setReturnValue(ClimbingWire.connect(cir.getReturnValue(), world, pos));
		}
	}
}
