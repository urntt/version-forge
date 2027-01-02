package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.close;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.closeFilled;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.expect;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.give;
import static com.urntt.version.gametest.VersionRecipeBookGameTest.openTable;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.toast.RecipeToast;
import com.urntt.version.client.toast.Toast;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.recipe.KnownRecipes;
import com.urntt.version.recipe.Unlocks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import org.lwjgl.input.Keyboard;

/** Tests {@link Features#RECIPE_COMMAND} and {@link Features#NEW_RECIPES}. */
final class VersionNewRecipesGameTest implements ClientGameTest {
	/** What is left of a message next to its items and its frame. */
	private static final int TEXT_WIDTH = 125;
	private static final int GROUND = 4;
	private static final int ANSWER_TICKS = 5;
	private static final long HALF_WAY = 375L;
	private static final String FROM_STICKS = ", wooden_axe, wooden_hoe, wooden_pickaxe, wooden_shovel, wooden_sword";

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.place(VersionRecipeBookGameTest.TABLE, Blocks.crafting_table.getDefaultState());
		course.stand(0.5, GROUND, 0.5, 0.0F);
		Settings.choose(context, Features.RECIPE_BOOK, GameVersion.V26_4_1);
		Settings.configure(context, config -> config.setRecipeBook(true, false));
		checkCommand(context);
		checkMessage(context);
		checkTaken(context);
		checkBook(context);
		checkOtherVersions(context);
		checkSaving(context);
		context.leaveWorld();
	}

	// The command

	private static void answer(final ClientGameTestContext context, final String command, final String expected) {
		String answer = context.computeOnServer(server -> new TestSender(world(server), BlockPos.ORIGIN, 4).use(server, command));
		LOGGER.info("/{}: {}", command, answer);
		check(answer.equals(expected), "/" + command + " should answer \"" + expected + "\", but answers \"" + answer + "\"");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
	}

	private static void checkCommand(final ClientGameTestContext context) {
		answer(context, "recipe", "0 Unknown command. Try /help for a list of commands");
		Settings.choose(context, Features.RECIPE_COMMAND, GameVersion.V26_4_1);
		String name = context.computeOnClient(client -> client.thePlayer.getName());
		int all = Unlocks.get().allNames().size();
		answer(context, "recipe give @a chest", "1 Taught " + name + " 1 recipe(s)");
		answer(context, "recipe give " + name + " minecraft:chest", "0 They already know all of that");
		answer(context, "recipe give @a minecraft:planks@1", "1 Taught " + name + " 1 recipe(s)");
		checkKnown(context, "chest, crafting_table, planks@1");
		answer(context, "recipe take @a chest", "1 Made " + name + " forget 1 recipe(s)");
		answer(context, "recipe take @a chest", "0 They know none of that");
		checkKnown(context, "crafting_table, planks@1");
		answer(context, "recipe give @a *", "1 Taught " + name + " " + (all - 2) + " recipe(s)");
		answer(context, "recipe take @a *", "1 Made " + name + " forget " + all + " recipe(s)");
		checkKnown(context, "");
		check(answerOf(context, "recipe give @a nothing").startsWith("0 There is no recipe named nothing"), "a wrong name should be refused");
		check(answerOf(context, "recipe give @e[type=Item] chest").startsWith("0 "), "only players should learn recipes");
		check(answerOf(context, "recipe give @a").startsWith("0 "), "the recipe should be needed");
		check(answerOf(context, "recipe give @a chest chest").startsWith("0 "), "nothing should follow the recipe");
		checkKnown(context, "");
		context.runOnServer(server -> {
			check(new TestSender(world(server), BlockPos.ORIGIN, 1).use(server, "recipe give @a chest").startsWith("0 "),
					"only operators should teach recipes");
			checkCompletion(server, "recipe ", "[give, take]");
			checkCompletion(server, "recipe give @a stone_p", "[stone_pickaxe, stone_pressure_plate]");
			checkCompletion(server, "recipe give @a *", "[*]");
		});
		checkKnown(context, "");
	}

	private static String answerOf(final ClientGameTestContext context, final String command) {
		String answer = context.computeOnServer(server -> new TestSender(world(server), BlockPos.ORIGIN, 4).use(server, command));
		LOGGER.info("/{}: {}", command, answer);
		return answer;
	}

	private static void checkCompletion(final MinecraftServer server, final String typed, final String expected) {
		String options = server.getCommandManager().getTabCompletionOptions(new TestSender(world(server), BlockPos.ORIGIN, 4), typed, BlockPos.ORIGIN).toString();
		check(options.equals(expected), "\"" + typed + "\" should be completed with " + expected + ", not with " + options);
	}

	private static void checkKnown(final ClientGameTestContext context, final String names) {
		String known = context.computeOnServer(server -> String.join(", ", names(server, "names")));
		check(known.equals(names), "the player should know " + names + ", but knows " + known);
	}

	private static Collection<String> names(final MinecraftServer server, final String field) {
		Collection<String> names = new TreeSet<>();
		((Collection<?>) Internals.get(KnownRecipes.of(player(server)), KnownRecipes.class, field)).forEach(name -> names.add((String) name));
		return names;
	}

	// The message

	private static String toasts(final Minecraft client) {
		List<String> texts = new ArrayList<>();
		for (Toast toast : ClientProxy.toasts().visible()) {
			texts.add(((RecipeToast) toast).results().stream().map(VersionRecipeBookGameTest::describe).collect(Collectors.joining(" + ")));
		}
		return texts.toString();
	}

	private static String toast(final Minecraft client) {
		return Stream.concat(DrawnTexts.of(() -> ClientProxy.toasts().draw(client)).stream()
						.map(text -> String.format("%s %.0f %.0f %06x", text.text, text.x, text.y, text.color & 0xFFFFFF)),
				DrawnItems.of(() -> ClientProxy.toasts().draw(client)).stream().map(item -> {
					Vec3 middle = ModelView.transform(item.place, 0.0, 0.0, 0.0);
					return String.format("%s %d %d %.1f", VersionRecipeBookGameTest.describe(item.stack), Math.round(middle.xCoord),
							Math.round(middle.yCoord), size(item));
				})).collect(Collectors.joining(", "));
	}

	/** How far something at the top of a model is from its middle on the screen. */
	private static double size(final DrawnItems.DrawnItem item) {
		Vec3 middle = ModelView.transform(item.place, 0.0, 0.0, 0.0);
		return middle.distanceTo(ModelView.transform(item.place, 0.0, 1.0, 0.0));
	}

	private static void checkMessage(final ClientGameTestContext context) {
		expect(context, "[]", VersionNewRecipesGameTest::toasts, "1.8.9 should tell of no recipes");
		Settings.choose(context, Features.NEW_RECIPES, GameVersion.V26_4_1);
		PlayedSounds.take(context);
		context.runCommand("recipe give @a crafting_table");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		expect(context, "[]", VersionNewRecipesGameTest::toasts, "the recipe that everyone knows should be no news");
		give(context, new ItemStack(Items.stone_pickaxe));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		// What a stone pickaxe teaches again was taken by the command.
		checkKnown(context, "crafting_table");
		context.runOnServer(server -> ((Collection<?>) Internals.get(KnownRecipes.of(player(server)), KnownRecipes.class, "taken")).clear());
		give(context);
		give(context, new ItemStack(Items.stone_pickaxe));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		context.waitForFrames(2);
		String learned = context.computeOnServer(server -> names(server, "names").stream().filter(name -> !name.equals("crafting_table"))
				.collect(Collectors.joining(", ")));
		LOGGER.info("New recipes: a stone pickaxe teaches {}", learned);
		check(learned.equals("torch"), "a stone pickaxe should teach how to make torches, not " + learned);
		expect(context, "[4 torch]", VersionNewRecipesGameTest::toasts, "the player should be told what is new");
		check(PlayedSounds.takeNames(context, "ui.toast.").equals("in"), "the message should be heard");
		for (String text : new String[] {"toast.version.recipes", "toast.version.recipes.where"}) {
			int width = context.computeOnClient(client -> client.fontRendererObj.getStringWidth(I18n.format(text)));
			check(width <= TEXT_WIDTH, "\"" + text + "\" should have room in the message, but is " + width + " wide");
		}
		context.waitFor("the whole message", client -> toast(client).contains(" 283 16"));
		String message = context.computeOnClient(VersionNewRecipesGameTest::toast);
		LOGGER.info("New recipes: the message is {}", message);
		check(message.matches("New recipes learned! 30 7 500050, See your recipe book 30 18 000000, 1 crafting_table 274 7 .*, 4 torch 283 16 .*"),
				"the message should have its texts and items in their places, but is " + message);
		context.tryTakeScreenshot("version-new-recipes-toast");
		context.runCommand("recipe give @a ladder");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		expect(context, "[4 torch + 3 ladder]", VersionNewRecipesGameTest::toasts, "one message should tell of everything new");
		context.waitFor("the other item", client -> toast(client).contains("3 ladder 283 16"));
		context.waitFor("the end of the message", client -> ClientProxy.toasts().visible().isEmpty());
		check(PlayedSounds.takeNames(context, "ui.toast.").equals("out"), "its end should be heard");
	}

	/** A recipe that a command took comes back when the player makes it. */
	private static void checkTaken(final ClientGameTestContext context) {
		context.runCommand("recipe take @a torch");
		openTable(context);
		expect(context, "[crafting_table, ladder]", client -> sorted(VersionRecipeBookGameTest.page(client)), "the book should only have what is known");
		give(context, new ItemStack(Items.stick, 8), new ItemStack(Items.coal, 8), new ItemStack(Items.stone_pickaxe));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		// Without torches, which the pickaxe taught before.
		checkKnown(context, "coal_block, crafting_table, ladder" + FROM_STICKS);
		context.runOnClient(client -> {
			int window = client.thePlayer.openContainer.windowId;
			List<Slot> slots = client.thePlayer.openContainer.inventorySlots;
			for (int[] move : new int[][] {{slots.size() - 9, 5}, {slots.size() - 8, 2}}) {
				client.playerController.windowClick(window, move[0], 0, 0, client.thePlayer);
				client.playerController.windowClick(window, move[1], 1, 0, client.thePlayer);
				client.playerController.windowClick(window, move[0], 0, 0, client.thePlayer);
			}
		});
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, 0, 0, 0, client.thePlayer));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		checkKnown(context, "coal_block, crafting_table, ladder, torch" + FROM_STICKS);
		closeFilled(context);
	}

	private static String sorted(final String page) {
		return Stream.of(page.substring(1, page.length() - 1).split(", ")).sorted().collect(Collectors.toList()).toString();
	}

	// The book

	/** Puts what grows and shrinks half way between both, and lists what is not as large as usual, with its size. */
	private static String growing(final Minecraft client) {
		Object book = book(client);
		@SuppressWarnings("unchecked")
		Map<Object, Long> growing = (Map<Object, Long>) Internals.get(book, book.getClass(), "growing");
		growing.replaceAll((part, start) -> Minecraft.getSystemTime() - HALF_WAY);
		return sizes(client);
	}

	private static String sizes(final Minecraft client) {
		return VersionRecipeBookGameTest.bookItems(client).stream().filter(item -> Math.abs(size(item) / usual(item) - 1.0) > 0.01)
				.map(item -> String.format("%s %.2f", VersionRecipeBookGameTest.describe(item.stack), size(item) / usual(item))).collect(Collectors.joining(", "));
	}

	/** The size of the same item in a slot. */
	private static double usual(final DrawnItems.DrawnItem item) {
		Minecraft client = Minecraft.getMinecraft();
		return size(DrawnItems.of(() -> client.getRenderItem().renderItemAndEffectIntoGUI(item.stack, 0, 0)).get(0));
	}

	private static Object book(final Minecraft client) {
		return VersionRecipeBookGameTest.book(client);
	}

	private static void expectUnseen(final ClientGameTestContext context, final String names) {
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		String unseen = context.computeOnServer(server -> String.join(", ", names(server, "unseen")));
		check(unseen.equals(names), "the book should not have shown " + names + ", but these are not seen: " + unseen);
	}

	private static void checkBook(final ClientGameTestContext context) {
		// The book has shown the other ones when they came.
		expectUnseen(context, "");
		context.runCommand("recipe give @a stone_pickaxe");
		context.runCommand("recipe give @a bread");
		expectUnseen(context, "bread, stone_pickaxe");
		openTable(context);
		String growing = context.computeOnClient(VersionNewRecipesGameTest::growing);
		LOGGER.info("New recipes: the book points out {}", growing);
		check(growing.matches(".*1 bread 1\\.10.*") && growing.matches(".*1 stone_pickaxe 1\\.10.*"), "new recipes should grow, but these do: " + growing);
		check(!growing.contains("torch") && !growing.contains("ladder") && !growing.contains("crafting_table"),
				"only new recipes should grow, but these do: " + growing);
		// The tabs of tools and weapons and of everything else, but not the first one, which has all recipes.
		check(growing.startsWith("1 iron_axe 1.10, 1 golden_sword 1.10, 1 lava_bucket 1.10, 1 apple 1.10, "),
				"the tabs with new recipes should grow, but these do: " + growing);
		context.tryTakeScreenshot("version-new-recipes-book");
		context.runOnClient(client -> {
			Object book = book(client);
			((Map<?, Long>) Internals.get(book, book.getClass(), "growing")).replaceAll((part, start) -> Minecraft.getSystemTime() - 2 * HALF_WAY);
			check(sizes(client).isEmpty(), "everything should have its size again after 750 milliseconds, but not " + sizes(client));
		});
		expectUnseen(context, "");
		close(context);
		openTable(context);
		expect(context, "", VersionNewRecipesGameTest::growing, "recipes should only be pointed out once");
		// An open book points out what comes.
		context.runCommand("recipe give @a bow");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		String fresh = context.computeOnClient(VersionNewRecipesGameTest::growing);
		check(fresh.contains("1 bow 1.10") && !fresh.contains("bread"), "the open book should point out the bow, but points out " + fresh);
		close(context);
		// Closed, it shows nothing.
		Settings.configure(context, config -> config.setRecipeBook(false, false));
		openTable(context);
		context.runCommand("recipe give @a boat");
		expectUnseen(context, "boat");
		close(context);
		Settings.configure(context, config -> config.setRecipeBook(true, false));
		// Recipes of another page stay new.
		context.runCommand("recipe give @a *");
		openTable(context);
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "the book should have all recipes now");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		int left = context.computeOnServer(server -> names(server, "unseen").size());
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		context.waitTicks(2);
		check(left > 50 && left < Unlocks.get().allNames().size() - 20, "the first page should have been seen and no other one, but " + left + " are left");
		openTable(context);
		VersionRecipeBookGameTest.turnPage(context);
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		int after = context.computeOnServer(server -> names(server, "unseen").size());
		LOGGER.info("New recipes: {} are left after the first page, {} after the second", left, after);
		check(after <= left - 20, "the second page should have been seen, too, but " + after + " of " + left + " are left");
		check(!context.computeOnClient(VersionNewRecipesGameTest::growing).isEmpty(), "the second page should point out its recipes");
		close(context);
	}

	/** Without the feature, or with a server without the mod, the book has everything. */
	private static void checkOtherVersions(final ClientGameTestContext context) {
		context.runCommand("recipe take @a *");
		context.runCommand("recipe give @a chest");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		openTable(context);
		expect(context, "[chest]", VersionRecipeBookGameTest::page, "the book should only have the chest");
		context.runOnClient(client -> ClientProxy.ownRecipes().reset());
		context.waitTicks(2);
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "the book should have everything where the server tells nothing");
		close(context);
		context.runCommand("recipe take @a chest");
		context.runCommand("recipe give @a chest");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		openTable(context);
		expect(context, "[chest]", VersionRecipeBookGameTest::page, "the book should only have the chest again");
		close(context);
		context.waitFor("the end of the message", client -> ClientProxy.toasts().visible().isEmpty());
		Settings.choose(context, Features.NEW_RECIPES, GameVersion.V1_8_9);
		context.runCommand("recipe give @a boat");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		context.waitForFrames(2);
		expect(context, "[]", VersionNewRecipesGameTest::toasts, "nothing should tell of new recipes with 1.8.9's version");
		openTable(context);
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "the book should have everything with 1.8.9's version");
		expect(context, "", VersionNewRecipesGameTest::growing, "nothing should be pointed out with 1.8.9's version");
		close(context);
		Settings.choose(context, Features.NEW_RECIPES, GameVersion.V26_4_1);
		// Without the book, there is nowhere to look.
		Settings.choose(context, Features.RECIPE_BOOK, GameVersion.V1_8_9);
		context.runCommand("recipe give @a ladder");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		context.waitForFrames(2);
		expect(context, "[]", VersionNewRecipesGameTest::toasts, "nothing should point to a book that is not there");
		Settings.choose(context, Features.RECIPE_BOOK, GameVersion.V26_4_1);
	}

	private static void checkSaving(final ClientGameTestContext context) {
		context.runCommand("recipe take @a *");
		context.runCommand("recipe give @a chest");
		openTable(context);
		close(context);
		context.runCommand("recipe give @a bread");
		expectUnseen(context, "bread");
		context.reopenWorld();
		checkKnown(context, "bread, chest");
		expectUnseen(context, "bread");
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		context.waitForFrames(2);
		expect(context, "[]", VersionNewRecipesGameTest::toasts, "what the player knew before should be no news");
		GameRuleValues.moveToOrigin(context);
		give(context, new ItemStack(Items.stone_pickaxe));
		GameRuleValues.waitForAnswer(context, ANSWER_TICKS);
		checkKnown(context, "bread, chest");
		openTable(context);
		expect(context, "[bread, chest]", client -> sorted(VersionRecipeBookGameTest.page(client)), "the book should have what the player knew before");
		String growing = context.computeOnClient(VersionNewRecipesGameTest::growing);
		check(growing.contains("1 bread 1.10") && !growing.contains("chest 1.10"), "the book should still point out the bread, but points out " + growing);
		close(context);
	}
}
