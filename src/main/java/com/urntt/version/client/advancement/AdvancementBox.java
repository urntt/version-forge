package com.urntt.version.client.advancement;

import com.urntt.version.advancement.Shown;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.client.toast.Toasts;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;

/** An advancement in its tree, as in 26.4.1 ({@code AdvancementWidget}). */
final class AdvancementBox {
	/** The distance between two in a tree. */
	static final int CELL_WIDTH = 28;
	static final int CELL_HEIGHT = 27;
	private static final int SIZE = 26;
	private static final int MIDDLE = SIZE / 2;
	private static final int FRAME_X = 3;
	private static final int ICON_X = 8;
	private static final int ICON_Y = 5;
	private static final int TITLE_X = 32;
	private static final int TITLE_Y = 9;
	private static final int TITLE_SPACE = 17;
	private static final int TITLE_LEAST_WIDTH = 80;
	private static final int TITLE_MOST_WIDTH = 163;
	private static final int LINE_HEIGHT = 9;
	private static final int TEXT_EDGE = 5;
	private static final int PICTURE_WIDTH = 200;
	private static final int PICTURE_BORDER = 10;
	/** How much narrower the lines of a description may become to fill its box better. */
	private static final int[] NARROWER = {0, 10, -10, 25, -25};
	private static final int WELL_FILLED = 10;
	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREEN = 0xFF00FF00;

	final Shown advancement;
	/** The one before it, or null. */
	private final AdvancementBox parent;
	private final FontRenderer font;
	private final int x;
	private final int y;
	private final List<String> title;
	private final List<String> description;
	private final int width;

	AdvancementBox(final Shown advancement, final AdvancementBox parent, final FontRenderer font) {
		this.advancement = advancement;
		this.parent = parent;
		this.font = font;
		this.x = MathHelper.floor_float(advancement.x * CELL_WIDTH);
		this.y = MathHelper.floor_float(advancement.y * CELL_HEIGHT);
		this.title = font.listFormattedStringToWidth(advancement.display.title.getFormattedText(), TITLE_MOST_WIDTH);
		int progress = advancement.requirementCount > 1
				? font.getStringWidth(progress(advancement.requirementCount, advancement.requirementCount)) + ICON_X : 0;
		int inner = TITLE_X - FRAME_X + Math.max(this.widest(this.title), TITLE_LEAST_WIDTH) + progress;
		this.description = this.split(advancement, inner);
		this.width = Math.max(inner, this.widest(this.description)) + FRAME_X + TEXT_EDGE;
	}

	private static String progress(final int met, final int count) {
		return I18n.format("advancements.progress", met, count);
	}

	private int widest(final List<String> lines) {
		return lines.stream().mapToInt(this.font::getStringWidth).max().orElse(0);
	}

	/** Breaks the description into lines that are nearly as wide as the box. */
	private List<String> split(final Shown shown, final int wanted) {
		IChatComponent text = shown.display.description.createCopy();
		if (text.getChatStyle().getColor() == null) {
			text.getChatStyle().setColor(shown.display.frame.color());
		}
		if (text.getUnformattedText().isEmpty()) {
			return Collections.emptyList();
		}
		List<String> best = null;
		int least = Integer.MAX_VALUE;
		for (int narrower : NARROWER) {
			List<String> lines = this.font.listFormattedStringToWidth(text.getFormattedText(), wanted - narrower);
			int off = Math.abs(this.widest(lines) - wanted);
			if (off <= WELL_FILLED) {
				return lines;
			}
			if (off < least) {
				least = off;
				best = lines;
			}
		}
		return best;
	}

	int x() {
		return this.x;
	}

	int y() {
		return this.y;
	}

	private boolean isShown() {
		return !this.advancement.display.isHidden || this.advancement.isDone();
	}

	/** Whether the mouse, which is seen from the corner of the tree, is over it. */
	boolean isAt(final int mouseX, final int mouseY) {
		return this.isShown() && mouseX >= this.x && mouseX <= this.x + SIZE && mouseY >= this.y && mouseY <= this.y + SIZE;
	}

