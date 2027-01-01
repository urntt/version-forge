package com.urntt.version.mixin.client.light;

import com.urntt.version.VersionRules;
import com.urntt.version.client.light.NewerLightmap;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#LIGHTMAP}, see {@link NewerLightmap}. A resource pack's own light with OptiFine goes first. */
@Mixin(EntityRenderer.class)
public abstract class LightmapMixin {
	/** 1.8.9 lets the light of blocks flicker by a tenth of this. */
	@Unique
	private static final float FLICKER = 0.1F;

	@Shadow
	private Minecraft mc;
	@Shadow
	private float torchFlickerX;
	@Shadow
	@Final
	private int[] lightmapColors;
	@Shadow
	@Final
	private DynamicTexture lightmapTexture;
	@Shadow
	private boolean lightmapUpdateNeeded;
	@Shadow
	private float bossColorModifier;
	@Shadow
	private float bossColorModifierPrev;

	@Shadow
	private float getNightVisionBrightness(final EntityLivingBase entity, final float partialTicks) {
		throw new AssertionError();
	}

	/** Where vanilla starts to make the colors. OptiFine before L5 asks the client's world there. */
	@Inject(method = "updateLightmap", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/world/World;getSunBrightness(F)F"),
			@At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;getSunBrightness(F)F")}, cancellable = true)
	private void version$fillLightmap(final float partialTicks, final CallbackInfo info) {
		if (VersionRules.client(Features.LIGHTMAP) != GameVersion.V26_4_1) {
			return;
		}
		EntityLivingBase player = this.mc.thePlayer;
		new NewerLightmap(this.mc.theWorld, this.torchFlickerX * FLICKER,
				player.isPotionActive(Potion.nightVision) ? this.getNightVisionBrightness(player, partialTicks) : 0.0F,
				this.bossColorModifierPrev + (this.bossColorModifier - this.bossColorModifierPrev) * partialTicks,
				this.mc.gameSettings.gammaSetting).fill(this.lightmapColors);
		this.lightmapTexture.updateDynamicTexture();
		this.lightmapUpdateNeeded = false;
		this.mc.mcProfiler.endSection();
		info.cancel();
	}
}
