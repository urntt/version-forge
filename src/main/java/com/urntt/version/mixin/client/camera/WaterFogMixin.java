package com.urntt.version.mixin.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.camera.WaterFog;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.opengl.NVFogDistance;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#WATER_FOG}, see {@link WaterFog}. Vanilla colors the fog of water, darkens it with the light around the
 * player, near the bottom of the world, by blindness, and by a boss, brightens it by night vision, and thickens it with the
 * distance without an end. 26.4.1 leaves out the light and night vision. Blindness and other mods' fog go first, as in vanilla.
 */
@Mixin(EntityRenderer.class)
public abstract class WaterFogMixin {
	private static final String FOG_LIGHT = "Lnet/minecraft/client/renderer/EntityRenderer;fogColor1:F";
	private static final String FOG_LIGHT_BEFORE = "Lnet/minecraft/client/renderer/EntityRenderer;fogColor2:F";
	/** Only the first of vanilla's two passes, the one for the sky, asks for this. */
	private static final int SKY = -1;
	private static final float RESPIRATION_COLOR = 0.2F;
	private static final float RED_AND_GREEN = 0.02F;
	private static final float BLUE = 0.2F;
	/** How thick the fog is with Water Breathing in 1.7.10; 1.8.9 has a fifth of it. */
	private static final float WATER_BREATHING_1_7_10 = 0.05F;

	@Shadow
	private Minecraft mc;
	@Shadow
	private float farPlaneDistance;
	@Shadow
	private float fogColorRed;
	@Shadow
	private float fogColorGreen;
	@Shadow
	private float fogColorBlue;
	@Shadow
	private float fogColor1;
	@Shadow
	private float fogColor2;

	/** The version that the color being made follows. */
	@Unique
	private GameVersion version$colored = GameVersion.VANILLA;
	/** Whether vanilla has just set up the fog of water. */
	@Unique
	private boolean version$isWaterFog;

	@Shadow
	private float getNightVisionBrightness(final EntityLivingBase entity, final float partialTicks) {
		throw new AssertionError();
	}

	/** Once vanilla has chosen the color, before the light around the player darkens it. */
	@Inject(method = "updateFogColor", at = @At(value = "FIELD", target = FOG_LIGHT_BEFORE, opcode = Opcodes.GETFIELD, ordinal = 0))
	private void version$colorWaterFog(final float partialTicks, final CallbackInfo info) {
		Entity viewer = this.mc.getRenderViewEntity();
		this.version$colored = WaterFog.around(viewer, partialTicks);
		if (this.version$colored == GameVersion.V26_4_1) {
			float[] color = ClientProxy.waterFog().color(partialTicks);
			this.fogColorRed = color[0];
			this.fogColorGreen = color[1];
			this.fogColorBlue = color[2];
		} else if (this.version$colored == GameVersion.V1_7_10 && version$breathesWater(viewer)) {
			float added = EnchantmentHelper.getRespiration(viewer) * RESPIRATION_COLOR;
			this.fogColorRed = RED_AND_GREEN + added;
			this.fogColorGreen = RED_AND_GREEN + added;
			this.fogColorBlue = BLUE + added;
		}
	}

	@Redirect(method = "updateFogColor", at = @At(value = "FIELD", target = FOG_LIGHT, opcode = Opcodes.GETFIELD))
	private float version$light(final EntityRenderer self) {
		return this.version$isAsBrightInTheDark() ? 1.0F : this.fogColor1;
	}

	@Redirect(method = "updateFogColor", at = @At(value = "FIELD", target = FOG_LIGHT_BEFORE, opcode = Opcodes.GETFIELD))
	private float version$lightBefore(final EntityRenderer self) {
		return this.version$isAsBrightInTheDark() ? 1.0F : this.fogColor2;
	}

	@Redirect(method = "updateFogColor", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/EntityRenderer;getNightVisionBrightness(Lnet/minecraft/entity/EntityLivingBase;F)F"))
	private float version$nightVision(final EntityRenderer self, final EntityLivingBase viewer, final float partialTicks) {
		return this.version$colored == GameVersion.V26_4_1 ? 0.0F : this.getNightVisionBrightness(viewer, partialTicks);
	}

	/** Where vanilla is done with the color but for its glasses with two colors. */
	@Inject(method = "updateFogColor",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;anaglyph:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private void version$brightenWaterFog(final float partialTicks, final CallbackInfo info) {
		if (this.version$colored == GameVersion.V26_4_1) {
			float brightness = ClientProxy.waterFog().brightness(this.mc.getRenderViewEntity(), this.fogColorRed, this.fogColorGreen, this.fogColorBlue);
			this.fogColorRed *= brightness;
			this.fogColorGreen *= brightness;
			this.fogColorBlue *= brightness;
		}
	}

	/** The third of the five kinds of fog is that of water. */
	@Inject(method = "setupFog",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFog(I)V", ordinal = 2))
	private void version$noteWaterFog(final int pass, final float partialTicks, final CallbackInfo info) {
		this.version$isWaterFog = true;
	}

	/** Once the fog is set up. */
	@Inject(method = "setupFog",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;enableColorMaterial()V"))
	private void version$setUpWaterFog(final int pass, final float partialTicks, final CallbackInfo info) {
		if (!this.version$isWaterFog) {
			return;
		}
		this.version$isWaterFog = false;
		Entity viewer = this.mc.getRenderViewEntity();
		GameVersion version = WaterFog.around(viewer, partialTicks);
		if (version == GameVersion.V26_4_1) {
			WaterFog fog = ClientProxy.waterFog();
			GlStateManager.setFog(GL11.GL_LINEAR);
			GlStateManager.setFogStart(pass == SKY ? 0.0F : fog.start());
			// 26.4.1 has a second fog that hides where the world ends.
			GlStateManager.setFogEnd(Math.min(fog.end(viewer, partialTicks), this.farPlaneDistance));
			if (GLContext.getCapabilities().GL_NV_fog_distance) {
				GL11.glFogi(NVFogDistance.GL_FOG_DISTANCE_MODE_NV, NVFogDistance.GL_EYE_RADIAL_NV);
			}
		} else if (version == GameVersion.V1_7_10 && version$breathesWater(viewer)) {
			GlStateManager.setFogDensity(WATER_BREATHING_1_7_10);
		}
	}

	/** The clouds of 26.4.1 fade out where the fog ends, long before the sky. */
	@Inject(method = "renderCloudsCheck", at = @At("HEAD"), cancellable = true)
	private void version$hideClouds(final RenderGlobal renderer, final float partialTicks, final int pass, final CallbackInfo info) {
		if (WaterFog.around(this.mc.getRenderViewEntity(), partialTicks) == GameVersion.V26_4_1) {
			info.cancel();
		}
	}

	/** The light around the player darkens none of 26.4.1's fog, neither that of water nor, with {@link Features#DARK_FOG}, any other. */
	@Unique
	private boolean version$isAsBrightInTheDark() {
		return this.version$colored == GameVersion.V26_4_1 || VersionRules.client(Features.DARK_FOG) == GameVersion.V26_4_1;
	}

	@Unique
	private static boolean version$breathesWater(final Entity viewer) {
		return viewer instanceof EntityLivingBase && ((EntityLivingBase) viewer).isPotionActive(Potion.waterBreathing);
	}
}
