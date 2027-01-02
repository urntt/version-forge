package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmorStand;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: armor stands that are placed ({@code ArmorStandItem}). */
@Mixin(ItemArmorStand.class)
public abstract class PlacedArmorStandSoundMixin {
	@Inject(method = "onItemUse", at = @At("RETURN"))
	private void version$soundPlacing(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			// If the clicked block made room for the stand, there is none any more.
			BlockPos place = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
			MoreSounds.play(world, place.getX() + 0.5, place.getY(), place.getZ() + 0.5, "entity.armor_stand.place", 0.75F, 0.8F);
		}
	}
}
