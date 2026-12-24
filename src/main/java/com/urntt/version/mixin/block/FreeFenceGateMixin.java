package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#FREE_PLACING}: fence gates. */
@Mixin(BlockFenceGate.class)
public abstract class FreeFenceGateMixin {
	@Redirect(method = "canPlaceBlockAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/material/Material;isSolid()Z"))
	private boolean version$float(final Material below, final World world, final BlockPos pos) {
		return VersionRules.version(Features.FREE_PLACING, world) == GameVersion.V26_4_1 || below.isSolid();
	}
}
