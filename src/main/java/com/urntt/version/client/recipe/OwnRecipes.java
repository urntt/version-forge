package com.urntt.version.client.recipe;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.RecipesPayload;
import com.urntt.version.network.SeenRecipesPayload;
import com.urntt.version.recipe.Unlocks;
import io.netty.buffer.Unpooled;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;

/** What the server has told about the recipes that the player has learned, and {@link Features#NEW_RECIPES}. */
public final class OwnRecipes {
	private boolean isLimited;
	private boolean isTold;
	/** Another set whenever it changes. */
	private Set<String> names = Collections.emptySet();
	private final Set<String> unseen = new HashSet<>();

	public void onTold(final RecipesPayload recipes) {
		this.isLimited = recipes.isLimited();
		this.isTold = true;
		Set<String> known = new LinkedHashSet<>(recipes.isWhole() ? Collections.emptySet() : this.names);
		known.addAll(recipes.names());
		this.names = known;
		if (recipes.isWhole()) {
			this.unseen.clear();
		}
		this.unseen.addAll(recipes.unseen());
		if (isOn() && VersionRules.client(Features.RECIPE_BOOK) == GameVersion.V26_4_1) {
			for (String name : recipes.news()) {
				IRecipe recipe = Unlocks.get().recipe(name);
				if (recipe != null) {
					ClientProxy.toasts().addRecipe(recipe.getRecipeOutput());
				}
			}
		}
	}

	public void reset() {
		this.isLimited = false;
		this.isTold = false;
		this.names = Collections.emptySet();
		this.unseen.clear();
	}

	private static boolean isOn() {
		return VersionRules.client(Features.NEW_RECIPES) == GameVersion.V26_4_1;
	}

	public boolean isLimited() {
		return this.isLimited;
	}

	/** Whether the player knows {@code recipe}, or does not have to, to make it. */
	public boolean allows(final IRecipe recipe) {
		return !this.isLimited || this.isKnown(recipe);
	}

	/** Whether the recipe book has {@code recipe}: all of them, unless it is to start empty and the server tells what is new. */
	boolean lists(final IRecipe recipe) {
		return !this.isLimited && !(this.isTold && isOn()) || this.isKnown(recipe);
	}

	private boolean isKnown(final IRecipe recipe) {
		String name = Unlocks.get().name(recipe);
		return name == null || this.names.contains(name);
	}

	/** Whether the book should point {@code recipe} out. */
	boolean isNew(final IRecipe recipe) {
		return isOn() && !this.unseen.isEmpty() && this.unseen.contains(Unlocks.get().name(recipe));
	}

	/** The book has pointed these out, which it does only once. */
	void onSeen(final Collection<IRecipe> recipes) {
		Set<String> seen = new LinkedHashSet<>();
		for (IRecipe recipe : recipes) {
			String name = Unlocks.get().name(recipe);
			if (this.unseen.remove(name)) {
				seen.add(name);
			}
		}
		if (!seen.isEmpty()) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			new SeenRecipesPayload(seen).write(buffer);
			Minecraft.getMinecraft().getNetHandler().addToSendQueue(new C17PacketCustomPayload(SeenRecipesPayload.CHANNEL, buffer));
		}
	}

	/** Changes whenever {@link #lists} may answer something else. */
	Object state() {
		return this.names;
	}
}
