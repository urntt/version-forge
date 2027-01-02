package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemLilyPad;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MORE_SOUNDS}: lily pads that players place. */
@Mixin(ItemLilyPad.class)
public abstract class PlacedLilyPadSoundMixin {
	@Redirect(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Z"))
	private boolean version$soundPlacing(final World world, final BlockPos pos, final IBlockState pad, final ItemStack stack, final World sameWorld,
			final EntityPlayer player) {
		boolean isPlaced = world.setBlockState(pos, pad);
		MoreSounds.playPlacing(player, pos, "block.lily_pad.place");
		return isPlaced;
	}
}
