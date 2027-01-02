package com.urntt.version.mixin.client.fog;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.fog.WorldFog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldProvider;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The fog of the air and of lava, see {@link WorldFog}. What other mods do to them with Forge's events goes first. */
@Mixin(EntityRenderer.class)
public abstract class WorldFogMixin {
	private static final String SET_FOG = "Lnet/minecraft/client/renderer/GlStateManager;setFog(I)V";
	/** Only the first of vanilla's two passes, the one for the sky, asks for this. */
	private static final int SKY = -1;
	private static final float[] LAVA = {0.6F, 0.1F, 0.0F};
	/** How much a boss darkens each color. */
	private static final float[] DARKENED = {0.7F, 0.6F, 0.6F};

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
	private float bossColorModifier;
	@Shadow
	private float bossColorModifierPrev;

	/** Where the fog that vanilla has just set up starts. */
	@Unique
	private float version$start;
	/** Whether vanilla has just set up the fog of lava or, which 1.8.9 prefers, of blindness. */
	@Unique
	private boolean version$mayBeLava;
	@Unique
	private boolean version$drawsClouds;

	@Inject(method = "setupFog", at = @At("HEAD"))
	private void version$start(final int pass, final float partialTicks, final CallbackInfo info) {
		ClientProxy.worldFog().terrain().stopUsing();
		this.version$mayBeLava = false;
	}

	@Redirect(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFogStart(F)V"))
	private void version$noteStart(final float start) {
		this.version$start = start;
		GlStateManager.setFogStart(start);
	}

	/** Vanilla asks this last, once the fog is that of the distance. */
	@Redirect(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProvider;doesXZShowFog(II)Z"))
	private boolean version$setUpAir(final WorldProvider provider, final int x, final int z, final int pass, final float partialTicks) {
		boolean isThick = provider.doesXZShowFog(x, z);
		return !ClientProxy.worldFog().setUp(this.mc.theWorld, this.mc.getRenderViewEntity(), this.version$part(pass), isThick, this.farPlaneDistance,
				this.version$start, partialTicks) && isThick;
	}

	@Inject(method = "setupFog", at = {@At(value = "INVOKE", target = SET_FOG, ordinal = 0), @At(value = "INVOKE", target = SET_FOG, ordinal = 3)})
	private void version$noteLava(final int pass, final float partialTicks, final CallbackInfo info) {
		this.version$mayBeLava = true;
	}

	@Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;enableColorMaterial()V"))
	private void version$setUpLava(final int pass, final float partialTicks, final CallbackInfo info) {
		Entity viewer = this.mc.getRenderViewEntity();
		if (this.version$mayBeLava && WorldFog.isInNewerLava(viewer, partialTicks)) {
			WorldFog.setUpLava(viewer, this.version$part(pass), this.farPlaneDistance);
		}
	}

	/** 26.4.1's lava has the same color for everyone, however dark it is and whether they are blind. */
	@Inject(method = "updateFogColor",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;anaglyph:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private void version$colorLava(final float partialTicks, final CallbackInfo info) {
		if (WorldFog.isInNewerLava(this.mc.getRenderViewEntity(), partialTicks)) {
			float darkening = this.bossColorModifierPrev + (this.bossColorModifier - this.bossColorModifierPrev) * partialTicks;
			this.fogColorRed = LAVA[0] * (1.0F - (1.0F - DARKENED[0]) * darkening);
			this.fogColorGreen = LAVA[1] * (1.0F - (1.0F - DARKENED[1]) * darkening);
			this.fogColorBlue = LAVA[2];
		}
	}

	@Inject(method = "updateFogColor", at = @At("RETURN"))
	private void version$noteColor(final float partialTicks, final CallbackInfo info) {
		ClientProxy.worldFog().setColor(this.fogColorRed, this.fogColorGreen, this.fogColorBlue);
	}

	@Inject(method = "renderCloudsCheck", at = @At("HEAD"))
	private void version$startClouds(final RenderGlobal renderer, final float partialTicks, final int pass, final CallbackInfo info) {
		this.version$drawsClouds = true;
	}

	@Inject(method = "renderCloudsCheck", at = @At("RETURN"))
	private void version$endClouds(final RenderGlobal renderer, final float partialTicks, final int pass, final CallbackInfo info) {
		this.version$drawsClouds = false;
	}

	@Unique
	private WorldFog.Part version$part(final int pass) {
		if (pass == SKY) {
			return WorldFog.Part.SKY;
		}
		return this.version$drawsClouds ? WorldFog.Part.CLOUDS : WorldFog.Part.WORLD;
	}
}
