package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#FREE_PLACING}: flower pots, which also stay when the block below them goes. */
@Mixin(BlockFlowerPot.class)
public abstract class FreeFlowerPotMixin {
	@Redirect(method = {"canPlaceBlockAt", "onNeighborBlockChange"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;doesBlockHaveSolidTopSurface(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$float(final IBlockAccess world, final BlockPos pos) {
		return VersionRules.version(Features.FREE_PLACING, (World) world) == GameVersion.V26_4_1
				|| World.doesBlockHaveSolidTopSurface(world, pos);
	}
}
