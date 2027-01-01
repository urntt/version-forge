package com.urntt.version.recipe;

import com.urntt.version.entity.PersistentData;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.network.RecipesPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.common.util.Constants;

/**
 * The recipes that a player has learned ({@code ServerRecipeBook}). They only matter while
 * {@link NewerGameRule#DO_LIMITED_CRAFTING} is on, but players also learn them before that.
 */
public final class KnownRecipes {
	private static final String DATA = "version:recipes";
	private static final int TEN_STACKS = 10;
	private static final Map<EntityPlayerMP, KnownRecipes> ALL = Collections.synchronizedMap(new WeakHashMap<>());

	private final EntityPlayerMP player;
	private final Set<String> names = new LinkedHashSet<>();
	/** What the client has been told. */
	private boolean wasLimited;
	private int toldCount;
	private boolean isTold;

	private KnownRecipes(final EntityPlayerMP player) {
		this.player = player;
		NBTTagList saved = PersistentData.of(player).getTagList(DATA, Constants.NBT.TAG_STRING);
		for (int i = 0; i < saved.tagCount(); i++) {
			this.names.add(saved.getStringTagAt(i));
		}
		this.learn(Unlocks.get().fromTheStart());
	}

	public static KnownRecipes of(final EntityPlayerMP player) {
		KnownRecipes known = ALL.get(player);
		if (known == null) {
			known = new KnownRecipes(player);
			ALL.put(player, known);
		}
		return known;
	}

	private void learn(final Collection<String> learned) {
		if (this.names.addAll(learned)) {
			NBTTagList saved = new NBTTagList();
			this.names.forEach(name -> saved.appendTag(new NBTTagString(name)));
			PersistentData.of(this.player).setTag(DATA, saved);
		}
	}

	/** Called for every stack that is new in the player's inventory, or not as it was. */
	public void onItem(final ItemStack stack) {
		if (stack != null) {
			this.learn(Unlocks.get().with(stack));
		}
		int stacks = 0;
		for (ItemStack[] part : new ItemStack[][] {this.player.inventory.mainInventory, this.player.inventory.armorInventory}) {
			for (ItemStack owned : part) {
				stacks += owned == null ? 0 : 1;
			}
		}
		if (stacks >= TEN_STACKS) {
			this.learn(Unlocks.get().withTenStacks());
		}
	}

	void onCrafted(final IRecipe recipe) {
		this.learn(Collections.singleton(Unlocks.get().name(recipe)));
	}

	void tick() {
		if (this.player.isInWater()) {
			this.learn(Unlocks.get().inWater());
		}
		boolean isLimited = isLimited(this.player);
		if ((!this.isTold || isLimited != this.wasLimited || isLimited && this.names.size() != this.toldCount)
				&& VersionNetworking.sendRecipes(this.player, new RecipesPayload(isLimited, isLimited ? this.names : Collections.emptySet()))) {
			this.isTold = true;
			this.wasLimited = isLimited;
			this.toldCount = this.names.size();
		}
	}

	static boolean isLimited(final EntityPlayerMP player) {
		return NewerGameRule.DO_LIMITED_CRAFTING.isOn(player.worldObj);
	}

	boolean contains(final IRecipe recipe) {
		return this.names.contains(Unlocks.get().name(recipe));
	}
}
