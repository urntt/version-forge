package com.urntt.version.mixin.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.7.10's version of {@link Features#DARK_FOG}, in which fog gets less dark. {@code WaterFogMixin} has 26.4.1's. */
@Mixin(EntityRenderer.class)
public abstract class FogLightMixin {
	/** The view distance, in chunks, from which on light does not change the fog. */
	@Unique
	private static final float version$LONGEST_VIEW = 16.0F;
	/** How much of the way the fog gets brighter or darker in a tick. */
	@Unique
	private static final float version$CHANGE = 0.1F;

	@Shadow
	private Minecraft mc;
	/** How bright the fog is after this tick, and after the last one. */
	@Shadow
	private float fogColor1;
	@Shadow
	private float fogColor2;

	@Inject(method = "updateRenderer", at = @At("RETURN"))
	private void version$brightenFog(final CallbackInfo info) {
		if (VersionRules.client(Features.DARK_FOG) == GameVersion.V1_7_10) {
			float light = this.mc.theWorld.getLightBrightness(new BlockPos(this.mc.getRenderViewEntity()));
			float least = Math.min(this.mc.gameSettings.renderDistanceChunks / version$LONGEST_VIEW, 1.0F);
			this.fogColor1 = this.fogColor2 + (light * (1.0F - least) + least - this.fogColor2) * version$CHANGE;
		}
	}
}