	/** Draws the line from the one before it, or the dark edge of that line. */
	void drawLine(final int left, final int top, final boolean isEdge) {
		if (this.parent == null) {
			return;
		}
		int from = left + this.parent.x + MIDDLE;
		int bend = left + this.parent.x + SIZE + 4;
		int to = left + this.x + MIDDLE;
		int fromY = top + this.parent.y + MIDDLE;
		int toY = top + this.y + MIDDLE;
		int high = Math.min(fromY, toY) + 1;
		int low = Math.max(fromY, toY);
		if (isEdge) {
			Gui.drawRect(from, fromY - 1, bend + 1, fromY + 2, BLACK);
			Gui.drawRect(from, fromY, bend + 2, fromY + 1, BLACK);
			Gui.drawRect(bend - 1, toY - 1, to + 1, toY + 2, BLACK);
			if (high < low) {
				Gui.drawRect(bend - 1, high, bend, low, BLACK);
				Gui.drawRect(bend + 1, high, bend + 2, low, BLACK);
			}
		} else {
			Gui.drawRect(from, fromY, bend + 1, fromY + 1, WHITE);
			Gui.drawRect(bend, toY, to + 1, toY + 1, WHITE);
			if (high < low) {
				Gui.drawRect(bend, high, bend + 1, low, WHITE);
			}
		}
	}

	void draw(final Minecraft client, final int left, final int top) {
		if (this.isShown()) {
			this.drawFrame(client, left, top);
		}
	}

	private void drawFrame(final Minecraft client, final int left, final int top) {
		Sprites.draw("advancements/" + this.advancement.display.frame.id() + "_frame_" + obtained(this.advancement.isDone()),
				left + this.x + FRAME_X, top + this.y, SIZE, SIZE);
		Toasts.drawItem(client, this.advancement.display.icon, left + this.x + ICON_X, top + this.y + ICON_Y);
	}

	private static String obtained(final boolean isDone) {
		return isDone ? "obtained" : "unobtained";
	}

	/**
	 * Draws what it is about, to the side where there is room.
	 *
	 * @param windowLeft where the inside of the window starts on the screen
	 */
	void drawDetails(final Minecraft client, final int left, final int top, final int windowLeft, final int screenWidth, final int windowHeight) {
		int titleHeight = this.title.size() * LINE_HEIGHT + TITLE_SPACE;
		int titleTop = top + this.y + (SIZE - titleHeight) / 2;
		int textHeight = this.description.size() * LINE_HEIGHT;
		int boxHeight = titleHeight + textHeight + 6;
		boolean isLeft = windowLeft + left + this.x + this.width + SIZE >= screenWidth;
		boolean isAbove = titleTop + boxHeight >= windowHeight;
		int boxLeft = left + this.x - (isLeft ? this.width - SIZE - 6 : 0);
		if (!this.description.isEmpty()) {
			Sprites.drawBox("advancements/title_box", boxLeft, isAbove ? titleTop + titleHeight - boxHeight : titleTop, 0, this.width, boxHeight,
					this.width, PICTURE_WIDTH, SIZE, PICTURE_BORDER);
		}
		this.drawTitleBox(boxLeft, titleTop, titleHeight);
		this.drawLines(this.title, isLeft ? boxLeft + TEXT_EDGE : left + this.x + TITLE_X, titleTop + TITLE_Y, WHITE);
		if (this.advancement.requirementCount > 1) {
			String progress = progress(this.advancement.metCount, this.advancement.requirementCount);
			int right = left + this.x + (isLeft ? 0 : this.width - TEXT_EDGE);
			this.font.drawStringWithShadow(progress, right - this.font.getStringWidth(progress), titleTop + TITLE_Y, WHITE);
		}
		this.drawLines(this.description, boxLeft + TEXT_EDGE, isAbove ? titleTop - textHeight + 1 : titleTop + titleHeight, GREEN);
		this.drawFrame(client, left, top);
	}

	/** The box behind the title shows how much is done. */
	private void drawTitleBox(final int left, final int top, final int height) {
		int done = this.advancement.metCount * this.width / this.advancement.requirementCount;
		if (this.advancement.isDone() || done < 2 || done > this.width - 2) {
			Sprites.drawBox("advancements/box_" + obtained(done >= 2), left, top, 0, this.width, height, this.width, PICTURE_WIDTH, SIZE, PICTURE_BORDER);
			return;
		}
		int frame = Math.max(this.width, PICTURE_WIDTH);
		Sprites.drawBox("advancements/box_obtained", left, top, 0, done, height, frame, PICTURE_WIDTH, SIZE, PICTURE_BORDER);
		Sprites.drawBox("advancements/box_unobtained", left + done, top, frame - this.width + done, this.width - done, height, frame, PICTURE_WIDTH,
				SIZE, PICTURE_BORDER);
	}

	private void drawLines(final List<String> lines, final int x, final int y, final int color) {
		for (int line = 0; line < lines.size(); line++) {
			this.font.drawStringWithShadow(lines.get(line), x, y + line * LINE_HEIGHT, color);
		}
	}
}
