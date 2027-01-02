package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: the items that place a block without a sound in 1.8.9 ({@code BlockItem.place}). */
@Mixin({ItemDoor.class, ItemSign.class, ItemBanner.class, ItemSkull.class, ItemBed.class})
public abstract class PlacedBlockSoundMixin {
	@Inject(method = "onItemUse", at = @At("RETURN"))
	private void version$soundPlacing(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ()) {
			return;
		}
		Item item = (Item) (Object) this;
		// By now, this is where the block is; the client does not place all of them by itself.
		if (item instanceof ItemDoor) {
			MoreSounds.playPlacing(player, pos, world.getBlockState(pos).getBlock());
		} else if (item instanceof ItemSign) {
			MoreSounds.playPlacing(player, pos, Blocks.standing_sign);
		} else if (item instanceof ItemBanner) {
			MoreSounds.playPlacing(player, pos, Blocks.standing_banner);
		} else if (item instanceof ItemSkull) {
			MoreSounds.playPlacing(player, pos, Blocks.skull);
		} else if (!world.isRemote) {
			MoreSounds.playPlacingToAll(world, pos, Blocks.bed);
		}
	}
}
