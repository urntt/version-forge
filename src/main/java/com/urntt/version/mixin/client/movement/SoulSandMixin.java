package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.MovedPlayer;
import com.urntt.version.client.movement.SoulSand;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockSoulSand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SOUL_SAND}: vanilla slows an entity once for each block of it that they touch, {@link SoulSand} only once. */
@Mixin(BlockSoulSand.class)
public abstract class SoulSandMixin {
	@Inject(method = "onEntityCollidedWithBlock", at = @At("HEAD"), cancellable = true)
	private void version$slowOnce(final World world, final BlockPos pos, final IBlockState state, final Entity entity,
			final CallbackInfo ci) {
		if (entity instanceof MovedPlayer && VersionRules.client(Features.SOUL_SAND) == GameVersion.V26_4_1) {
			ci.cancel();
		}
	}
}
