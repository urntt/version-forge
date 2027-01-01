package com.urntt.version.client.option;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * {@link NewerOption#HIGH_CONTRAST}: buttons, menus, and tooltips in black with bright edges, like 26.4.1's resource pack
 * {@code high_contrast}, which also goes over those of the player. The pictures are the mod's own, painted over the textures
 * that the game would use, so that the rest of them stays.
 */
public final class HighContrast {
	private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");

	private static final int BLACK = 0xFF000000;
	/** What one can use. */
	static final int BRIGHT = 0xFF57FFE1;
	/** What one cannot use. */
	static final int UNUSABLE = 0xFFB88BF8;
	/** Behind what the mouse points at. */
	static final int POINTED = 0xFF0D4039;
	/** Between the lists and the rest of their screens. */
	private static final int SEPARATOR = 0xFFFFFF55;
	private static final int TOOLTIP_BACKGROUND = 0xF2000000;
	private static final int USUAL_TOOLTIP_BACKGROUND = 0xF0100010;
	/** What lies over the world behind a menu. */
	private static final int MENU_BACKGROUND = 0xCC000000;

	private static final int WHOLE = 256;
	private static final int BUTTON_WIDTH = 200;
	private static final int BUTTON = 20;
	/** Where the texture has the buttons, and below each other that for the language and those with a lock. */
	private static final int UNUSABLE_BUTTON = 46;
	private static final int USUAL_BUTTON = 66;
	private static final int POINTED_BUTTON = 86;
	private static final int LANGUAGE_BUTTON = 106;
	private static final int LOCK_BUTTON = 146;

	private static final String[] GLOBE = {
			"....######....",
			"..##..##..##..",
			".#...#..#...#.",
			".#..#....#..#.",
			"##############",
			"#...#....#...#",
			"#...#....#...#",
			"#...#....#...#",
			"#...#....#...#",
			"##############",
			".#..#....#..#.",
			".#...#..#...#.",
			"..##..##..##..",
			"....######...."};
	private static final String[] LOCKED = {
			"...####...",
			"..##..##..",
			"..#....#..",
			"..#....#..",
			"##########",
			"##########",
			"####..####",
			"####..####",
			"#####.####",
			"##########",
			"##########"};
	private static final String[] UNLOCKED = {
			"......####",
			".....##..#",
			".....#...#",
			".....#....",
			"##########",
			"##########",
			"####..####",
			"####..####",
			"#####.####",
			"##########",
			"##########"};

	private final Map<ResourceLocation, UnaryOperator<BufferedImage>> painters = new HashMap<>();
	private boolean isShown;

	public HighContrast() {
		this.painters.put(WIDGETS, HighContrast::paintWidgets);
		this.painters.put(Gui.optionsBackground, HighContrast::paintBackground);
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		boolean isOn = NewerOption.HIGH_CONTRAST.isOn();
		if (event.phase == TickEvent.Phase.END && isOn != this.isShown) {
			this.isShown = isOn;
			TextureManager textures = Minecraft.getMinecraft().getTextureManager();
			this.painters.forEach((location, painter) -> {
				textures.deleteTexture(location);
				textures.loadTexture(location, isOn ? new PaintedTexture(location, painter) : new SimpleTexture(location));
			});
		}
	}

	/** The color of a part of a tooltip, whose edge has two. */
	public static int tooltipColor(final int usual) {
		if (!NewerOption.HIGH_CONTRAST.isOn()) {
			return usual;
		}
		return usual == USUAL_TOOLTIP_BACKGROUND ? TOOLTIP_BACKGROUND : BRIGHT;
	}

	/** The color over the world behind a menu, but not behind what belongs to the world, such as a chest. */
	public static int menuColor(final int usual, final boolean belongsToWorld) {
		return NewerOption.HIGH_CONTRAST.isOn() && !belongsToWorld ? MENU_BACKGROUND : usual;
	}

	/** Draws the edge of a list, for which the usual darker background is not to be seen on black. */
	public static void drawListEdge(final int left, final int right, final int startY, final int endY) {
		if (NewerOption.HIGH_CONTRAST.isOn() && endY > startY) {
			int y = startY == 0 ? endY - 1 : startY;
			Gui.drawRect(left, y, right, y + 1, SEPARATOR);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		}
	}

	private static BufferedImage paintBackground(final BufferedImage usual) {
		BufferedImage black = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		black.setRGB(0, 0, BLACK);
		return black;
	}

	/** Paints over the buttons; the hotbar in the same texture stays. */
	static BufferedImage paintWidgets(final BufferedImage usual) {
		Canvas canvas = new Canvas(usual);
		canvas.button(0, UNUSABLE_BUTTON, BUTTON_WIDTH, BLACK, UNUSABLE);
		canvas.button(0, USUAL_BUTTON, BUTTON_WIDTH, BLACK, BRIGHT);
		canvas.button(0, POINTED_BUTTON, BUTTON_WIDTH, POINTED, BRIGHT);
		canvas.button(0, LANGUAGE_BUTTON, BLACK, BRIGHT, GLOBE);
		canvas.button(0, LANGUAGE_BUTTON + BUTTON, POINTED, BRIGHT, GLOBE);
		String[][] locks = {LOCKED, UNLOCKED};
		for (int lock = 0; lock < locks.length; lock++) {
			canvas.button(lock * BUTTON, LOCK_BUTTON, BLACK, BRIGHT, locks[lock]);
			canvas.button(lock * BUTTON, LOCK_BUTTON + BUTTON, POINTED, BRIGHT, locks[lock]);
			canvas.button(lock * BUTTON, LOCK_BUTTON + 2 * BUTTON, BLACK, UNUSABLE, locks[lock]);
		}
		return canvas.picture;
	}

	/** A picture in the units of 1.8.9's textures, which may have several pixels for each in a resource pack. */
	private static final class Canvas {
		private final BufferedImage picture;
		private final int scale;

		private Canvas(final BufferedImage usual) {
			// Small pictures would not have a pixel for each unit.
			int size = Math.max(WHOLE, usual.getWidth());
			this.scale = size / WHOLE;
			this.picture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) {
					this.picture.setRGB(x, y, usual.getRGB(x * usual.getWidth() / size, y * usual.getHeight() / size));
				}
			}
		}

		private void fill(final int x, final int y, final int width, final int height, final int color) {
			for (int row = y * this.scale; row < (y + height) * this.scale; row++) {
				for (int column = x * this.scale; column < (x + width) * this.scale; column++) {
					this.picture.setRGB(column, row, color);
				}
			}
		}

		/** A button with an edge and without its corners. */
		private void button(final int x, final int y, final int width, final int color, final int edge) {
			this.fill(x, y, width, BUTTON, 0);
			this.fill(x + 1, y, width - 2, BUTTON, edge);
			this.fill(x, y + 1, width, BUTTON - 2, edge);
			this.fill(x + 1, y + 1, width - 2, BUTTON - 2, color);
		}

		private void button(final int x, final int y, final int color, final int edge, final String[] sign) {
			this.button(x, y, BUTTON, color, edge);
			int left = x + (BUTTON - sign[0].length()) / 2;
			int top = y + (BUTTON - sign.length) / 2;
			for (int row = 0; row < sign.length; row++) {
				for (int column = 0; column < sign[row].length(); column++) {
					if (sign[row].charAt(column) == '#') {
						this.fill(left + column, top + row, 1, 1, edge);
					}
				}
			}
		}
	}

	/** A texture of the game with something painted over it, also after the game has loaded its resources again. */
	private static final class PaintedTexture extends AbstractTexture {
		private final ResourceLocation location;
		private final UnaryOperator<BufferedImage> painter;

		private PaintedTexture(final ResourceLocation location, final UnaryOperator<BufferedImage> painter) {
			this.location = location;
			this.painter = painter;
		}

		@Override
		public void loadTexture(final IResourceManager resources) throws IOException {
			this.deleteGlTexture();
			try (InputStream file = resources.getResource(this.location).getInputStream()) {
				TextureUtil.uploadTextureImage(this.getGlTextureId(), this.painter.apply(TextureUtil.readBufferedImage(file)));
			}
		}
	}
}
