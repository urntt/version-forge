package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.item.ItemBucket;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MORE_SOUNDS}: dispensers that empty a bucket. Filling one only sounds when players do it. */
@Mixin(targets = "net.minecraft.init.Bootstrap$10")
public abstract class DispensedFluidSoundMixin {
	@Redirect(method = "dispenseStack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemBucket;tryPlaceContainedLiquid(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$soundEmptying(final ItemBucket bucket, final World world, final BlockPos pos) {
		boolean isEmptied = bucket.tryPlaceContainedLiquid(world, pos);
		String sound = isEmptied ? MoreSounds.emptying(bucket, world) : null;
		if (sound != null) {
			MoreSounds.play(world, pos, sound);
		}
		return isEmptied;
	}
}
