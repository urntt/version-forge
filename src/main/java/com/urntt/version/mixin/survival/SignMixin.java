package com.urntt.version.mixin.survival;

import com.urntt.version.survival.SignEditing;
import net.minecraft.block.BlockSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Where a click on a sign starts {@link SignEditing}. Vanilla does nothing else with a sign that has no commands. */
@Mixin(BlockSign.class)
public abstract class SignMixin {
	@Inject(method = "onBlockActivated", at = @At("HEAD"))
	private void version$edit(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> info) {
		TileEntity sign = world.isRemote ? null : world.getTileEntity(pos);
		if (sign instanceof TileEntitySign) {
			SignEditing.onClick((TileEntitySign) sign, player);
		}
	}
}
