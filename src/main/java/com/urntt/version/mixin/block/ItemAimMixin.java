package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.block.Aim;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Buckets, bottles, spawn eggs, and lily pads look for their block again on both sides, see {@link Aim}. Also {@link Features#BUCKET_AIM}. */
@Mixin(Item.class)
public abstract class ItemAimMixin {
	@Redirect(method = "getMovingObjectPositionFromPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;ZZZ)Lnet/minecraft/util/MovingObjectPosition;"))
	private MovingObjectPosition version$aim(final World world, final Vec3 start, final Vec3 end, final boolean hitsFluids,
			final boolean needsCollision, final boolean returnsMiss) {
		// Of 1.8.9's items, only a full bucket needs blocks that stop a player.
		boolean isNewerBucket = needsCollision && (Object) this instanceof ItemBucket
				&& VersionRules.version(Features.BUCKET_AIM, world) == GameVersion.V26_4_1;
		return Aim.trace(world, start, end, hitsFluids, needsCollision && !isNewerBucket, returnsMiss);
	}
}
