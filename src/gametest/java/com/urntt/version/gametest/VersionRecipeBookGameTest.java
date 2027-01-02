package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.screen.ScreenParts;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnItems.DrawnItem;
import com.urntt.version.gametest.DrawnVertices.Vertex;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.StringUtils;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.input.Keyboard;

/** Tests the book with the recipes next to the inventory and the crafting table. */
final class VersionRecipeBookGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	static final BlockPos TABLE = new BlockPos(1, GROUND, 1);
	/** Where 26.4.1 has the book and the window next to it on a screen of 427 by 240. */
	private static final int BOOK_X = 54;
	private static final int BOOK_Y = 37;
	private static final int WINDOW_X = 202;
	private static final int WINDOW_Y = 37;
	private static final int MIDDLE_X = 125;
	private static final int WINDOW_WIDTH = 176;
	private static final int WINDOW_HEIGHT = 166;
	/** Where 26.4.1 has the button, from the corner of the window on. */
	private static final int INVENTORY_BUTTON_X = 104;
	private static final int INVENTORY_BUTTON_Y = 61;
	private static final int TABLE_BUTTON_X = 5;
	private static final int TABLE_BUTTON_Y = 34;
	private static final int NARROW_WIDTH = 378;
	private static final int HEIGHT = 240;
	private static final int PLACE = 25;
	private static final int COLUMNS = 5;
	private static final int PLACES = 20;
	private static final int TURN = 30;
	private static final int NOTICE_TICKS = 5;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.place(TABLE, Blocks.crafting_table.getDefaultState());
		course.stand(0.5, GROUND, 0.5, 0.0F);
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		Settings.configure(context, config -> config.setRecipeBook(false, false));
		this.checkWithoutBook(context);
		Settings.choose(context, Features.RECIPE_BOOK, GameVersion.V26_4_1);
		this.checkInventory(context);
		this.checkTable(context);
		this.checkPlacing(context);
		this.checkRepeating(context);
		this.checkMissing(context);
		this.checkVariants(context);
		this.checkKeys(context);
		this.checkNarrowScreen(context);
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		context.leaveWorld();
	}

	private void checkWithoutBook(final ClientGameTestContext context) {
		openInventory(context);
		expect(context, "0 " + MIDDLE_X, client -> buttons(client).size() + " " + left(client), "1.8.9 should have no recipe book");
		close(context);
	}

	private void checkInventory(final ClientGameTestContext context) {
		give(context);
		openInventory(context);
		expect(context, "1 " + MIDDLE_X, client -> buttons(client).size() + " " + left(client), "there should be a button in the inventory");
		expect(context, "[]", client -> drawn(client, item -> true), "the book should be closed at first");
		FakeMouse.click(context, MIDDLE_X + INVENTORY_BUTTON_X, WINDOW_Y + INVENTORY_BUTTON_Y);
		expect(context, "" + WINDOW_X, client -> "" + left(client), "the window should make room for the book");
		context.tryTakeScreenshot("version-recipe-book-inventory");
		expect(context, "[compass 31 45, iron_axe 27 72, golden_sword 38 72, brick_block 33 99, lava_bucket 27 126, apple 38 126, redstone 33 153]", client -> drawn(client, VersionRecipeBookGameTest::isTab), "the tabs should be left of the book");
		expect(context, "[flint_and_steel, shears]", VersionRecipeBookGameTest::page, "the tab with tools should list what fits into the inventory",
				() -> clickTab(context, 1));
		context.runOnServer(server -> player(server).addPotionEffect(new PotionEffect(Potion.digSpeed.id, 200)));
		context.waitTicks(NOTICE_TICKS);
		expect(context, "" + WINDOW_X, client -> "" + left(client), "status effects should not move the window");
		context.runOnServer(server -> player(server).clearActivePotions());
		context.waitTicks(NOTICE_TICKS);
		close(context);
		openInventory(context);
		expect(context, "" + WINDOW_X, client -> "" + left(client), "the book should still be open when the inventory is opened again");
		FakeMouse.click(context, WINDOW_X + INVENTORY_BUTTON_X + 19, WINDOW_Y + INVENTORY_BUTTON_Y + 17);
		expect(context, "" + MIDDLE_X, client -> "" + left(client), "the button should close the book");
		FakeMouse.click(context, MIDDLE_X + INVENTORY_BUTTON_X + 19, WINDOW_Y + INVENTORY_BUTTON_Y + 17);
		close(context);
	}

	private void checkTable(final ClientGameTestContext context) {
		openTable(context);
		expect(context, "" + WINDOW_X, client -> "" + left(client), "the book should be open in the crafting table, too");
		context.tryTakeScreenshot("version-recipe-book-table");
		expect(context, "[arrow, bow, clock, compass, diamond_axe, diamond_boots, diamond_chestplate, diamond_helmet, diamond_hoe, "
				+ "diamond_leggings, diamond_pickaxe, diamond_shovel, diamond_sword, fishing_rod, flint_and_steel, golden_axe, golden_boots, "
				+ "golden_chestplate, golden_helmet, golden_hoe]", VersionRecipeBookGameTest::page, "the first page should have the first recipes");
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "all recipes should fill the pages");
		clickBook(context, 11 + 27 + 5, 31 + 106 + 8);
		expect(context, "1/12", VersionRecipeBookGameTest::pageNumber, "there should be no page before the first");
		clickBook(context, 11 + 82 + 5, 31 + 106 + 8);
		clickBook(context, 11 + 82 + 5, 31 + 106 + 8);
		clickBook(context, 11 + 27 + 5, 31 + 106 + 8);
		expect(context, "2/12", VersionRecipeBookGameTest::pageNumber, "the arrows should turn the pages");
		expect(context, "[wooden_button, acacia_door, acacia_fence_gate, wooden_pressure_plate, trapdoor]", client -> firstOnPage(client, 5),
				"a tab should list its own recipes from the first on", () -> clickTab(context, 4));
		expect(context, "1/2", VersionRecipeBookGameTest::pageNumber, "a tab should have its own pages");
		clickTab(context, 0);

		// The search looks at descriptions, and at ids if there is a colon.
		search(context, "GOLDEN S");
		expect(context, "[golden_shovel, golden_sword]", VersionRecipeBookGameTest::page, "the search should find names in any case");
		search(context, ":stick");
		expect(context, "[stick, sticky_piston]", VersionRecipeBookGameTest::page, "the search should find ids");
		search(context, "");

		give(context, new ItemStack(Blocks.planks, 3, 2), new ItemStack(Items.stick, 2));
		clickBook(context, 110 + 5, 12 + 5);
		expect(context, "[wooden_axe, wooden_hoe, wooden_pickaxe, wooden_shovel, wooden_sword, wooden_slab@2, bowl, stick, wooden_button, "
				+ "wooden_pressure_plate]",
				VersionRecipeBookGameTest::page, "the filter should leave only what can be crafted");
		context.tryTakeScreenshot("version-recipe-book-filter");
		give(context, new ItemStack(Items.gold_ingot, 1));
		expect(context, "[gold_nugget]", VersionRecipeBookGameTest::page, "the list should change with the inventory");
		clickBook(context, 110 + 5, 12 + 5);
		close(context);
	}

	/** What is in the grid and the inventory after clicks on recipes. */
	private void checkPlacing(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Items.stick, 40), new ItemStack(Items.iron_ingot, 7), new ItemStack(Items.iron_ingot, 64));
		clickRecipe(context, "iron_pickaxe", false);
		expectGrid(context, "1 iron_ingot, 1 iron_ingot, 1 iron_ingot, -, 1 stick, -, -, 1 stick, -", "38 stick, 4 iron_ingot, 64 iron_ingot");
		clickRecipe(context, "iron_pickaxe", false);
		expectGrid(context, "2 iron_ingot, 2 iron_ingot, 2 iron_ingot, -, 2 stick, -, -, 2 stick, -", "36 stick, 1 iron_ingot, 64 iron_ingot");
		clickRecipe(context, "iron_pickaxe", false);
		expectGrid(context, "3 iron_ingot, 3 iron_ingot, 3 iron_ingot, -, 3 stick, -, -, 3 stick, -", "34 stick, 62 iron_ingot");
		clickRecipe(context, "iron_shovel", false);
		expectGrid(context, "-, 1 iron_ingot, -, -, 1 stick, -, -, 1 stick, -", "38 stick, 63 iron_ingot, 7 iron_ingot");
		clickRecipe(context, "iron_pickaxe", true);
		expectGrid(context, "20 iron_ingot, 20 iron_ingot, 20 iron_ingot, -, 20 stick, -, -, 20 stick, -", "4 iron_ingot, 7 iron_ingot");

		// What the player took is what the recipe makes.
		FakeMouse.click(context, WINDOW_X + 124 + 8, WINDOW_Y + 35 + 8);
		check(context.computeOnServer(server -> describe(player(server).inventory.getItemStack())).equals("1 iron_pickaxe"),
				"the server should craft what the book put there");
		// The full hand is emptied for the clicks, and gets it back.
		clickRecipe(context, "iron_sword", false);
		expectGrid(context, "-, 1 iron_ingot, -, -, 1 iron_ingot, -, -, 1 stick, -", null);
		check(context.computeOnServer(server -> describe(player(server).inventory.getItemStack())).equals("1 iron_pickaxe"),
				"the player should still hold what they held");
		close(context);
		context.runOnServer(server -> world(server).getEntities(EntityItem.class, item -> true).forEach(EntityItem::setDead));

		// Small recipes stand in the middle of the grid. Several kinds can go into one recipe.
		openTable(context);
		give(context, new ItemStack(Blocks.planks, 2, 1), new ItemStack(Blocks.planks, 1, 3), new ItemStack(Blocks.planks, 9, 2));
		clickRecipe(context, "chest", false);
		expectGrid(context, "1 planks@2, 1 planks@2, 1 planks@2, 1 planks@2, -, 1 planks@2, 1 planks@3, 1 planks@1, 1 planks@1", "4 planks@2");
		clickRecipe(context, "crafting_table", false);
		expectGrid(context, "1 planks@2, 1 planks@2, -, 1 planks@2, 1 planks@2, -, -, -, -", "5 planks@2, 1 planks@3, 2 planks@1");
		close(context);

		// Worn, enchanted, and named items are left alone.
		openTable(context);
		ItemStack named = new ItemStack(Items.iron_ingot, 5);
		named.setStackDisplayName("Mine");
		give(context, named, new ItemStack(Items.flint), new ItemStack(Items.iron_ingot));
		clickRecipe(context, "flint_and_steel", false);
		expectGrid(context, "1 iron_ingot, 1 flint, -, -, -, -, -, -, -", "5 iron_ingot+");
		close(context);

		// In the inventory, and with everything full.
		give(context, IntStream.range(0, 36).mapToObj(slot -> slot == 20 ? new ItemStack(Items.reeds, 3) : new ItemStack(Items.apple, 64)).toArray(ItemStack[]::new));
		openInventory(context);
		clickRecipe(context, "sugar", false);
		expectGrid(context, "1 reeds, -, -, -", null);
		clickRecipe(context, "sugar", true);
		expectGrid(context, "3 reeds, -, -, -", null);
		give(context, IntStream.range(0, 36).mapToObj(slot -> new ItemStack(Items.apple, 64)).toArray(ItemStack[]::new));
		clickRecipe(context, "stick", false);
		expectGrid(context, "3 reeds, -, -, -", null);
		expect(context, "[sugar, reeds]", client -> DrawnItems.of(() -> draw(client, 0, 0)).stream().filter(item -> x(item) > WINDOW_X
				&& y(item) < WINDOW_Y + 80 && item.stack.getItem() != Items.apple).map(item -> name(item.stack)).collect(Collectors.toList()).toString(),
				"nothing should happen if the grid cannot be emptied");
		context.runOnServer(server -> player(server).inventory.clear());
		close(context);
	}

	/** The key that chooses the last recipe again. */
	private void checkRepeating(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Items.stick, 40), new ItemStack(Items.iron_ingot, 64));
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectGrid(context, "-, -, -, -, -, -, -, -, -", "40 stick, 64 iron_ingot");
		clickRecipe(context, "iron_shovel", false);
		String once = "-, 1 iron_ingot, -, -, 1 stick, -, -, 1 stick, -";
		expectGrid(context, once, "38 stick, 63 iron_ingot");
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectGrid(context, "-, 2 iron_ingot, -, -, 2 stick, -, -, 2 stick, -", "36 stick, 62 iron_ingot");
		// What the player takes does not make the key forget the recipe.
		FakeKeyboard.press(context, Keyboard.KEY_LSHIFT);
		FakeMouse.click(context, WINDOW_X + 124 + 8, WINDOW_Y + 35 + 8);
		FakeKeyboard.release(context, Keyboard.KEY_LSHIFT);
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectGrid(context, once, null);
		FakeKeyboard.press(context, Keyboard.KEY_LSHIFT);
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		FakeKeyboard.release(context, Keyboard.KEY_LSHIFT);
		expectGrid(context, "-, 18 iron_ingot, -, -, 18 stick, -, -, 18 stick, -", null);

		// It is a letter for the search, and can be a mouse button.
		search(context, "r");
		expectGrid(context, "-, 18 iron_ingot, -, -, 18 stick, -, -, 18 stick, -", null);
		search(context, "");
		closeFilled(context);
		openTable(context);
		give(context, new ItemStack(Items.stick, 40), new ItemStack(Items.iron_ingot, 64));
		clickRecipe(context, "iron_shovel", false);
		expectGrid(context, once, null);
		KeyBinding key = context.keyBinding("key.version.repeat_recipe");
		context.runOnClient(client -> key.setKeyCode(1 - 100));
		FakeMouse.rightClick(context, 5, 5);
		expectGrid(context, "-, 2 iron_ingot, -, -, 2 stick, -, -, 2 stick, -", null);
		context.runOnClient(client -> key.setKeyCode(Keyboard.KEY_R));

		// A closed book does nothing, and a new window starts anew.
		FakeMouse.click(context, WINDOW_X + TABLE_BUTTON_X + 5, WINDOW_Y + TABLE_BUTTON_Y + 5);
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectGrid(context, "-, 2 iron_ingot, -, -, 2 stick, -, -, 2 stick, -", null);
		FakeMouse.click(context, MIDDLE_X + TABLE_BUTTON_X + 5, WINDOW_Y + TABLE_BUTTON_Y + 5);
		closeFilled(context);
		openTable(context);
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectGrid(context, "-, -, -, -, -, -, -, -, -", null);
		close(context);
	}

	/** Without enough items, the grid is emptied and shows what is missing. */
	private void checkMissing(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Items.stick, 9));
		clickRecipe(context, "ladder", false);
		expectGrid(context, "1 stick, -, 1 stick, 1 stick, 1 stick, 1 stick, 1 stick, -, 1 stick", "2 stick");
		clickRecipe(context, "stone_axe", false);
		expectGrid(context, "-, -, -, -, -, -, -, -, -", "9 stick");
		expect(context, "[stone_axe 326 72, cobblestone 232 54, cobblestone 250 54, cobblestone 232 72, stick 250 72, stick 250 90]",
				client -> drawn(client, item -> x(item) > WINDOW_X && y(item) < WINDOW_Y + 80), "the grid should show the recipe");
		context.moveCursor(WINDOW_X + 30 + 8, WINDOW_Y + 17 + 8);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-recipe-book-missing");
		expect(context, "[Cobblestone]", client -> tooltip(client, WINDOW_X + 30 + 8, WINDOW_Y + 17 + 8), "the missing items should be named");
		expect(context, "[Stone Axe, , +4 Attack Damage]", client -> tooltip(client, WINDOW_X + 124 + 8, WINDOW_Y + 35 + 8),
				"the result should be named");
		FakeMouse.click(context, WINDOW_X + 30 + 8, WINDOW_Y + 17 + 8);
		expect(context, "[]", client -> drawn(client, item -> x(item) > WINDOW_X && y(item) < WINDOW_Y + 80),
				"a click on the grid should take the recipe away");
		close(context);
	}

	/** Recipes that share a place. */
	private void checkVariants(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Blocks.log, 1, 2), new ItemStack(Blocks.log2, 1, 0));
		search(context, "wood planks");
		expect(context, "[planks@4]", VersionRecipeBookGameTest::page, "wood planks should share a place");
		String first = context.computeOnClient(client -> drawn(client, VersionRecipeBookGameTest::isOnPage));
		context.waitTicks(TURN);
		String second = context.computeOnClient(client -> drawn(client, VersionRecipeBookGameTest::isOnPage));
		LOGGER.info("The place with several recipes showed {}, then {}", first, second);
		check(!first.equals(second), "the shown recipe should change every " + TURN + " ticks, but stayed " + first);
		List<String> tooltip = context.computeOnClient(client -> lines(client, BOOK_X + 11 + 5, BOOK_Y + 31 + 5));
		check(tooltip.get(tooltip.size() - 1).equals("Right-Click for More"), "the description should tell of more recipes, not " + tooltip);

		FakeMouse.rightClick(context, BOOK_X + 11 + 5, BOOK_Y + 31 + 5);
		context.tryTakeScreenshot("version-recipe-book-variants");
		// What there is enough for comes first, and there are four in a row.
		expect(context, "[log2 73 77, log@2 98 77, log2@1 123 77, log@3 148 77, log 73 102, log@1 98 102]",
				client -> drawn(client, item -> name(item.stack).startsWith("log") && x(item) < WINDOW_X), "the box should list the logs");
		FakeMouse.click(context, BOOK_X + 11 + 4 + 25 + 12, BOOK_Y + 31 + 5 + 12);
		expectGrid(context, "-, -, -, -, 1 log@2, -, -, -, -", "1 log2");
		FakeMouse.click(context, WINDOW_X + 48 + 8, WINDOW_Y + 35 + 8);
		expectGrid(context, "-, -, -, -, 1 log@2, -, -, -, -", "1 log2");
		check(context.computeOnServer(server -> player(server).inventory.getItemStack()) == null, "a click beside the box should only close it");
		FakeMouse.click(context, WINDOW_X + 48 + 8, WINDOW_Y + 35 + 8);
		check(context.computeOnServer(server -> describe(player(server).inventory.getItemStack())).equals("1 log@2"),
				"the next click should go to the window again");
		FakeMouse.click(context, WINDOW_X + 48 + 8, WINDOW_Y + 35 + 8);
		search(context, "");
		close(context);
	}

	private void checkKeys(final ClientGameTestContext context) {
		openTable(context);
		int chat = context.computeOnClient(client -> client.gameSettings.keyBindChat.getKeyCode());
		int inventory = context.computeOnClient(client -> client.gameSettings.keyBindInventory.getKeyCode());
		FakeKeyboard.tap(context, chat);
		FakeKeyboard.type(context, "e");
		FakeKeyboard.tap(context, inventory);
		check(context.computeOnClient(client -> client.currentScreen) instanceof GuiContainer, "the search should take the inventory's key");
		check(context.computeOnClient(client -> Keyboard.areRepeatEventsEnabled()), "held keys should repeat in the search");
		// A click beside it gives the keys back to the window.
		FakeMouse.click(context, BOOK_X + 60, BOOK_Y + 160);
		check(!context.computeOnClient(client -> Keyboard.areRepeatEventsEnabled()), "keys should not repeat outside of the search");
		FakeKeyboard.tap(context, inventory);
		context.waitFor("the game", client -> client.currentScreen == null);
	}

	/** Where there is no room for both, the book takes the window's place. */
	private void checkNarrowScreen(final ClientGameTestContext context) {
		openTable(context);
		give(context, new ItemStack(Items.stick, 9));
		context.runOnClient(client -> client.currentScreen.setWorldAndResolution(client, NARROW_WIDTH, HEIGHT));
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-recipe-book-narrow");
		expect(context, "[]", VersionRecipeBookGameTest::titles, "the book should be shown instead of the window");
		FakeMouse.click(context, (NARROW_WIDTH - 176) / 2 + 8 + 8, WINDOW_Y + 142 + 8);
		check(context.computeOnServer(server -> player(server).inventory.getItemStack()) == null, "the window should get no clicks");
		clickRecipe(context, "ladder", false);
		expectGrid(context, "1 stick, -, 1 stick, 1 stick, 1 stick, 1 stick, 1 stick, -, 1 stick", "2 stick");
		expect(context, "" + (NARROW_WIDTH - 176) / 2, client -> "" + left(client), "the window should be back in the middle after the click");
		FakeMouse.click(context, (NARROW_WIDTH - 176) / 2 + TABLE_BUTTON_X + 3, WINDOW_Y + TABLE_BUTTON_Y + 3);
		expect(context, "[]", VersionRecipeBookGameTest::titles, "the button should open the book again");
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		expect(context, "[Crafting, Inventory]", VersionRecipeBookGameTest::titles, "Escape should first close the book");
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		context.waitFor("the game", client -> client.currentScreen == null);
	}

	// What the test does

	private static void openInventory(final ClientGameTestContext context) {
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		context.moveCursor(0, 0);
		context.waitForFrames(2);
	}

	static void openTable(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).displayGui(new BlockWorkbench.InterfaceCraftingTable(world(server), TABLE)));
		context.waitFor("the crafting table", client -> client.currentScreen instanceof GuiContainer);
		context.moveCursor(0, 0);
		context.waitForFrames(2);
	}

	static void close(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.waitTicks(NOTICE_TICKS);
	}

	/** Closes the window and removes what the player drops out of the grid. */
	static void closeFilled(final ClientGameTestContext context) {
		close(context);
		context.runCommand("kill @e[type=Item]");
	}

	/** Empties the inventory and puts these into its first slots. */
	static void give(final ClientGameTestContext context, final ItemStack... stacks) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			for (int slot = 0; slot < stacks.length; slot++) {
				player(server).inventory.setInventorySlotContents(slot, stacks[slot].copy());
			}
			player(server).openContainer.detectAndSendChanges();
		});
		String expected = context.computeOnServer(server -> inventory(player(server)));
		context.waitFor("the inventory", client -> inventory(client.thePlayer).equals(expected));
		context.waitTicks(2);
	}

	private static void clickBook(final ClientGameTestContext context, final int x, final int y) {
		FakeMouse.click(context, BOOK_X + x, BOOK_Y + y);
	}

	static void turnPage(final ClientGameTestContext context) {
		clickBook(context, 11 + 82 + 5, 31 + 106 + 8);
	}

	private static void clickTab(final ClientGameTestContext context, final int tab) {
		clickBook(context, -30 + 10, 3 + 27 * tab + 13);
	}

	private static void search(final ClientGameTestContext context, final String text) {
		clickBook(context, 25 + 40, 13 + 7);
		FakeKeyboard.tap(context, Keyboard.KEY_END);
		int length = context.computeOnClient(client -> text(client).length());
		for (int letter = 0; letter < length; letter++) {
			FakeKeyboard.tap(context, Keyboard.KEY_BACK);
		}
		FakeKeyboard.type(context, text);
		expect(context, text, VersionRecipeBookGameTest::text, "the search should hold what is typed");
		clickBook(context, 60, 160);
	}

	/** Searches for the recipe, and clicks on it. */
	private static void clickRecipe(final ClientGameTestContext context, final String made, final boolean isWithShift) {
		context.runOnClient(client -> {
			Object book = book(client);
			Internals.set(book, book.getClass(), "page", 0);
			List<?> found = (List<?>) Internals.get(book, book.getClass(), "found");
			found.removeIf(shelf -> !firstOf(shelf).equals(made));
			check(found.size() == 1, "there should be one place for " + made);
		});
		if (isWithShift) {
			FakeKeyboard.press(context, Keyboard.KEY_LSHIFT);
		}
		int left = context.computeOnClient(client -> client.currentScreen.width == NARROW_WIDTH ? (NARROW_WIDTH - 147) / 2 : BOOK_X);
		FakeMouse.click(context, left + 11 + 12, BOOK_Y + 31 + 12);
		if (isWithShift) {
			FakeKeyboard.release(context, Keyboard.KEY_LSHIFT);
		}
	}

	// What the test looks at

	static void expect(final ClientGameTestContext context, final String expected, final Function<Minecraft, String> value,
			final String message, final Runnable... before) {
		for (Runnable action : before) {
			action.run();
		}
		String found = context.computeOnClient(value::apply);
		LOGGER.info("Recipe book: {}: {}", message, found);
		check(found.equals(expected), message + ": expected " + expected + ", but found " + found);
	}

	/** Both sides have to agree. {@code inventory} may be null if it does not matter. */
	private static void expectGrid(final ClientGameTestContext context, final String grid, final String inventory) {
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		String onClient = context.computeOnClient(client -> grid(client.thePlayer) + " / " + inventory(client.thePlayer));
		String onServer = context.computeOnServer(server -> grid(player(server)) + " / " + inventory(player(server)));
		LOGGER.info("Recipe book: the grid and the inventory hold {}", onServer);
		check(onClient.equals(onServer), "the client has " + onClient + ", but the server " + onServer);
		check(inventory == null ? onServer.startsWith(grid + " / ") : onServer.equals(grid + " / " + inventory),
				"expected " + grid + " / " + inventory + ", but found " + onServer);
	}

	static String grid(final EntityPlayer player) {
		Container window = player.openContainer;
		return window.inventorySlots.stream().filter(slot -> slot.inventory instanceof InventoryCrafting).map(slot -> describe(slot.getStack()))
				.collect(Collectors.joining(", "));
	}

	private static String inventory(final EntityPlayer player) {
		return IntStream.range(0, player.inventory.mainInventory.length).mapToObj(player.inventory::getStackInSlot).filter(stack -> stack != null)
				.map(VersionRecipeBookGameTest::describe).collect(Collectors.joining(", "));
	}

	static String describe(final ItemStack stack) {
		return stack == null ? "-" : stack.stackSize + " " + name(stack) + (stack.hasTagCompound() ? "+" : "");
	}

	private static String name(final ItemStack stack) {
		return Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath()
				+ (stack.getMetadata() == 0 || stack.isItemStackDamageable() ? "" : "@" + stack.getMetadata());
	}

	static Object book(final Minecraft client) {
		Object[] part = new Object[1];
		ScreenParts.of(client.currentScreen).ifPresent(found -> part[0] = found);
		check(part[0] != null, "there should be a recipe book");
		return part[0];
	}

	private static String text(final Minecraft client) {
		Object book = book(client);
		return ((GuiTextField) Internals.get(book, book.getClass(), "search")).getText();
	}

	/** What the first recipe that is listed for a shelf makes. */
	private static String firstOf(final Object shelf) {
		Object book = book(Minecraft.getMinecraft());
		Object recipe = ((List<?>) Internals.call(Internals.method(book.getClass(), "listed", shelf.getClass()), book, shelf)).get(0);
		return name((ItemStack) Internals.call(Internals.method(recipe.getClass(), "result"), recipe));
	}

	static String page(final Minecraft client) {
		return firstOnPage(client, PLACES);
	}

	private static String firstOnPage(final Minecraft client, final int count) {
		Object book = book(client);
		int page = (int) Internals.get(book, book.getClass(), "page");
		return ((List<?>) Internals.get(book, book.getClass(), "found")).stream().skip(page * PLACES).limit(count)
				.map(VersionRecipeBookGameTest::firstOf).collect(Collectors.toList()).toString();
	}

	static String pageNumber(final Minecraft client) {
		return DrawnTexts.of(() -> draw(client, 0, 0)).stream().map(text -> text.text).filter(text -> text.matches("\\d+/\\d+")).findFirst()
				.orElse("none");
	}

	/** What is written in the window. */
	private static String titles(final Minecraft client) {
		return DrawnTexts.of(() -> draw(client, 0, 0)).stream().map(text -> text.text).filter(Arrays.asList("Crafting", "Inventory")::contains)
				.collect(Collectors.toList()).toString();
	}

	private static List<String> lines(final Minecraft client, final int mouseX, final int mouseY) {
		Object book = book(client);
		draw(client, mouseX, mouseY);
		List<?> lines = (List<?>) Internals.call(Internals.method(book.getClass(), "tooltip", int.class, int.class), book, mouseX, mouseY);
		return lines.stream().map(line -> StringUtils.stripControlCodes((String) line)).collect(Collectors.toList());
	}

	private static String tooltip(final Minecraft client, final int mouseX, final int mouseY) {
		return lines(client, mouseX, mouseY).toString();
	}

	private static void draw(final Minecraft client, final int mouseX, final int mouseY) {
		ForgeHooksClient.drawScreen(client.currentScreen, mouseX, mouseY, 1.0F);
	}

	/** The names and places of the items on the screen that are not in slots. */
	private static String drawn(final Minecraft client, final Predicate<DrawnItem> filter) {
		return DrawnItems.of(() -> draw(client, 0, 0)).stream().filter(filter).map(item -> name(item.stack) + " " + x(item) + " " + y(item))
				.collect(Collectors.toList()).toString();
	}

	/** The items on the open book, and on its tabs. */
	static List<DrawnItem> bookItems(final Minecraft client) {
		return DrawnItems.of(() -> draw(client, 0, 0)).stream().filter(item -> x(item) < BOOK_X + 11 + COLUMNS * PLACE).collect(Collectors.toList());
	}

	private static boolean isTab(final DrawnItem item) {
		return x(item) < BOOK_X;
	}

	private static boolean isOnPage(final DrawnItem item) {
		return x(item) > BOOK_X && x(item) < BOOK_X + 11 + COLUMNS * PLACE;
	}

	/** The left edge of an item that is drawn at its full size, whose place is that of its middle. */
	private static int x(final DrawnItem item) {
		return (int) Math.round(ModelView.transform(item.place, 0.0, 0.0, 0.0).xCoord) - 8;
	}

	private static int y(final DrawnItem item) {
		return (int) Math.round(ModelView.transform(item.place, 0.0, 0.0, 0.0).yCoord) - 8;
	}

	@SuppressWarnings("unchecked")
	private static List<GuiButton> buttons(final Minecraft client) {
		return (List<GuiButton>) Internals.get(client.currentScreen, GuiScreen.class, "buttonList");
	}

	/** Where the window's slots are, and its picture with them. */
	private static int left(final Minecraft client) {
		int left = (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft");
		List<Integer> pictures = DrawnVertices.batches(() -> draw(client, 0, 0)).stream().map(batch -> batch.vertices)
				.filter(VersionRecipeBookGameTest::isWindow).map(vertices -> (int) vertices.get(0).x).collect(Collectors.toList());
		check(pictures.equals(Collections.singletonList(left)), "the window should be drawn at " + left + ", not at " + pictures);
		return left;
	}

	private static boolean isWindow(final List<Vertex> vertices) {
		return vertices.size() == 4 && vertices.get(1).x - vertices.get(0).x == WINDOW_WIDTH && vertices.get(0).y - vertices.get(2).y == WINDOW_HEIGHT;
	}

}
