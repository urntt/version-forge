package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.sound.AddedSounds;
import com.urntt.version.feature.Features;
import java.util.Random;
import net.minecraft.block.BlockFurnace;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: the fire in a furnace ({@code FurnaceBlock.animateTick}). */
@Mixin(BlockFurnace.class)
public abstract class FurnaceSoundMixin {
	@Unique
	private static final double version$CRACKLE_CHANCE = 0.1;

	@Shadow
	@Final
	private boolean isBurning;

	@Inject(method = "randomDisplayTick", at = @At("HEAD"))
	private void version$crackle(final World world, final BlockPos pos, final IBlockState state, final Random random, final CallbackInfo ci) {
		if (this.isBurning && random.nextDouble() < version$CRACKLE_CHANCE) {
			AddedSounds.play("block.furnace.fire_crackle", pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0F, 1.0F);
		}
	}
}
