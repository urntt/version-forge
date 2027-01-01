package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ChunkFade;
import com.urntt.version.client.option.FadingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides entities between blocks that the {@link ChunkFade} hides. */
@Mixin(RenderManager.class)
public abstract class FadingEntitiesMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void version$hide(final Entity entity, final ICamera camera, final double x, final double y, final double z,
			final CallbackInfoReturnable<Boolean> info) {
		if (ChunkFade.isOn() && !((FadingWorld) Minecraft.getMinecraft().renderGlobal).version$showsEntitiesAt(new BlockPos(entity))) {
			info.setReturnValue(false);
		}
	}
}
