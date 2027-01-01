package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BLOCK_SOUNDS}: the block that breaks is not always gone or there when its sound plays. */
@Mixin(RenderGlobal.class)
public abstract class BrokenBlockSoundMixin {
	@Inject(method = "playAuxSFX", at = @At("HEAD"))
	private void version$noteBlock(final EntityPlayer player, final int type, final BlockPos pos, final int data, final CallbackInfo ci) {
		ClientProxy.soundReplacements().onEffect(type, data);
	}

	@Inject(method = "playAuxSFX", at = @At("RETURN"))
	private void version$forgetBlock(final EntityPlayer player, final int type, final BlockPos pos, final int data, final CallbackInfo ci) {
		ClientProxy.soundReplacements().onEffectEnd();
	}
}
