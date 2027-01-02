package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.close;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.closeFilled;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.expect;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.give;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.openTable;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.recipe.KnownRecipes;
import com.urntt.version.recipe.Unlocks;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;

/** Tests what {@link NewerGameRule#DO_LIMITED_CRAFTING} lets players make, and how they learn recipes. */
final class VersionLimitedCraftingGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos POOL = new BlockPos(6, GROUND - 1, 6);
	private static final int GRID = 1;
	private static final int ANSWER_TICKS = 5;

	@Override
	public void run(final ClientGameTestContext context) {
		checkList(context);
		context.createWorld();
		Course course = new Course(context);
		course.place(VersionRecipeBookGameTest.TABLE, Blocks.crafting_table.getDefaultState());
		course.fill(POOL, POOL, Blocks.water.getDefaultState());
		course.stand(0.5, GROUND, 0.5, 0.0F);
		Settings.choose(context, Features.RECIPE_BOOK, GameVersion.V26_4_1);
		checkLearned(context, "a new player", "crafting_table");
		checkWithoutRule(context);
		GameRuleValues.set(context, NewerGameRule.DO_LIMITED_CRAFTING, true);
		checkItems(context);
		checkSpecial(context);
		checkCrafted(context);
		checkPlaces(context, course);
		checkSaving(context);
		context.leaveWorld();
		context.waitFor("the client to forget the rule of the server it left", client -> !ClientProxy.ownRecipes().isLimited());
	}

	/** Every recipe can be learned, and the list names no others. */
	private static void checkList(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Unlocks unlocks = Unlocks.get();
			Set<String> names = new TreeSet<>();
			int special = 0;
			for (IRecipe recipe : CraftingManager.getInstance().getRecipeList()) {
				String name = unlocks.name(recipe);
				if (name == null) {
					special++;
				} else {
					// 1.8.9 has one with coal and one with charcoal.
					check(names.add(name) || name.equals("torch") || name.equals("fire_charge"), "two recipes have the name " + name);
				}
			}
			Set<String> learned = new TreeSet<>();
			for (String field : new String[] {"fromTheStart", "inWater", "withTenStacks"}) {
				((Collection<?>) Internals.get(unlocks, Unlocks.class, field)).forEach(name -> learned.add((String) name));
			}
			((Map<?, ?>) Internals.get(unlocks, Unlocks.class, "byItem")).values().forEach(kinds -> ((Map<?, ?>) kinds).values()
					.forEach(found -> ((Collection<?>) found).forEach(name -> learned.add((String) name))));
			LOGGER.info("Recipes: {} can be learned, {} need not be", learned.size(), special);
			check(learned.equals(names), "every recipe should be learned in some way, but " + difference(names, learned) + " are not, and "
					+ difference(learned, names) + " are no recipes");
			// Fireworks, dyed armor, copied books, maps and banners, tipped arrows, and the like.
			check(special > 5 && special < 20, special + " recipes need not be learned");
		});
	}

	private static Set<String> difference(final Set<String> one, final Set<String> other) {
		Set<String> difference = new TreeSet<>(one);
		difference.removeAll(other);
		return difference;
	}

	private static Set<String> known(final MinecraftServer server) {
		Set<String> known = new HashSet<>();
		((Collection<?>) Internals.get(KnownRecipes.of(player(server)), KnownRecipes.class, "names")).forEach(name -> known.add((String) name));
		return known;
	}

	private static void checkLearned(final ClientGameTestContext context, final String when, final String... names) {
		Set<String> known = context.computeOnServer(VersionLimitedCraftingGameTest::known);
		LOGGER.info("Recipes: {} knows {}", when, new TreeSet<>(known));
		check(known.equals(new HashSet<>(Arrays.asList(names))), when + " should know " + Arrays.toString(names) + ", but knows " + known);
	}

	/** Puts one item each of the inventory's first stacks into these slots of the grid, with clicks. */
	private static void fill(final ClientGameTestContext context, final int... cells) {
		context.runOnClient(client -> {
			int window = client.thePlayer.openContainer.windowId;
			int firstStack = client.thePlayer.openContainer.inventorySlots.size() - 9;
			for (int i = 0; i < cells.length; i++) {
				if (cells[i] >= 0) {
					client.playerController.windowClick(window, firstStack + i, 0, 0, client.thePlayer);
					client.playerController.windowClick(window, GRID + cells[i], 1, 0, client.thePlayer);
					client.playerController.windowClick(window, firstStack + i, 0, 0, client.thePlayer);
				}
			}
		});
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
	}

	/** Checks what comes out of the grid, on both sides. */
	private static void checkResult(final ClientGameTestContext context, final String expected, final String message) {
		String onServer = context.computeOnServer(server -> VersionRecipeBookGameTest.describe(player(server).openContainer.getSlot(0).getStack()));
		String onClient = context.computeOnClient(client -> VersionRecipeBookGameTest.describe(client.thePlayer.openContainer.getSlot(0).getStack()));
		String grid = context.computeOnServer(server -> grid(player(server))) + " and " + context.computeOnClient(client -> grid(client.thePlayer));
		LOGGER.info("Recipes: {}: {}, and {} on the client, out of {}", message, onServer, onClient, grid);
		check(onServer.equals(expected), message + ", but the server has " + onServer + " instead of " + expected);
		check(onClient.equals(expected), message + ", but the client has " + onClient + " instead of " + expected);
	}

	private static String grid(final EntityPlayer player) {
		return player.openContainer.inventorySlots.subList(0, GRID + 9).stream().map(slot -> VersionRecipeBookGameTest.describe(slot.getStack()))
				.collect(Collectors.joining(", "));
	}

	private static void checkWithoutRule(final ClientGameTestContext context) {
		Settings.configure(context, config -> config.setRecipeBook(true, false));
		openTable(context);
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "the book should have all recipes without the rule");
		give(context, new ItemStack(Blocks.planks, 64, 1));
		for (int cell : new int[] {0, 1, 2, 3, 5, 6, 7, 8}) {
			fill(context, cell);
		}
		checkResult(context, "1 chest", "everyone should make everything without the rule");
		closeFilled(context);
	}

	private static void checkItems(final ClientGameTestContext context) {
		give(context, new ItemStack(Items.stick, 8), new ItemStack(Items.coal, 8));
		openTable(context);
		check(!context.computeOnServer(server -> known(server).contains("torch")), "sticks and coal should not teach how to make torches");
		fill(context, 4, 1);
		checkResult(context, "-", "nobody should make what they do not know");
		String page = context.computeOnClient(VersionRecipeBookGameTest::page);
		check(page.contains("crafting_table") && page.contains("ladder") && !page.contains("torch") && !page.contains("compass"),
				"the book should only have known recipes, but has " + page);
		checkOtherClients(context);
		// 26.4.1 teaches it with a stone pickaxe. The result only comes when something is put into an empty slot of the grid.
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(4, new ItemStack(Items.stone_pickaxe)));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		check(context.computeOnServer(server -> known(server).contains("torch")), "a stone pickaxe should teach how to make torches");
		expect(context, "true", client -> "" + VersionRecipeBookGameTest.page(client).contains("torch"), "the open book should show what is new");
		context.runOnClient(VersionLimitedCraftingGameTest::putBack);
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		checkResult(context, "4 torch", "players should make what they know");
		closeFilled(context);
	}

	/** Takes the coal out of the grid and puts it back. */
	private static void putBack(final Minecraft client) {
		for (int click = 0; click < 2; click++) {
			client.playerController.windowClick(client.thePlayer.openContainer.windowId, GRID + 1, 0, 0, client.thePlayer);
		}
	}

	/** A client without the mod finds results itself. The server takes them back. */
	private static void checkOtherClients(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			ClientProxy.ownRecipes().reset();
			putBack(client);
			String found = VersionRecipeBookGameTest.describe(client.thePlayer.openContainer.getSlot(0).getStack());
			check(found.equals("4 torch"), "a client without the mod should find the result, but found " + found);
		});
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		checkResult(context, "-", "the server should take back what the player does not know");
	}

	private static void forget(final MinecraftServer server, final String name) {
		((Collection<?>) Internals.get(KnownRecipes.of(player(server)), KnownRecipes.class, "names")).remove(name);
	}

	/** Recipes that depend on what is put in, and repairs. */
	private static void checkSpecial(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Items.wooden_sword, 1, 50), new ItemStack(Items.wooden_sword, 1, 50));
		fill(context, 0, 1);
		checkResult(context, "1 wooden_sword", "everyone should repair");
		closeFilled(context);
		openTable(context);
		give(context, new ItemStack(Items.paper), new ItemStack(Items.gunpowder));
		fill(context, 0, 1);
		checkResult(context, "1 fireworks+", "everyone should make fireworks");
		closeFilled(context);
	}

	private static void checkCrafted(final ClientGameTestContext context) {
		check(!context.computeOnServer(server -> known(server).contains("chest")), "a few stacks should not teach how to make chests");
		GameRuleValues.set(context, NewerGameRule.DO_LIMITED_CRAFTING, false);
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		openTable(context);
		give(context, new ItemStack(Blocks.planks, 64));
		for (int cell : new int[] {0, 1, 2, 3, 5, 6, 7, 8}) {
			fill(context, cell);
		}
		checkResult(context, "1 chest", "the rule should be off again");
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, 0, 0, 0, client.thePlayer));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		check(context.computeOnServer(server -> known(server).contains("chest")), "who made a chest should know how");
		closeFilled(context);
		GameRuleValues.set(context, NewerGameRule.DO_LIMITED_CRAFTING, true);
	}

	private static void checkPlaces(final ClientGameTestContext context, final Course course) {
		check(!context.computeOnServer(server -> known(server).contains("boat")), "only water should teach how to make boats");
		course.put(POOL.getX() + 0.5, POOL.getY(), POOL.getZ() + 0.5, 0.0F);
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		check(context.computeOnServer(server -> known(server).contains("boat")), "water should teach how to make boats");
		course.stand(0.5, GROUND, 0.5, 0.0F);

		context.runOnServer(server -> forget(server, "chest"));
		give(context, stacks(9));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		check(!context.computeOnServer(server -> known(server).contains("chest")), "nine stacks should not teach how to make chests");
		give(context, stacks(10));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		check(context.computeOnServer(server -> known(server).contains("chest")), "ten stacks should teach how to make chests");
	}

	private static ItemStack[] stacks(final int count) {
		ItemStack[] stacks = new ItemStack[count];
		for (int i = 0; i < count; i++) {
			stacks[i] = new ItemStack(Blocks.dirt, i + 1);
		}
		return stacks;
	}

	/** What a player has learned stays with them when they die, and when they leave. */
	private static void checkSaving(final ClientGameTestContext context) {
		Set<String> before = context.computeOnServer(VersionLimitedCraftingGameTest::known);
		check(before.contains("torch") && before.contains("boat") && before.contains("chest"), "the player should know more by now");
		context.runCommand("gamerule " + NewerGameRule.DO_IMMEDIATE_RESPAWN.id() + " true");
		context.runOnServer(server -> player(server).attackEntityFrom(DamageSource.outOfWorld, 1000.0F));
		GameRuleValues.waitForServer(context, 20);
		context.waitFor("the player to respawn", client -> client.thePlayer != null && client.thePlayer.getHealth() > 0.0F);
		Set<String> after = context.computeOnServer(VersionLimitedCraftingGameTest::known);
		check(after.equals(before), "who dies should still know " + before + ", but knows " + after);
		context.reopenWorld();
		after = context.computeOnServer(VersionLimitedCraftingGameTest::known);
		LOGGER.info("Recipes: {} are still known after a restart", after.size());
		check(after.equals(before), "who returns should still know " + before + ", but knows " + after);
		context.waitFor("the client to be told", client -> ClientProxy.ownRecipes().isLimited());
		// Players appear some blocks away from the spawn, and a table closes for those who are too far from it.
		GameRuleValues.moveToOrigin(context);
		openTable(context);
		expect(context, "true false", client -> VersionRecipeBookGameTest.page(client).contains("torch") + " "
				+ VersionRecipeBookGameTest.page(client).contains("compass"), "the book should have what the player knew before");
		close(context);
	}
}
