package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import org.lwjgl.util.vector.Matrix4f;

/** Remembers how OpenGL places the items that are drawn during a task on the client thread, see {@code mixin.RenderItemMixin}. */
public final class DrawnItems {
	private static List<DrawnItem> recorded;

	private DrawnItems() {
	}

	/** The items that {@code draw} draws, placed from where it starts. */
	static List<DrawnItem> of(final Runnable draw) {
		recorded = new ArrayList<>();
		try {
			ModelView.of(draw);
			return recorded;
		} finally {
			recorded = null;
		}
	}

	/** The game is about to draw {@code stack}, which it does at half of its size. */
	public static void record(final ItemStack stack) {
		if (recorded != null) {
			Matrix4f half = ModelView.of(() -> GlStateManager.scale(0.5F, 0.5F, 0.5F));
			recorded.add(new DrawnItem(stack, ModelView.multiply(ModelView.current(), half)));
		}
	}

	/** An item, and where the middle of its model is. */
	static final class DrawnItem {
		final ItemStack stack;
		final Matrix4f place;

		private DrawnItem(final ItemStack stack, final Matrix4f place) {
			this.stack = stack;
			this.place = place;
		}
	}
}
