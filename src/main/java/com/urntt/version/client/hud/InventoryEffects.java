package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.hud.ContainerScreenAccessor;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#INVENTORY_EFFECTS}: the status effects to the right of 26.4.1's inventories, in boxes as wide as their
 * text or as the room for them ({@code EffectsInInventory}).
 */
public final class InventoryEffects {
	public static final ResourceLocation BOX =
			new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/container/inventory/effect_background.png");
	public static final ResourceLocation AMBIENT_BOX =
			new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/container/inventory/effect_background_ambient.png");
	/** The boxes' picture, and the part of it at each end that is not repeated. */
	private static final int BOX_SIZE = 32;
	private static final int BOX_BORDER = 4;
	private static final int GAP = 2;
	/** From this much room on, the boxes show text. */
	private static final int TEXT_ROOM = 120;
	private static final int MARGIN = 7;
	private static final int LINE = 9;
	private static final int DISTANCE = 33;
	private static final int MOST_ROWS = 5;
	private static final int WHITE = 0xFFFFFF;
	private static final int GRAY = 0x808080;
	private static final int TICKS_PER_SECOND = 20;
	private static final int MINUTE = 60;

	private InventoryEffects() {
	}

	public static boolean areNewer() {
		return VersionRules.client(Features.INVENTORY_EFFECTS) == GameVersion.V26_4_1;
	}

	/** Whether {@code screen} shows the effects the player has, for which the newer list needs some room. */
	static boolean areListedBy(final GuiScreen screen) {
		return screen instanceof InventoryEffectRenderer && (!areNewer() || room((GuiContainer) screen) >= BOX_SIZE);
	}

	private static int left(final GuiContainer screen) {
		ContainerScreenAccessor place = (ContainerScreenAccessor) screen;
		return place.version$getLeft() + place.version$getWidth() + GAP;
	}

	private static int room(final GuiContainer screen) {
		return screen.width - left(screen);
	}

	/** Draws the list next to {@code screen}. */
	public static void draw(final GuiContainer screen) {
		List<PotionEffect> effects = shown(screen);
		if (effects.isEmpty()) {
			return;
		}
		Minecraft client = Minecraft.getMinecraft();
		FontRenderer font = client.fontRendererObj;
		int x = left(screen);
		int y = ((ContainerScreenAccessor) screen).version$getTop();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		for (PotionEffect effect : effects) {
			Potion potion = ActiveEffects.potion(effect);
			String name = name(effect);
			int width = boxWidth(screen, effect);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			client.getTextureManager().bindTexture(effect.getIsAmbient() ? AMBIENT_BOX : BOX);
			drawBox(x, y, width);
			ActiveEffects.drawIcon(potion, x + MARGIN, y + MARGIN, 1.0F);
			potion.renderInventoryEffect(x, y, effect, client);
			int textWidth = width - BOX_SIZE - MARGIN;
			if (textWidth > 0 && potion.shouldRenderInvText(effect)) {
				font.drawStringWithShadow(clip(font, name, textWidth), x + BOX_SIZE, y + MARGIN, WHITE);
				font.drawStringWithShadow(duration(effect), x + BOX_SIZE, y + MARGIN + LINE, GRAY);
			}
			y += distance(effects);
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** The name and duration of the effect that the mouse points at, if its box has no room for them. */
	public static List<String> tooltip(final GuiContainer screen, final int mouseX, final int mouseY) {
		FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
		List<PotionEffect> effects = shown(screen);
		int x = left(screen);
		int y = ((ContainerScreenAccessor) screen).version$getTop();
		List<String> tooltip = Collections.emptyList();
		for (PotionEffect effect : effects) {
			int width = boxWidth(screen, effect);
			boolean isShortened = font.getStringWidth(name(effect)) > width - BOX_SIZE - MARGIN;
			if (isShortened && mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + distance(effects)) {
				tooltip = Arrays.asList(name(effect), duration(effect));
			}
			y += distance(effects);
		}
		return tooltip;
	}

	private static List<PotionEffect> shown(final GuiContainer screen) {
		Collection<PotionEffect> effects = Minecraft.getMinecraft().thePlayer.getActivePotionEffects();
		return room(screen) < BOX_SIZE ? Collections.emptyList() : ActiveEffects.ORDER.sortedCopy(
				effects.stream().filter(effect -> ActiveEffects.potion(effect).shouldRender(effect))::iterator);
	}

	private static int distance(final List<PotionEffect> effects) {
		return effects.size() > MOST_ROWS ? DISTANCE * (MOST_ROWS - 1) / (effects.size() - 1) : DISTANCE;
	}

	private static int boxWidth(final GuiContainer screen, final PotionEffect effect) {
		FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
		int text = Math.max(font.getStringWidth(name(effect)), font.getStringWidth(duration(effect)));
		return Math.min(room(screen) >= TEXT_ROOM ? room(screen) - MARGIN : BOX_SIZE, BOX_SIZE + text + MARGIN);
	}

	/** Draws the box's ends, and as much as needed of what is between them. */
	private static void drawBox(final int x, final int y, final int width) {
		int inner = BOX_SIZE - 2 * BOX_BORDER;
		drawPart(x, y, 0, BOX_BORDER);
		for (int drawn = BOX_BORDER; drawn < width - BOX_BORDER; drawn += inner) {
			drawPart(x + drawn, y, BOX_BORDER, Math.min(inner, width - BOX_BORDER - drawn));
		}
		drawPart(x + width - BOX_BORDER, y, BOX_SIZE - BOX_BORDER, BOX_BORDER);
	}

	private static void drawPart(final int x, final int y, final int u, final int width) {
		Gui.drawModalRectWithCustomSizedTexture(x, y, u, 0.0F, width, BOX_SIZE, BOX_SIZE, BOX_SIZE);
	}

	private static String clip(final FontRenderer font, final String text, final int width) {
		return font.getStringWidth(text) <= width ? text : font.trimStringToWidth(text, width - font.getStringWidth("...")) + "...";
	}

	private static String name(final PotionEffect effect) {
		String name = I18n.format(ActiveEffects.potion(effect).getName());
		int amplifier = effect.getAmplifier();
		return amplifier >= 1 && amplifier <= 9 ? name + " " + I18n.format("enchantment.level." + (amplifier + 1)) : name;
	}

	private static String duration(final PotionEffect effect) {
		if (effect.getIsPotionDurationMax()) {
			return Potion.getDurationString(effect);
		}
		int seconds = effect.getDuration() / TICKS_PER_SECOND;
		int minutes = seconds / MINUTE;
		String rest = String.format(Locale.ROOT, "%02d:%02d", minutes % MINUTE, seconds % MINUTE);
		return minutes >= MINUTE ? String.format(Locale.ROOT, "%02d:", minutes / MINUTE) + rest : rest;
	}
}
