package com.urntt.version.mixin.block;

import com.urntt.version.block.Aim;
import net.minecraft.item.ItemBoat;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Boats look for the block they are put on themselves, see {@link Aim}. */
@Mixin(ItemBoat.class)
public abstract class BoatItemAimMixin {
	@Redirect(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;Z)Lnet/minecraft/util/MovingObjectPosition;"))
	private MovingObjectPosition version$aim(final World world, final Vec3 start, final Vec3 end, final boolean hitsFluids) {
		return Aim.trace(world, start, end, hitsFluids, false, false);
	}
}
