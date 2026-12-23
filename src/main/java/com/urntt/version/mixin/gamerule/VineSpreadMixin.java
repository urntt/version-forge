package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link NewerGameRule#DO_VINES_SPREAD}: while it is off, vines do not grow. */
@Mixin(BlockVine.class)
public abstract class VineSpreadMixin {
	@Inject(method = "updateTick", at = @At("HEAD"), cancellable = true)
	private void version$keepVines(final World world, final BlockPos pos, final IBlockState state, final Random random, final CallbackInfo ci) {
		if (!NewerGameRule.DO_VINES_SPREAD.isOn(world)) {
			ci.cancel();
		}
	}
}
