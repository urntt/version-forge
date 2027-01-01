package com.urntt.version.client.recipe;

import com.urntt.version.network.RecipesPayload;
import com.urntt.version.recipe.Unlocks;
import java.util.Collections;
import java.util.Set;
import net.minecraft.item.crafting.IRecipe;

/** What the server has told about the recipes that the player has learned. */
public final class OwnRecipes {
	private boolean isLimited;
	private Set<String> names = Collections.emptySet();

	public void onTold(final RecipesPayload recipes) {
		this.isLimited = recipes.isLimited();
		this.names = recipes.names();
	}

	public void reset() {
		this.isLimited = false;
		this.names = Collections.emptySet();
	}

	public boolean isLimited() {
		return this.isLimited;
	}

	/** Whether the player knows {@code recipe}, or does not have to. */
	public boolean allows(final IRecipe recipe) {
		if (!this.isLimited) {
			return true;
		}
		String name = Unlocks.get().name(recipe);
		return name == null || this.names.contains(name);
	}

	/** Changes whenever {@link #allows} may answer something else. */
	Object state() {
		return this.names;
	}
}
