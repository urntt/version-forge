package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: buckets that players fill and empty ({@code BucketItem}). */
@Mixin(ItemBucket.class)
public abstract class BucketSoundMixin {
	@Inject(method = "fillBucket", at = @At("HEAD"))
	private void version$soundFilling(final ItemStack empty, final EntityPlayer player, final Item full, final CallbackInfoReturnable<ItemStack> cir) {
		MoreSounds.playBy(player, MoreSounds.BUCKET_FILL + (full == Items.lava_bucket ? MoreSounds.LAVA : ""));
	}

	@Redirect(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemBucket;tryPlaceContainedLiquid(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$soundEmptying(final ItemBucket bucket, final World world, final BlockPos pos, final ItemStack stack, final World sameWorld,
			final EntityPlayer player) {
		boolean isEmptied = bucket.tryPlaceContainedLiquid(world, pos);
		String sound = isEmptied ? MoreSounds.emptying(bucket, world) : null;
		if (sound != null) {
			MoreSounds.playBy(player, pos, sound);
		}
		return isEmptied;
	}
}
