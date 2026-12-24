package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockButton;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: buttons, and levers, which ask them ({@code FaceAttachedHorizontalDirectionalBlock.canAttach}). */
@Mixin(BlockButton.class)
public abstract class AttachedButtonMixin {
	@Inject(method = "func_181088_a", at = @At("HEAD"), cancellable = true)
	private static void version$hold(final World world, final BlockPos pos, final EnumFacing direction, final CallbackInfoReturnable<Boolean> cir) {
		if (Supports.isNewer(world)) {
			cir.setReturnValue(Supports.FULL.isGivenBy(world, pos.offset(direction), direction.getOpposite()));
		}
	}
}
