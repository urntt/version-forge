package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: what is poured into a cauldron and out of it. Only the server knows. */
@Mixin(BlockCauldron.class)
public abstract class CauldronSoundMixin {
	@Inject(method = "onBlockActivated", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/block/BlockCauldron;setWaterLevel(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)V"))
	private void version$soundBucket(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play(world, pos, MoreSounds.BUCKET_EMPTY);
	}

	@Inject(method = "onBlockActivated", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/block/BlockCauldron;setWaterLevel(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)V"))
	private void version$soundBottle(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play(world, pos, MoreSounds.BOTTLE_FILL);
	}
}
