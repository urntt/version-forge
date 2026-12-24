package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who fills a bucket with a fluid. */
@Mixin(ItemBucket.class)
public abstract class FilledBucketMixin {
	@Inject(method = "fillBucket", at = @At("HEAD"))
	private void version$noticeBucket(final ItemStack empty, final EntityPlayer player, final Item full,
			final CallbackInfoReturnable<ItemStack> info) {
		Trigger.FILLED_BUCKET.fire(player, new ItemStack(full));
	}
}
