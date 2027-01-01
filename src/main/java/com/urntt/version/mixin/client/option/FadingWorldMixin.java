package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.ChunkFade;
import com.urntt.version.client.option.FadingSection;
import com.urntt.version.client.option.FadingWorld;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the {@link ChunkFade} fade the sections of every layer, and tells where entities are hidden. */
@Mixin(RenderGlobal.class)
public abstract class FadingWorldMixin implements FadingWorld {
	private static final String RENDER_LAYER = "renderBlockLayer(Lnet/minecraft/util/EnumWorldBlockLayer;)V";

	@Shadow
	private ViewFrustum viewFrustum;

	@Override
	public boolean version$showsEntitiesAt(final BlockPos pos) {
		if (this.viewFrustum == null) {
			return true;
		}
		FadingSection section = (FadingSection) ((SectionFinder) this.viewFrustum).version$sectionAt(pos);
		return section == null || ChunkFade.showsEntities(section);
	}

	@Inject(method = RENDER_LAYER, at = @At("HEAD"))
	private void version$startFade(final EnumWorldBlockLayer layer, final CallbackInfo info) {
		ClientProxy.chunkFade().startLayer();
	}

	@Inject(method = RENDER_LAYER, at = @At("RETURN"))
	private void version$endFade(final EnumWorldBlockLayer layer, final CallbackInfo info) {
		ClientProxy.chunkFade().endLayer();
	}
}
