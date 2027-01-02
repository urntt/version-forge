package com.urntt.version.recipe;

import com.urntt.version.entity.PersistentData;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.network.RecipesPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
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
 * The recipes that a player has learned ({@code ServerRecipeBook}). What they can make only depends on them while
 * {@link NewerGameRule#DO_LIMITED_CRAFTING} is on, but players also learn them before that.
 */
public final class KnownRecipes {
	private static final String NAMES = "version:recipes";
	private static final String UNSEEN = "version:unseen_recipes";
	private static final String TAKEN = "version:taken_recipes";
	private static final int TEN_STACKS = 10;
	private static final Map<EntityPlayerMP, KnownRecipes> ALL = Collections.synchronizedMap(new WeakHashMap<>());

	private final EntityPlayerMP player;
	private final Set<String> names;
	/** Those that the recipe book has not shown yet. */
	private final Set<String> unseen;
	/**
	 * Those that a command took. 26.4.1 teaches recipes with hidden advancements, which are made by then, so that the items
	 * do not teach them again.
	 */
	private final Set<String> taken;
	/** What the client has yet to be told of, besides the rest. */
	private final Set<String> news = new LinkedHashSet<>();
	private boolean wasLimited;
	private boolean isTold;

	private KnownRecipes(final EntityPlayerMP player) {
		this.player = player;
		this.names = this.load(NAMES);
		this.unseen = this.load(UNSEEN);
		this.taken = this.load(TAKEN);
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

	private Set<String> load(final String part) {
		Set<String> loaded = new LinkedHashSet<>();
		NBTTagList saved = PersistentData.of(this.player).getTagList(part, Constants.NBT.TAG_STRING);
		for (int i = 0; i < saved.tagCount(); i++) {
			loaded.add(saved.getStringTagAt(i));
		}
		return loaded;
	}

	private void save(final String part, final Set<String> names) {
		NBTTagList saved = new NBTTagList();
		names.forEach(name -> saved.appendTag(new NBTTagString(name)));
		PersistentData.of(this.player).setTag(part, saved);
	}

	private void saveAll() {
		this.save(NAMES, this.names);
		this.save(UNSEEN, this.unseen);
		this.save(TAKEN, this.taken);
	}

	/** What the player finds out from items and places. */
	private void learn(final Collection<String> learned) {
		List<String> free = new ArrayList<>(learned);
		free.removeAll(this.taken);
		this.give(free);
	}

	/** Teaches recipes, and returns how many of them the player did not know. */
	public int give(final Collection<String> given) {
		int count = 0;
		for (String name : given) {
			if (this.names.add(name)) {
				this.unseen.add(name);
				this.news.add(name);
				this.taken.remove(name);
				count++;
			}
		}
		if (count > 0) {
			this.saveAll();
		}
		return count;
	}

	/** Makes the player forget recipes, and returns how many of them they knew. */
	public int take(final Collection<String> forgotten) {
		int count = 0;
		for (String name : forgotten) {
			if (this.names.remove(name)) {
				this.unseen.remove(name);
				this.news.remove(name);
				this.taken.add(name);
				count++;
			}
		}
		if (count > 0) {
			this.isTold = false;
			this.saveAll();
		}
		return count;
	}

	/** The player has seen these in the recipe book. */
	public void onSeen(final Collection<String> seen) {
		if (this.unseen.removeAll(seen)) {
			this.save(UNSEEN, this.unseen);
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
		this.give(Collections.singleton(Unlocks.get().name(recipe)));
	}

	void tick() {
		if (this.player.isInWater()) {
			this.learn(Unlocks.get().inWater());
		}
		boolean isLimited = isLimited(this.player);
		if (!VersionNetworking.takesRecipes(this.player)) {
			return;
		}
		if (!this.isTold || isLimited != this.wasLimited) {
			Set<String> older = new LinkedHashSet<>(this.names);
			older.removeAll(this.news);
			this.tell(isLimited, true, older, Collections.emptySet());
			this.isTold = true;
			this.wasLimited = isLimited;
		}
		if (!this.news.isEmpty()) {
			Set<String> announced = new LinkedHashSet<>(this.news);
			announced.removeIf(name -> !Unlocks.get().isNews(name));
			this.tell(isLimited, false, this.news, announced);
			this.news.clear();
		}
	}

	private void tell(final boolean isLimited, final boolean isWhole, final Set<String> told, final Set<String> announced) {
		VersionNetworking.sendRecipes(this.player, new RecipesPayload(isLimited, isWhole, told, this.unseen, announced));
	}

	static boolean isLimited(final EntityPlayerMP player) {
		return NewerGameRule.DO_LIMITED_CRAFTING.isOn(player.worldObj);
	}

	boolean contains(final IRecipe recipe) {
		return this.names.contains(Unlocks.get().name(recipe));
	}
}
