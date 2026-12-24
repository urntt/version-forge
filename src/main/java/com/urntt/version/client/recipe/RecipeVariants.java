package com.urntt.version.client.recipe;

import com.urntt.version.client.screen.Sprites;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** The box in {@link RecipeBook} with all recipes of one shelf, those that there is enough for first ({@code OverlayRecipeComponent}). */
final class RecipeVariants {
	private static final int CELL = 25;
	private static final int BUTTON = 24;
	private static final int BORDER = 4;
	private static final int FEW = 16;
	private static final int BOX_SIZE = 32;
	/** How far the box may reach from the middle of the page to the right and down, and up. */
	private static final int REACH = 50;
	private static final int REACH_UP = 100;
	private static final int GRID = 3;
	private static final int ITEM_CELL = 7;
	private static final int ITEM_CENTER = 5;
	private static final float ITEM_SCALE = 0.375F;

	private final List<BookRecipe> recipes;
	private final int craftable;
	private final int columns;
	private final int rows;
	private final int x;
	private final int y;

	RecipeVariants(final RecipeShelf shelf, final boolean isFiltering, final int left, final int top, final int middleX, final int middleY) {
		this.recipes = new ArrayList<>(shelf.craftable());
		this.craftable = this.recipes.size();
		if (!isFiltering) {
			this.recipes.addAll(shelf.uncraftable());
		}
		this.columns = this.recipes.size() <= FEW ? 4 : 5;
		this.rows = (this.recipes.size() + this.columns - 1) / this.columns;
		int right = left + Math.min(this.recipes.size(), this.columns) * CELL;
		this.x = left - Math.max(right - middleX - REACH, 0) / CELL * CELL;
		int below = top + this.rows * CELL - middleY - REACH;
		int movedUp = top - MathHelper.ceiling_float_int(Math.max(below, 0) / (float) CELL) * CELL;
		int above = middleY - REACH_UP - movedUp;
		this.y = movedUp + Math.max(above, 0) / CELL * CELL;
	}

	private int left(final int number) {
		return this.x + BORDER + number % this.columns * CELL;
	}

	private int top(final int number) {
		return this.y + BORDER + 1 + number / this.columns * CELL;
	}

	/** The recipe that the mouse is over, or null. */
	BookRecipe recipeAt(final int mouseX, final int mouseY) {
		for (int number = 0; number < this.recipes.size(); number++) {
			if (this.isOver(number, mouseX, mouseY)) {
				return this.recipes.get(number);
			}
		}
		return null;
	}

	private boolean isOver(final int number, final int mouseX, final int mouseY) {
		int column = mouseX - this.left(number);
		int line = mouseY - this.top(number);
		return column >= 0 && column < BUTTON && line >= 0 && line < BUTTON;
	}

	void draw(final int mouseX, final int mouseY, final int turn) {
		GlStateManager.disableDepth();
		this.drawBox(Math.min(this.recipes.size(), this.columns) * CELL + 2 * BORDER, this.rows * CELL + 2 * BORDER);
		for (int number = 0; number < this.recipes.size(); number++) {
			Sprites.draw("recipe_book/crafting_overlay" + (number < this.craftable ? "" : "_disabled")
					+ (this.isOver(number, mouseX, mouseY) ? "_highlighted" : ""), this.left(number), this.top(number), BUTTON, BUTTON);
			this.drawIngredients(this.recipes.get(number), this.left(number), this.top(number), turn);
		}
	}

	private void drawIngredients(final BookRecipe recipe, final int left, final int top, final int turn) {
		for (int cell = 0; cell < recipe.cellCount(); cell++) {
			ItemStack shown = recipe.shown(cell, turn);
			if (shown != null) {
				int slot = recipe.slot(cell, GRID, GRID);
				GlStateManager.pushMatrix();
				GlStateManager.translate(left + ITEM_CENTER + slot % GRID * ITEM_CELL, top + ITEM_CENTER + slot / GRID * ITEM_CELL, 0.0F);
				GlStateManager.scale(ITEM_SCALE, ITEM_SCALE, 1.0F);
				GlStateManager.translate(-8.0F, -8.0F, 0.0F);
				RecipeBook.drawItem(shown, 0, 0);
				GlStateManager.popMatrix();
			}
		}
	}

	/** Draws the corners and edges of the picture as they are, and repeats what is between them. */
	private void drawBox(final int width, final int height) {
		int inner = BOX_SIZE - 2 * BORDER;
		for (int drawnX = 0; drawnX < width; drawnX += part(drawnX, width, inner)) {
			for (int drawnY = 0; drawnY < height; drawnY += part(drawnY, height, inner)) {
				Sprites.drawPart("recipe_book/overlay_recipe", this.x + drawnX, this.y + drawnY, start(drawnX, width), start(drawnY, height),
						part(drawnX, width, inner), part(drawnY, height, inner), BOX_SIZE, BOX_SIZE);
			}
		}
	}

	/** How much of a side is drawn at once from a place on it. */
	private static int part(final int place, final int length, final int inner) {
		return place == 0 || place == length - BORDER ? BORDER : Math.min(inner, length - BORDER - place);
	}

	/** Where in the picture that part of a side starts. */
	private static int start(final int place, final int length) {
		return place == 0 ? 0 : place == length - BORDER ? BOX_SIZE - BORDER : BORDER;
	}
}
