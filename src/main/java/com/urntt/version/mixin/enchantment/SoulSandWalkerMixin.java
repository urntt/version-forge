package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.SoulSpeed;
import net.minecraft.block.BlockSoulSand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Soul sand does not slow whoever wears boots with {@link SoulSpeed}. */
@Mixin(BlockSoulSand.class)
public abstract class SoulSandWalkerMixin {
	@Inject(method = "onEntityCollidedWithBlock", at = @At("HEAD"), cancellable = true)
	private void version$keepSpeed(final World world, final BlockPos pos, final IBlockState state, final Entity entity,
			final CallbackInfo ci) {
		if (entity instanceof EntityLivingBase && SoulSpeed.level((EntityLivingBase) entity) > 0) {
			ci.cancel();
		}
	}
}
