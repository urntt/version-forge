package com.urntt.version.mixin.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.client.particle.BlockBits;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BREAK_PARTICLES}, see {@link BlockBits}. Blocks of other mods with effects of their own keep them. */
@Mixin(EffectRenderer.class)
public abstract class BlockBitsMixin {
	@Shadow
	protected World worldObj;

	/** Vanilla asks this once it knows that it makes the bits itself. */
	@Inject(method = "addBlockDestroyEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getActualState(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"),
			cancellable = true)
	private void version$burst(final BlockPos pos, final IBlockState state, final CallbackInfo info) {
		if (VersionRules.client(Features.BREAK_PARTICLES) == GameVersion.V26_4_1) {
			BlockBits.burst((EffectRenderer) (Object) this, this.worldObj, pos, state);
			info.cancel();
		}
	}
}
