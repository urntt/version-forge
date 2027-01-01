package com.urntt.version.client.advancement;

import com.urntt.version.advancement.Frame;
import com.urntt.version.advancement.Shown;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.client.sound.NewerSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/**
 * The messages in the upper right corner about new advancements, as in 26.4.1 ({@code ToastManager} and
 * {@code AdvancementToast}): at most five below each other, which slide in, stay for five seconds, and slide out.
 */
public final class Toasts {
	static final int WIDTH = 160;
	static final int HEIGHT = 32;
	private static final int PLACES = 5;
	private static final long SLIDE_TIME = 600L;
	private static final long STAY_TIME = 5000L;
	/** When a title that needs several lines takes the place of the first text. */
	private static final long SWITCH_TIME = 1500L;
	private static final float FADE_TIME = 300.0F;
	private static final int TEXT_X = 30;
	private static final int TEXT_WIDTH = 125;
	private static final int LINE_HEIGHT = 9;
	private static final int ICON_X = 8;
	private static final int WHITE = 0xFFFFFF;
	private static final int YELLOW = 0xFFFF00;
	private static final int PINK = 0xFF88FF;
	/** The game draws texts that are more transparent than this without transparency. */
	private static final int LEAST_ALPHA = 4;

	private final LongSupplier clock;
	private final Consumer<String> sounds;
	private final Toast[] places = new Toast[PLACES];
	private final Deque<Shown> waiting = new ArrayDeque<>();

	/**
	 * @param clock tells the time in milliseconds
	 * @param sounds plays a sound event
	 */
	public Toasts(final LongSupplier clock, final Consumer<String> sounds) {
		this.clock = clock;
		this.sounds = sounds;
	}

	public void add(final Shown advancement) {
		this.waiting.add(advancement);
	}

	public void reset() {
		this.waiting.clear();
		for (int place = 0; place < PLACES; place++) {
			this.places[place] = null;
		}
	}

	/** Those that are to be seen, from the top. */
	public List<Shown> visible() {
		List<Shown> visible = new ArrayList<>();
		for (Toast toast : this.places) {
			if (toast != null) {
				visible.add(toast.advancement);
			}
		}
		return visible;
	}

	/** Moves them on, once per frame. */
	void update() {
		long now = this.clock.getAsLong();
		boolean isLeaving = false;
		boolean isComing = false;
		for (int place = 0; place < PLACES; place++) {
			Toast toast = this.places[place];
			if (toast != null) {
				isLeaving |= toast.leaveIfOver(now);
				if (toast.isGone(now)) {
					this.places[place] = null;
				}
			}
		}
		boolean isChallenge = false;
		Iterator<Shown> next = this.waiting.iterator();
		for (int place = 0; place < PLACES && next.hasNext(); place++) {
			if (this.places[place] == null) {
				Shown advancement = next.next();
				next.remove();
				this.places[place] = new Toast(advancement, now);
				isComing = true;
				isChallenge |= advancement.display.frame == Frame.CHALLENGE;
			}
		}
		if (isLeaving) {
			this.sounds.accept(NewerSounds.TOAST_OUT);
		}
		if (isComing) {
			this.sounds.accept(NewerSounds.TOAST_IN);
		}
		if (isChallenge) {
			this.sounds.accept(NewerSounds.CHALLENGE_COMPLETE);
		}
	}

	/** How much of the message at {@code place} is to be seen. */
	float visiblePart(final int place) {
		return this.places[place] == null ? 0.0F : this.places[place].visiblePart(this.clock.getAsLong());
	}

	/** Draws them over everything else. */
	public void draw(final Minecraft client) {
		this.update();
		if (client.gameSettings.hideGUI || this.visible().isEmpty()) {
			return;
		}
		long now = this.clock.getAsLong();
		client.entityRenderer.setupOverlayRendering();
		// Screens with items leave it on.
		GlStateManager.disableLighting();
		int right = new ScaledResolution(client).getScaledWidth();
		for (int place = 0; place < PLACES; place++) {
			Toast toast = this.places[place];
			if (toast != null) {
				GlStateManager.pushMatrix();
				GlStateManager.translate(right - WIDTH * toast.visiblePart(now), place * HEIGHT, 0.0F);
				toast.draw(client, now);
				GlStateManager.popMatrix();
			}
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** One message. */
	private static final class Toast {
		private final Shown advancement;
		private final long start;
		private long end = -1L;

		Toast(final Shown advancement, final long start) {
			this.advancement = advancement;
			this.start = start;
		}

		/** Answers with whether it begins to leave. */
		boolean leaveIfOver(final long now) {
			if (this.end < 0L && this.stayed(now) >= STAY_TIME) {
				this.end = now;
				return true;
			}
			return false;
		}

		boolean isGone(final long now) {
			return this.end >= 0L && now - this.end > SLIDE_TIME;
		}

		/** For how long it has been there as a whole. */
		private long stayed(final long now) {
			return Math.max(now - this.start - SLIDE_TIME, 0L);
		}

		float visiblePart(final long now) {
			float moved = Math.min((now - (this.end < 0L ? this.start : this.end)) / (float) SLIDE_TIME, 1.0F);
			return this.end < 0L ? moved * moved : 1.0F - moved * moved;
		}

		void draw(final Minecraft client, final long now) {
			Sprites.draw("toast/advancement", 0, 0, WIDTH, HEIGHT);
			FontRenderer font = client.fontRendererObj;
			Frame frame = this.advancement.display.frame;
			String kind = I18n.format("advancements.toast." + frame.id());
			int color = frame == Frame.CHALLENGE ? PINK : YELLOW;
			List<String> title = font.listFormattedStringToWidth(this.advancement.display.title.getFormattedText(), TEXT_WIDTH);
			if (title.size() == 1) {
				font.drawString(kind, TEXT_X, 7, color);
				font.drawString(title.get(0), TEXT_X, 18, WHITE);
			} else if (this.stayed(now) < SWITCH_TIME) {
				drawFading(font, kind, 11, color, (SWITCH_TIME - this.stayed(now)) / FADE_TIME);
			} else {
				int y = HEIGHT / 2 - title.size() * LINE_HEIGHT / 2;
				for (String line : title) {
					drawFading(font, line, y, WHITE, (this.stayed(now) - SWITCH_TIME) / FADE_TIME);
					y += LINE_HEIGHT;
				}
			}
			drawItem(client, this.advancement.display.icon, ICON_X, ICON_X);
		}

		private static void drawFading(final FontRenderer font, final String text, final int y, final int color, final float strength) {
			int alpha = (int) (MathHelper.clamp_float(strength, 0.0F, 1.0F) * 255.0F);
			if (alpha >= LEAST_ALPHA) {
				GlStateManager.enableBlend();
				font.drawString(text, TEXT_X, y, alpha << 24 | color);
			}
		}
	}

	/** Draws an item as in a slot, without its number and durability. */
	static void drawItem(final Minecraft client, final ItemStack stack, final int x, final int y) {
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableDepth();
		client.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
		GlStateManager.disableDepth();
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.enableBlend();
	}
}
