package com.urntt.version.client.creative;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Where 26.4.1 has the tabs of the creative inventory: seven instead of six in each row, two pixels narrower. They are
 * drawn from 1.8.9's picture, without the two pixels in the middle.
 */
public final class CreativeTabLayout {
	private static final ResourceLocation TABS = new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;
	private static final int SPACING = 1;
	/** How far the tabs reach into the window. */
	private static final int OVERLAP = 4;
	/** What 1.8.9's picture has for each tab. */
	private static final int PICTURE_WIDTH = 28;
	private static final int PICTURE_LAST = 5;
	private static final int ICON_SIZE = 16;

	private CreativeTabLayout() {
	}

	private static int column(final CreativeTabs tab) {
		if (tab instanceof NewerTab) {
			return ((NewerTab) tab).category().column();
		}
		return CreativePages.isAlwaysThere(tab) ? CreativeCategory.LAST_COLUMN : tab.getTabColumn();
	}

	private static boolean isTop(final CreativeTabs tab) {
		return tab instanceof NewerTab ? ((NewerTab) tab).category().isTop() : tab.isTabInFirstRow();
	}

	private static int x(final CreativeTabs tab) {
		return column(tab) * (WIDTH + SPACING);
	}

	private static int y(final CreativeTabs tab, final int windowHeight) {
		return isTop(tab) ? OVERLAP - HEIGHT : windowHeight - OVERLAP;
	}

	/** The last tabs end where the window does. */
	private static int right(final CreativeTabs tab, final int windowWidth) {
		return column(tab) < PICTURE_LAST ? 0 : windowWidth - (CreativeCategory.LAST_COLUMN + 1) * (WIDTH + SPACING) + SPACING;
	}

	/**
	 * Whether the tab is at a place.
	 *
	 * @param screen which ten pages of other mods are shown, or 0 for vanilla's
	 * @param x from the left side of the window
	 * @param y from its top
	 */
	public static boolean contains(final CreativeTabs tab, final int screen, final int x, final int y, final int windowWidth,
			final int windowHeight) {
		if (tab == null || tab.getTabPage() != screen && !CreativePages.isAlwaysThere(tab)) {
			return false;
		}
		int left = x(tab) + right(tab, windowWidth);
		int top = y(tab, windowHeight);
		return x >= left && x < left + WIDTH && y >= top && y < top + HEIGHT;
	}

	/** Draws the tab at a window whose corner is at {@code left} and {@code top}. */
	public static void draw(final GuiContainer screen, final RenderItem items, final FontRenderer font, final CreativeTabs tab,
			final boolean isSelected, final int left, final int top, final int windowWidth, final int windowHeight) {
		int column = column(tab);
		int u = (column == 0 ? 0 : column == CreativeCategory.LAST_COLUMN ? PICTURE_LAST : 1) * PICTURE_WIDTH;
		int v = (isTop(tab) ? 0 : 2 * HEIGHT) + (isSelected ? HEIGHT : 0);
		int x = left + x(tab) + right(tab, windowWidth);
		int y = top + y(tab, windowHeight);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TABS);
		GlStateManager.disableLighting();
		GlStateManager.color(1.0F, 1.0F, 1.0F);
		GlStateManager.enableBlend();
		int half = WIDTH / 2;
		screen.drawTexturedModalRect(x, y, u, v, half, HEIGHT);
		screen.drawTexturedModalRect(x + half, y, u + PICTURE_WIDTH - half, v, half, HEIGHT);
		int iconX = x + (WIDTH - ICON_SIZE) / 2;
		int iconY = y + (HEIGHT - ICON_SIZE) / 2 + (isTop(tab) ? 1 : -1);
		float height = items.zLevel;
		items.zLevel = 100.0F;
		GlStateManager.enableLighting();
		GlStateManager.enableRescaleNormal();
		ItemStack icon = tab.getIconItemStack();
		items.renderItemAndEffectIntoGUI(icon, iconX, iconY);
		items.renderItemOverlays(font, icon, iconX, iconY);
		GlStateManager.disableLighting();
		items.zLevel = height;
	}
}
