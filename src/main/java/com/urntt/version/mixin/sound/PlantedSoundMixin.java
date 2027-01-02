package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemSeedFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: seeds, carrots, potatoes, and nether wart that players plant. */
@Mixin({ItemSeeds.class, ItemSeedFood.class})
public abstract class PlantedSoundMixin {
	@Inject(method = "onItemUse", at = @At("RETURN"))
	private void version$soundPlanting(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			MoreSounds.playPlacing(player, pos.up(), world.getBlockState(pos.up()).getBlock() instanceof BlockNetherWart
					? "item.nether_wart.plant" : MoreSounds.CROP_PLANT);
		}
	}
}
