package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sky.FarClouds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws {@link FarClouds} instead of vanilla's clouds while {@link NewerOption#CLOUD_DISTANCE} says how far. */
@Mixin(RenderGlobal.class)
public abstract class CloudDistanceMixin {
	/** What red and blue glasses see is drawn in two parts, which vanilla's clouds know how to do. */
	@Unique
	private static final int WHOLE_PICTURE = 2;

	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	private int cloudTickCounter;
	@Unique
	private final FarClouds version$farClouds = new FarClouds();

	@Inject(method = "renderClouds(FI)V", at = @At("HEAD"), cancellable = true)
	private void version$drawFarClouds(final float partialTicks, final int pass, final CallbackInfo info) {
		if (pass == WHOLE_PICTURE && FarClouds.areDrawn(this.mc, partialTicks)) {
			this.version$farClouds.draw(this.mc, this.cloudTickCounter, partialTicks);
			info.cancel();
		}
	}
}
