package com.urntt.version.client.toast;

import com.urntt.version.client.screen.Sprites;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

/** Tells of new recipes, as 26.4.1's {@code RecipeToast}: one message for all of them, which shows what they make in turns. */
public final class RecipeToast implements Toast {
	private static final int TITLE_COLOR = 0x500050;
	private static final int TEXT_COLOR = 0x000000;
	private static final int ICON_X = 8;
	private static final int STATION_X = 3;
	private static final float STATION_SIZE = 0.6F;
	private static final float ABOVE = 50.0F;

	private final List<ItemStack> results = new ArrayList<>();
	private boolean isChanged;
	private long lastChange;

	/** @param result what a new recipe makes */
	public void add(final ItemStack result) {
		this.results.add(result);
		this.isChanged = true;
	}

	public List<ItemStack> results() {
		return this.results;
	}

	@Override
	public boolean stays(final long stayed) {
		if (this.isChanged) {
			this.lastChange = stayed;
			this.isChanged = false;
		}
		return stayed - this.lastChange < Toasts.STAY_TIME;
	}

	/** Which of the results to show. */
	int current(final long stayed) {
		return (int) (stayed / Math.max(1.0, (double) Toasts.STAY_TIME / this.results.size()) % this.results.size());
	}

	@Override
	public void draw(final Minecraft client, final long stayed) {
		Sprites.draw("toast/recipe", 0, 0, Toasts.WIDTH, Toasts.HEIGHT);
		FontRenderer font = client.fontRendererObj;
		font.drawString(I18n.format("toast.version.recipes"), Toasts.TEXT_X, Toasts.FIRST_LINE_Y, TITLE_COLOR);
		font.drawString(I18n.format("toast.version.recipes.where"), Toasts.TEXT_X, Toasts.SECOND_LINE_Y, TEXT_COLOR);
		GlStateManager.pushMatrix();
		GlStateManager.scale(STATION_SIZE, STATION_SIZE, 1.0F);
		Toasts.drawItem(client, new ItemStack(Blocks.crafting_table), STATION_X, STATION_X);
		GlStateManager.popMatrix();
		// Over the table, whose corner it covers.
		GlStateManager.pushMatrix();
		GlStateManager.translate(0.0F, 0.0F, ABOVE);
		Toasts.drawItem(client, this.results.get(this.current(stayed)), ICON_X, ICON_X);
		GlStateManager.popMatrix();
	}
}
