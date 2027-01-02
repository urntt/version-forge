package com.urntt.version.client.toast;

import com.urntt.version.client.sound.NewerSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/**
 * The messages in the upper right corner about new advancements and recipes, as in 26.4.1 ({@code ToastManager}): at most
 * five below each other, which slide in, stay for five seconds, and slide out.
 */
public final class Toasts {
	public static final int WIDTH = 160;
	public static final int HEIGHT = 32;
	static final long STAY_TIME = 5000L;
	static final int TEXT_X = 30;
	static final int FIRST_LINE_Y = 7;
	static final int SECOND_LINE_Y = 18;
	private static final int PLACES = 5;
	private static final long SLIDE_TIME = 600L;

	private final LongSupplier clock;
	private final Consumer<String> sounds;
	private final Place[] places = new Place[PLACES];
	private final Deque<Toast> waiting = new ArrayDeque<>();

	/**
	 * @param clock tells the time in milliseconds
	 * @param sounds plays a sound event
	 */
	public Toasts(final LongSupplier clock, final Consumer<String> sounds) {
		this.clock = clock;
		this.sounds = sounds;
	}

	public void add(final Toast toast) {
		this.waiting.add(toast);
	}

	/** Adds what a new recipe makes to the message about them, if it is still there, or to a new one. */
	public void addRecipe(final ItemStack result) {
		RecipeToast recipes = null;
		List<Toast> all = new ArrayList<>(this.visible());
		all.addAll(this.waiting);
		for (Toast toast : all) {
			if (recipes == null && toast instanceof RecipeToast) {
				recipes = (RecipeToast) toast;
			}
		}
		if (recipes == null) {
			recipes = new RecipeToast();
			this.add(recipes);
		}
		recipes.add(result);
	}

	public void reset() {
		this.waiting.clear();
		for (int place = 0; place < PLACES; place++) {
			this.places[place] = null;
		}
	}

	/** Those that are to be seen, from the top. */
	public List<Toast> visible() {
		List<Toast> visible = new ArrayList<>();
		for (Place place : this.places) {
			if (place != null) {
				visible.add(place.toast);
			}
		}
		return visible;
	}

	/** Moves them on, once per frame. */
	void update() {
		long now = this.clock.getAsLong();
		Set<String> heard = new LinkedHashSet<>();
		for (int place = 0; place < PLACES; place++) {
			Place taken = this.places[place];
			if (taken != null) {
				if (taken.turnsAround(now)) {
					heard.add(taken.isLeaving ? NewerSounds.TOAST_OUT : NewerSounds.TOAST_IN);
				}
				if (taken.isGone(now)) {
					this.places[place] = null;
				}
			}
		}
		Set<String> own = new LinkedHashSet<>();
		Iterator<Toast> next = this.waiting.iterator();
		for (int place = 0; place < PLACES && next.hasNext(); place++) {
			if (this.places[place] == null) {
				Toast toast = next.next();
				next.remove();
				this.places[place] = new Place(toast, now);
				heard.add(NewerSounds.TOAST_IN);
				if (toast.sound() != null) {
					own.add(toast.sound());
				}
			}
		}
		heard.forEach(this.sounds);
		own.forEach(this.sounds);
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
			Place taken = this.places[place];
			if (taken != null) {
				GlStateManager.pushMatrix();
				GlStateManager.translate(right - WIDTH * taken.visiblePart(now), place * HEIGHT, 0.0F);
				taken.toast.draw(client, taken.stayed(now));
				GlStateManager.popMatrix();
			}
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Draws an item as in a slot, without its number and durability. */
	public static void drawItem(final Minecraft client, final ItemStack stack, final int x, final int y) {
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableDepth();
		client.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
		GlStateManager.disableDepth();
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.enableBlend();
	}

	/** Where a message is, and how it moves. */
	private static final class Place {
		private final Toast toast;
		private boolean isLeaving;
		/** When it began to come or to leave. */
		private long moving;
		/** When it was last there as a whole for the first time. */
		private long whole;

		Place(final Toast toast, final long now) {
			this.toast = toast;
			this.moving = now;
			this.whole = now;
		}

		/** Answers with whether it begins to leave, or to come back because there is more to tell. */
		boolean turnsAround(final long now) {
			if (!this.isLeaving && now - this.moving <= SLIDE_TIME) {
				this.whole = now;
			}
			if (this.toast.stays(this.stayed(now)) != this.isLeaving) {
				return false;
			}
			this.moving = now - (long) ((1.0F - this.visiblePart(now)) * SLIDE_TIME);
			this.isLeaving = !this.isLeaving;
			return true;
		}

		boolean isGone(final long now) {
			return this.isLeaving && now - this.moving > SLIDE_TIME;
		}

		/** For how long it has been there as a whole. */
		long stayed(final long now) {
			return now - this.whole;
		}

		float visiblePart(final long now) {
			float moved = Math.min(Math.max(now - this.moving, 0L) / (float) SLIDE_TIME, 1.0F);
			return this.isLeaving ? 1.0F - moved * moved : moved * moved;
		}
	}
}
