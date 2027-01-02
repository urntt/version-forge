package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemRedstone;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MORE_SOUNDS}: redstone that players place. */
@Mixin(ItemRedstone.class)
public abstract class PlacedRedstoneSoundMixin {
	@Redirect(method = "onItemUse", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Z"))
	private boolean version$soundPlacing(final World world, final BlockPos pos, final IBlockState wire, final ItemStack stack, final EntityPlayer player,
			final World sameWorld, final BlockPos clicked, final EnumFacing side, final float hitX, final float hitY, final float hitZ) {
		boolean isPlaced = world.setBlockState(pos, wire);
		MoreSounds.playPlacing(player, pos, wire.getBlock());
		return isPlaced;
	}
}
