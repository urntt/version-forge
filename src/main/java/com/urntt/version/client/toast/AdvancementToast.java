package com.urntt.version.client.toast;

import com.urntt.version.advancement.Frame;
import com.urntt.version.advancement.Shown;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.client.sound.NewerSounds;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;

/** Tells of an advancement, as 26.4.1's {@code AdvancementToast}. */
public final class AdvancementToast implements Toast {
	/** When a title that needs several lines takes the place of the first text. */
	private static final long SWITCH_TIME = 1500L;
	private static final float FADE_TIME = 300.0F;
	private static final int TEXT_WIDTH = 125;
	private static final int LINE_HEIGHT = 9;
	private static final int ICON_X = 8;
	private static final int WHITE = 0xFFFFFF;
	private static final int YELLOW = 0xFFFF00;
	private static final int PINK = 0xFF88FF;
	/** The game draws texts that are more transparent than this without transparency. */
	private static final int LEAST_ALPHA = 4;

	private final Shown advancement;

	public AdvancementToast(final Shown advancement) {
		this.advancement = advancement;
	}

	public Shown advancement() {
		return this.advancement;
	}

	@Override
	public boolean stays(final long stayed) {
		return stayed < Toasts.STAY_TIME;
	}

	@Override
	public String sound() {
		return this.advancement.display.frame == Frame.CHALLENGE ? NewerSounds.CHALLENGE_COMPLETE : null;
	}

	@Override
	public void draw(final Minecraft client, final long stayed) {
		Sprites.draw("toast/advancement", 0, 0, Toasts.WIDTH, Toasts.HEIGHT);
		FontRenderer font = client.fontRendererObj;
		Frame frame = this.advancement.display.frame;
		String kind = I18n.format("advancements.toast." + frame.id());
		int color = frame == Frame.CHALLENGE ? PINK : YELLOW;
		List<String> title = font.listFormattedStringToWidth(this.advancement.display.title.getFormattedText(), TEXT_WIDTH);
		if (title.size() == 1) {
			font.drawString(kind, Toasts.TEXT_X, Toasts.FIRST_LINE_Y, color);
			font.drawString(title.get(0), Toasts.TEXT_X, Toasts.SECOND_LINE_Y, WHITE);
		} else if (stayed < SWITCH_TIME) {
			drawFading(font, kind, 11, color, (SWITCH_TIME - stayed) / FADE_TIME);
		} else {
			int y = Toasts.HEIGHT / 2 - title.size() * LINE_HEIGHT / 2;
			for (String line : title) {
				drawFading(font, line, y, WHITE, (stayed - SWITCH_TIME) / FADE_TIME);
				y += LINE_HEIGHT;
			}
		}
		Toasts.drawItem(client, this.advancement.display.icon, ICON_X, ICON_X);
	}

	private static void drawFading(final FontRenderer font, final String text, final int y, final int color, final float strength) {
		int alpha = (int) (MathHelper.clamp_float(strength, 0.0F, 1.0F) * 255.0F);
		if (alpha >= LEAST_ALPHA) {
			GlStateManager.enableBlend();
			font.drawString(text, Toasts.TEXT_X, y, alpha << 24 | color);
		}
	}
}
