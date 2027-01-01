package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ChunkFade;
import com.urntt.version.client.option.FadingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Does the same as {@link FadingEntitiesMixin} for chests and others, but not for beams that are seen from everywhere. */
@Mixin(TileEntityRendererDispatcher.class)
public abstract class FadingBlockEntitiesMixin {
	@Inject(method = "renderTileEntity", at = @At("HEAD"), cancellable = true)
	private void version$hide(final TileEntity blockEntity, final float partialTicks, final int damage, final CallbackInfo info) {
		if (ChunkFade.isOn() && !((FadingWorld) Minecraft.getMinecraft().renderGlobal).version$showsEntitiesAt(blockEntity.getPos())) {
			TileEntitySpecialRenderer<?> renderer = TileEntityRendererDispatcher.instance.getSpecialRenderer(blockEntity);
			if (renderer == null || !renderer.forceTileEntityRender()) {
				info.cancel();
			}
		}
	}
}
