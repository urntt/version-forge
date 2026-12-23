package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.feature.Features;
import java.util.Collection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/** {@link Features#HUD_EFFECTS}: the status effects in the top right corner in 26.4.1 ({@code Hud.extractEffects}). */
public final class EffectIcons {
	public static final ResourceLocation FRAME =
			new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/hud/effect_background.png");
	public static final ResourceLocation AMBIENT_FRAME =
			new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/hud/effect_background_ambient.png");
	private static final int FRAME_SIZE = 24;
	private static final int DISTANCE = 25;
	private static final int TOP = 1;
	/** Harmful effects are in a second row. */
	private static final int SECOND_ROW = 26;
	/** The demo shows how much time is left above the icons. */
	private static final int DEMO_ROW = 15;
	private static final int BORDER = 3;
	private static final int FADING_TICKS = 200;

	private EffectIcons() {
	}

	/** Draws the icons, unless a screen lists the effects itself. */
	public static void draw(final int screenWidth) {
		Minecraft client = Minecraft.getMinecraft();
		Collection<PotionEffect> effects = client.thePlayer.getActivePotionEffects();
		if (effects.isEmpty() || InventoryEffects.areListedBy(client.currentScreen)) {
			return;
		}
		int beneficial = 0;
		int harmful = 0;
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		for (PotionEffect effect : ActiveEffects.ORDER.reverse().sortedCopy(effects)) {
			Potion potion = ActiveEffects.potion(effect);
			// Since 1.13 an effect says whether it shows its icon, which commands decide together with its particles.
			if (effect.getIsShowParticles() && potion.shouldRender(effect)) {
				int x = screenWidth - DISTANCE * (potion.isBadEffect() ? ++harmful : ++beneficial);
				int y = TOP + (client.isDemo() ? DEMO_ROW : 0) + (potion.isBadEffect() ? SECOND_ROW : 0);
				client.getTextureManager().bindTexture(effect.getIsAmbient() ? AMBIENT_FRAME : FRAME);
				Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
				ActiveEffects.drawIcon(potion, x + BORDER, y + BORDER, alpha(effect));
			}
		}
		client.getTextureManager().bindTexture(Gui.icons);
	}

	/** An icon blinks for the last ten seconds, more and more. */
	private static float alpha(final PotionEffect effect) {
		int duration = effect.getDuration();
		if (effect.getIsAmbient() || effect.getIsPotionDurationMax() || duration > FADING_TICKS) {
			return 1.0F;
		}
		int passedSeconds = 10 - duration / 20;
		return MathHelper.clamp_float(MathHelper.clamp_float(duration / 100.0F, 0.0F, 0.5F)
				+ MathHelper.cos(duration * (float) Math.PI / 5.0F) * MathHelper.clamp_float(passedSeconds / 40.0F, 0.0F, 0.25F), 0.0F, 1.0F);
	}
}
