package com.urntt.version.client.hud;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Ordering;
import com.urntt.version.effect.NewerEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

/** What the HUD and the inventory of 26.4.1 share about the player's status effects. */
public final class ActiveEffects {
	/** Holds the icons of the effects, which follow the player's resource pack. */
	private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
	private static final int INVENTORY_SIZE = 256;
	private static final int ICONS_V = 198;
	private static final int ICON_SIZE = 18;
	private static final int ICONS_PER_ROW = 8;
	/** From this many ticks on, how long an effect lasts does not count for its place. */
	private static final int LONG = 32_147;

	/** From the one that ends first to beacons' ({@code MobEffectInstance.compareTo}). */
	static final Ordering<PotionEffect> ORDER = Ordering.from((first, second) -> {
		ComparisonChain chain = ComparisonChain.start().compareFalseFirst(first.getIsAmbient(), second.getIsAmbient());
		if ((first.getDuration() <= LONG || second.getDuration() <= LONG) && !(first.getIsAmbient() && second.getIsAmbient())) {
			chain = chain.compareFalseFirst(first.getIsPotionDurationMax(), second.getIsPotionDurationMax())
					.compare(first.getDuration(), second.getDuration());
		}
		return chain.compare(potion(first).getLiquidColor(), potion(second).getLiquidColor()).result();
	});

	private ActiveEffects() {
	}

	static Potion potion(final PotionEffect effect) {
		return Potion.potionTypes[effect.getPotionID()];
	}

	/** Draws the picture of {@code potion}, if it has one. */
	public static void drawIcon(final Potion potion, final int x, final int y, final float alpha) {
		if (potion instanceof NewerEffect) {
			GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
			Minecraft.getMinecraft().getTextureManager().bindTexture(((NewerEffect) potion).icon());
			Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			return;
		}
		if (potion.hasStatusIcon()) {
			int icon = potion.getStatusIconIndex();
			GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
			Minecraft.getMinecraft().getTextureManager().bindTexture(INVENTORY);
			Gui.drawModalRectWithCustomSizedTexture(x, y, icon % ICONS_PER_ROW * ICON_SIZE, ICONS_V + icon / ICONS_PER_ROW * ICON_SIZE,
					ICON_SIZE, ICON_SIZE, INVENTORY_SIZE, INVENTORY_SIZE);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		}
	}
}
