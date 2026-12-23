package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.ItemUses;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemBucket;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A bucket that is emptied in creative mode neither changes nor counts, see {@link ItemUses}. */
@Mixin(ItemBucket.class)
public abstract class EmptiedBucketMixin {
	@Inject(method = "tryPlaceContainedLiquid", at = @At("RETURN"))
	private void version$countEmptying(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (world.isRemote && cir.getReturnValueZ()) {
			ItemUses.count(Minecraft.getMinecraft().thePlayer);
		}
	}
}
