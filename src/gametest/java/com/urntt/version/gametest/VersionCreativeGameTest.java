package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.creative.CreativePages;
import com.urntt.version.client.hud.SavedHotbars;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

/** The pages of the creative inventory. */
public final class VersionCreativeGameTest implements ClientGameTest {
	private static final String[] TABS_189 = {"Building Blocks", "Decoration Blocks", "Redstone", "Transportation", "Miscellaneous",
			"Search Items", "Foodstuffs", "Tools", "Combat", "Brewing", "Materials", "Survival Inventory"};
	private static final String[] TABS_NEWER = {"Building Blocks", "Colored Blocks", "Natural Blocks", "Functional Blocks", "Redstone Blocks",
			"Saved Hotbars", "Search Items", "Tools & Utilities", "Combat", "Food & Drinks", "Ingredients", "Spawn Eggs",
			"Operator Utilities", "Survival Inventory"};
	/** Where 26.4.1's {@code TabNavigationBar} puts tabs 26 wide in a window 195 wide. */
	private static final int[] LEFT_NEWER = {0, 27, 54, 81, 108, 142, 169};
	private static final int WIDTH_NEWER = 26;
	private static final int FIRST_SLOT_X = 9;
	private static final int FIRST_SLOT_Y = 18;
	private static final int HOTBAR_Y = 112;
	/** The natural blocks, or 1.8.9's page with redstone. */
	private static final int STONE_PAGE = 2;
	private static final int SLOT = 18;
	private static final int HALF_SLOT = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		forgetHotbars(context);
		context.createWorld();
		context.runCommand("gamemode 1 @p");
		context.waitFor("creative mode", client -> client.playerController.isInCreativeMode());
		checkTabs(context);
		checkItems(context);
		checkSearch(context);
		checkTooltips(context);
		checkHotbars(context);
		checkOperator(context);
		checkOtherMods(context);
		context.leaveWorld();
	}

	/** Another test may have saved some, which would be on their page. */
	private static void forgetHotbars(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			File file = (File) Internals.get(ClientProxy.savedHotbars(), SavedHotbars.class, "file");
			check(!file.exists() || file.delete(), "the saved hotbars should go away");
			Internals.set(ClientProxy.savedHotbars(), SavedHotbars.class, "hotbars", null);
		});
	}

	/** Goes to each tab with the mouse, which tells its name, and clicks it, which opens it. */
	private static void checkTabs(final ClientGameTestContext context) {
		open(context);
		List<String> older = new ArrayList<>();
		for (int i = 0; i < TABS_189.length; i++) {
			older.add(visit(context, i % 6 == 5 ? 181 : i % 6 * 29 + 14, i < 6));
		}
		close(context);
		check(older.equals(Arrays.asList(TABS_189)), "1.8.9's pages should be " + Arrays.toString(TABS_189) + ", not " + older);
		choose(context, GameVersion.V26_4_1, true);
		open(context);
		List<String> newer = new ArrayList<>();
		for (int i = 0; i < TABS_NEWER.length; i++) {
			newer.add(visit(context, LEFT_NEWER[i % 7] + 1, i < 7));
			String right = visit(context, LEFT_NEWER[i % 7] + WIDTH_NEWER - 1, i < 7);
			check(right.equals(newer.get(i)), "the right end of " + newer.get(i) + " should belong to it, not to " + right);
		}
		LOGGER.info("The tabs of the creative inventory are {} in 1.8.9, and {} in 26.4.1", older, newer);
		check(newer.equals(Arrays.asList(TABS_NEWER)), "26.4.1's pages should be " + Arrays.toString(TABS_NEWER) + ", not " + newer);
		checkDrawing(context);
		clickAt(context, 1, -10);
		context.moveCursor(0, 0);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-creative-26.4.1");
		clickAt(context, LEFT_NEWER[5] + 5, 145);
		context.moveCursor(0, 0);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-creative-operator");
		close(context);
		choose(context, GameVersion.VANILLA, false);
	}

	/** The name that the mouse finds at a tab, or both if a click there opens a page with another title. */
	private static String visit(final ClientGameTestContext context, final int x, final boolean isTop) {
		int y = isTop ? -14 : 150;
		clickAt(context, x, y);
		String found = context.computeOnClient(client -> String.join(", ", hoveredNames(client, left(client) + x, top(client) + y)));
		String title = context.computeOnClient(client -> tab(client).drawInForegroundOfTab()
				? I18n.format(tab(client).getTranslatedTabLabel()) : found);
		return found.equals(title) ? found : found + " with " + title;
	}

	/** The texts in front of the window, when the mouse is at a place. */
	private static List<String> hoveredNames(final Minecraft client, final int x, final int y) {
		List<String> without = texts(client, -100, -100);
		List<String> with = texts(client, x, y);
		without.forEach(with::remove);
		return with;
	}

	private static List<String> texts(final Minecraft client, final int x, final int y) {
		return DrawnTexts.of(() -> client.currentScreen.drawScreen(x, y, 1.0F)).stream().map(text -> text.text)
				.collect(Collectors.toList());
	}

	/** Where each tab is drawn. */
	private static void checkDrawing(final ClientGameTestContext context) {
		List<String> wrong = context.computeOnClient(client -> {
			List<String> list = new ArrayList<>();
			for (CreativeTabs tab : CreativePages.tabs()) {
				if (tab == null) {
					continue;
				}
				int place = Arrays.asList(TABS_NEWER).indexOf(I18n.format(tab.getTranslatedTabLabel()));
				List<DrawnVertices.Vertex> vertices = DrawnVertices.batches(() -> Internals.call(
						Internals.method(GuiContainerCreative.class, "func_147051_a", CreativeTabs.class), client.currentScreen, tab))
						.stream().limit(2).flatMap(batch -> batch.vertices.stream()).collect(Collectors.toList());
				int left = left(client) + LEFT_NEWER[place % 7];
				int top = top(client) + (place < 7 ? -28 : 132);
				String expected = left + " " + top + " " + (left + WIDTH_NEWER) + " " + (top + 32);
				String found = (int) vertices.stream().mapToDouble(vertex -> vertex.x).min().orElse(-1) + " "
						+ (int) vertices.stream().mapToDouble(vertex -> vertex.y).min().orElse(-1) + " "
						+ (int) vertices.stream().mapToDouble(vertex -> vertex.x).max().orElse(-1) + " "
						+ (int) vertices.stream().mapToDouble(vertex -> vertex.y).max().orElse(-1);
				if (!found.equals(expected)) {
					list.add(TABS_NEWER[place] + " at " + found + " instead of " + expected);
				}
			}
			return list;
		});
		check(wrong.isEmpty(), "the tabs should be drawn where they are, but there is " + wrong);
	}

	/** Each item of 1.8.9's pages is on one of 26.4.1's, which begin with what 26.4.1 has there. */
	private static void checkItems(final ClientGameTestContext context) {
		open(context);
		Set<String> older = new HashSet<>();
		for (CreativeTabs tab : CreativeTabs.creativeTabArray) {
			older.addAll(show(context, tab));
		}
		close(context);
		choose(context, GameVersion.V26_4_1, true);
		open(context);
		List<String> starts = new ArrayList<>();
		Set<String> newer = new HashSet<>();
		Set<String> without = new HashSet<>();
		for (CreativeTabs tab : pages(context)) {
			if (tab != CreativeTabs.tabInventory && tab != CreativeTabs.tabAllSearch) {
				List<String> names = show(context, tab);
				newer.addAll(names);
				without.addAll(withoutModel(context));
				starts.add(names.size() + " " + String.join(" ", names.subList(0, Math.min(3, names.size()))));
			}
		}
		// Books of lower levels are only in the search.
		Set<String> books = show(context, CreativeTabs.tabAllSearch).stream().filter(name -> name.startsWith("minecraft:enchanted_book"))
				.collect(Collectors.toSet());
		without.addAll(withoutModel(context));
		close(context);
		choose(context, GameVersion.VANILLA, false);
		check(without.isEmpty(), "every item on the pages should have a model, but not " + without);
		check(newer.stream().filter(name -> name.startsWith("minecraft:enchanted_book")).count() < books.size(),
				"the page with the books should only have those of the greatest levels");
		newer.addAll(books);
		newer.remove("-");
		Set<String> gone = new HashSet<>(older);
		gone.removeAll(newer);
		Set<String> added = new HashSet<>(newer);
		added.removeAll(older);
		LOGGER.info("26.4.1's pages have {}; of {} items in 1.8.9's none is on them but {}, and 1.8.9's do not have {}", starts, older.size(),
				gone, added);
		check(gone.isEmpty(), "26.4.1's pages should have every item, but not " + gone);
		Set<String> expected = new HashSet<>(Arrays.asList("minecraft:command_block:0", "minecraft:command_block_minecart:0", "minecraft:barrier:0",
				"minecraft:mob_spawner:0", "minecraft:dragon_egg:0", "minecraft:farmland:0", "minecraft:brown_mushroom_block:0",
				"minecraft:red_mushroom_block:0", "minecraft:fireworks:0", "minecraft:paper:0 hint"));
		check(added.equals(expected), "26.4.1's pages should also have " + expected + ", not " + added);
		String start = String.join(", ", starts);
		String all = "log planks oak_stairs, wool wool:8 wool:7, grass dirt:2 mycelium, torch redstone_torch sea_lantern, redstone redstone_torch "
				+ "redstone_block, wooden_shovel wooden_pickaxe wooden_axe, wooden_sword stone_sword iron_sword, apple golden_apple golden_apple:1, "
				+ "coal coal:1 emerald, mob_spawner spawn_egg:93 spawn_egg:92, paper hint - -, command_block command_block_minecart barrier";
		String plain = start.replaceAll("(^|, )\\d+ minecraft:", "$1").replace("minecraft:", "").replaceAll(":0\\b", "");
		check(plain.equals(all), "26.4.1's pages should begin with " + all + ", not " + plain);
	}

	/** Opens a page and names what it has. */
	private static List<String> show(final ClientGameTestContext context, final CreativeTabs tab) {
		return context.computeOnClient(client -> {
			Internals.call(Internals.method(GuiContainerCreative.class, "setCurrentCreativeTab", CreativeTabs.class), client.currentScreen, tab);
			return items(client).stream().map(VersionCreativeGameTest::name).collect(Collectors.toList());
		});
	}

	/** What the open page draws as black and purple squares. */
	private static List<String> withoutModel(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			ItemModelMesher models = client.getRenderItem().getItemModelMesher();
			return items(client).stream().filter(stack -> stack != null && models.getItemModel(stack) == models.getModelManager().getMissingModel())
					.map(VersionCreativeGameTest::name).collect(Collectors.toList());
		});
	}

	private static List<ItemStack> items(final Minecraft client) {
		GuiContainer screen = (GuiContainer) client.currentScreen;
		List<ItemStack> items = new ArrayList<>();
		((List<?>) Internals.get(screen.inventorySlots, screen.inventorySlots.getClass(), "itemList")).forEach(item -> items.add((ItemStack) item));
		return items;
	}

	private static String name(final ItemStack stack) {
		if (stack == null) {
			return "-";
		}
		boolean isHint = stack.hasTagCompound() && stack.getTagCompound().hasKey("VersionHotbarHint");
		return Item.itemRegistry.getNameForObject(stack.getItem()) + ":" + stack.getMetadata()
				+ (isHint ? " hint" : stack.hasTagCompound() ? " " + stack.getTagCompound() : "");
	}

	private static void checkSearch(final ClientGameTestContext context) {
		compare(context, Features.CREATIVE_TABS, "what the search finds for \"sharp\", for \"cobble\", and how often it finds anything twice", test -> {
			open(test);
			String found = search(test, "sharp") + ", " + search(test, "cobble") + ", " + twice(test);
			close(test);
			return found;
		}, "enchanted_book enchanted_book enchanted_book enchanted_book enchanted_book, "
						+ "cobblestone stone_slab stone_stairs monster_egg cobblestone_wall cobblestone_wall, 0",
				"enchanted_book enchanted_book enchanted_book enchanted_book enchanted_book, "
						+ "cobblestone stone_stairs stone_slab cobblestone_wall cobblestone_wall monster_egg, 0");
		compare(context, Features.CREATIVE_TABS, "what the search finds first for \"wool\"", test -> {
			open(test);
			String found = search(test, "wool");
			String first = context.computeOnClient(client -> items(client).stream().limit(3).map(ItemStack::getDisplayName).collect(Collectors.joining(", ")));
			close(test);
			return found.split(" ").length + ": " + first;
		}, "16: Wool, Orange Wool, Magenta Wool", "16: Wool, Light Gray Wool, Gray Wool");
	}

	private static String search(final ClientGameTestContext context, final String text) {
		show(context, CreativeTabs.tabAllSearch);
		return context.computeOnClient(client -> {
			((GuiTextField) Internals.get(client.currentScreen, GuiContainerCreative.class, "searchField")).setText(text);
			Internals.call(Internals.method(GuiContainerCreative.class, "updateCreativeSearch"), client.currentScreen);
			return items(client).stream().map(stack -> Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath()).collect(Collectors.joining(" "));
		});
	}

	private static int twice(final ClientGameTestContext context) {
		List<String> all = show(context, CreativeTabs.tabAllSearch);
		return all.size() - new HashSet<>(all).size();
	}

	/** The names of pages below an item's own. */
	private static void checkTooltips(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(0, new ItemStack(Blocks.stone)));
		context.waitFor("the stone", client -> client.thePlayer.inventory.getStackInSlot(0) != null);
		waitForAnswer(context, 2);
		compare(context, Features.CREATIVE_TABS, "the tooltip of stone in the search, of the player's own stone, and of stone on its page", test -> {
			open(test);
			search(test, "stone");
			String result = tooltip(test, FIRST_SLOT_Y);
			CreativeTabs page = VersionRules.client(Features.CREATIVE_TABS) == GameVersion.V26_4_1 ? CreativePages.tabs()[STONE_PAGE]
					: CreativeTabs.tabBlock;
			int stone = show(test, page).indexOf("minecraft:stone:0");
			result += ", " + tooltip(test, HOTBAR_Y) + ", ";
			result += context.computeOnClient(client -> String.join(" / ", hoveredNames(client, left(client) + FIRST_SLOT_X + stone % 9 * SLOT + HALF_SLOT,
					top(client) + FIRST_SLOT_Y + stone / 9 * SLOT + HALF_SLOT)));
			close(test);
			return result;
		}, "Stone / Building Blocks, Stone, Stone", "Stone / Building Blocks / Natural Blocks, Stone / Building Blocks / Natural Blocks, Stone");
		context.runOnServer(server -> player(server).inventory.clear());
		context.waitFor("an empty inventory", client -> client.thePlayer.inventory.getStackInSlot(0) == null);
	}

	/** The tooltip of what is in the first slot of the row at {@code y}. */
	private static String tooltip(final ClientGameTestContext context, final int y) {
		return context.computeOnClient(client -> String.join(" / ", hoveredNames(client, left(client) + FIRST_SLOT_X + HALF_SLOT,
				top(client) + y + HALF_SLOT)));
	}

	private static void checkHotbars(final ClientGameTestContext context) {
		choose(context, GameVersion.V26_4_1, false);
		context.runOnClient(client -> {
			client.thePlayer.inventory.setInventorySlotContents(0, new ItemStack(Items.bone, 5));
			client.playerController.sendSlotPacket(new ItemStack(Items.bone, 5), 36);
		});
		waitForAnswer(context, 2);
		FakeKeyboard.press(context, Keyboard.KEY_C);
		FakeKeyboard.tap(context, Keyboard.KEY_2);
		FakeKeyboard.release(context, Keyboard.KEY_C);
		open(context);
		clickAt(context, LEFT_NEWER[5] + 5, -14);
		List<String> rows = context.computeOnClient(client -> {
			List<String> list = new ArrayList<>();
			for (int row = 0; row < 3; row++) {
				list.add(items(client).subList(row * 9, row * 9 + 9).stream().map(stack -> stack == null ? "-"
						: stack.stackSize + " " + stack.getDisplayName().replace("\u00a7r", "")).collect(Collectors.joining(" ")));
			}
			list.add(items(client).size() + " places");
			return list;
		});
		context.moveCursor(0, 0);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-creative-hotbars");
		// The paper stays, while the bones are taken and put into the hotbar.
		clickAt(context, FIRST_SLOT_X + HALF_SLOT, FIRST_SLOT_Y + HALF_SLOT);
		String paper = held(context);
		clickAt(context, FIRST_SLOT_X + HALF_SLOT, FIRST_SLOT_Y + SLOT + HALF_SLOT);
		String bones = held(context);
		clickAt(context, FIRST_SLOT_X + 4 * SLOT + HALF_SLOT, HOTBAR_Y + HALF_SLOT);
		waitForAnswer(context, 2);
		String slot = context.computeOnServer(server -> Objects.toString(player(server).inventory.getStackInSlot(4)));
		close(context);
		LOGGER.info("The page of the saved hotbars has {}; a click takes {} from the paper and {} from the hotbar, which becomes {}", rows, paper,
				bones, slot);
		check(rows.equals(Arrays.asList("1 Save the hotbar with C + 1 - - - - - - - -", "5 Bone - - - - - - - -",
				"- - 1 Save the hotbar with C + 3 - - - - - -", "81 places")), "the page of the saved hotbars should not have " + rows);
		check(paper.equals("null") && bones.equals("5xitem.bone@0") && slot.equals(bones),
				"a click should take 5 bones and no paper, not " + bones + " and " + paper + ", and the slot should not have " + slot);
		Settings.choose(context, Features.SAVED_HOTBARS, GameVersion.VANILLA);
		open(context);
		check(!names(context).contains("Saved Hotbars"), "without saved hotbars, they should not have a page");
		close(context);
		choose(context, GameVersion.VANILLA, false);
		context.runCommand("clear @p");
	}

	private static String held(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Objects.toString(client.thePlayer.inventory.getItemStack()));
	}

	/** With 1.8.9's pages, the operator's page is on a second screen. */
	private static void checkOperator(final ClientGameTestContext context) {
		open(context);
		check(names(context).equals(Arrays.asList(TABS_189)), "without the option there should be no other page than " + names(context));
		close(context);
		choose(context, GameVersion.VANILLA, true);
		open(context);
		int buttons = context.computeOnClient(client -> ((List<?>) Internals.get(client.currentScreen, GuiScreen.class,
				"buttonList")).size());
		// The arrow on the right.
		clickAt(context, 185, -40);
		String name = visit(context, 14, true);
		List<String> items = context.computeOnClient(client -> items(client).stream().map(VersionCreativeGameTest::name).collect(Collectors.toList()));
		context.moveCursor(0, 0);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-creative-operator-1.8.9");
		close(context);
		LOGGER.info("With 1.8.9's pages and {} arrows, there is {} with {}", buttons, name, items);
		check(buttons == 2 && name.equals("Operator Utilities") && items.equals(Arrays.asList("minecraft:command_block:0",
				"minecraft:command_block_minecart:0", "minecraft:barrier:0")), "the operator's page should not be " + name + " with " + items);
		choose(context, GameVersion.VANILLA, false);
		// The page that was open is gone.
		open(context);
		check(context.computeOnClient(client -> tab(client)) == CreativeTabs.tabBlock, "the first page should open once the last one is gone");
		close(context);
	}

	/** Another mod's page is on the second screen, which also has those that are always there. */
	private static void checkOtherMods(final ClientGameTestContext context) {
		CreativeTabs[] vanilla = CreativeTabs.creativeTabArray;
		CreativeTabs other = context.computeOnClient(client -> {
			CreativeTabs tab = new CreativeTabs("Other") {
				@Override
				public Item getTabIconItem() {
					return Items.apple;
				}
			};
			Items.bed.setCreativeTab(tab);
			Items.oak_door.setCreativeTab(tab);
			return tab;
		});
		choose(context, GameVersion.V26_4_1, true);
		open(context);
		clickAt(context, 185, -40);
		List<String> found = new ArrayList<>();
		for (int i : new int[] {0, 5, 6, 12, 13}) {
			found.add(visit(context, LEFT_NEWER[i % 7] + 5, i < 7));
		}
		String nothing = visit(context, LEFT_NEWER[1] + 5, true);
		List<String> items = show(context, other);
		show(context, CreativeTabs.tabAllSearch);
		long searched = context.computeOnClient(client -> items(client).stream().filter(stack -> stack.getItem() == Items.bed).count());
		context.moveCursor(0, 0);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-creative-other-mods");
		// Back to the first screen, where the page is not.
		clickAt(context, 10, -40);
		String first = visit(context, 5, true);
		close(context);
		context.runOnClient(client -> {
			Items.bed.setCreativeTab(CreativeTabs.tabDecorations);
			Items.oak_door.setCreativeTab(CreativeTabs.tabRedstone);
			CreativeTabs.creativeTabArray = vanilla;
		});
		choose(context, GameVersion.VANILLA, false);
		LOGGER.info("On the screen of other mods there are {} and {}, with {} in the first; the first screen begins with {}", found, nothing, items,
				first);
		check(found.equals(Arrays.asList("itemGroup.Other", "Saved Hotbars", "Search Items", "Operator Utilities", "Survival Inventory")),
				"the screen of other mods should not have " + found);
		check(nothing.isEmpty() || nothing.startsWith(" with"), "there should be nothing beside the other mod's page, not " + nothing);
		check(items.equals(Arrays.asList("minecraft:wooden_door:0", "minecraft:bed:0")) && searched == 1,
				"the other mod's page should have its own items, not " + items + ", and the search " + searched + " of them");
		check(first.equals("Building Blocks"), "the first screen should begin with the building blocks, not " + first);
	}

	private static void choose(final ClientGameTestContext context, final GameVersion version, final boolean hasOperator) {
		Settings.choose(context, Features.CREATIVE_TABS, version);
		Settings.choose(context, Features.SAVED_HOTBARS, version);
		Settings.configure(context, config -> config.setOption(NewerOption.OPERATOR_TAB, hasOperator ? 1 : 0));
	}

	private static List<CreativeTabs> pages(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Arrays.stream(CreativePages.tabs()).filter(Objects::nonNull).collect(Collectors.toList()));
	}

	private static List<String> names(final ClientGameTestContext context) {
		return pages(context).stream().map(tab -> I18n.format(tab.getTranslatedTabLabel())).collect(Collectors.toList());
	}

	private static CreativeTabs tab(final Minecraft client) {
		return CreativePages.tabs()[((GuiContainerCreative) client.currentScreen).getSelectedTabIndex()];
	}

	private static int left(final Minecraft client) {
		return (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft");
	}

	private static int top(final Minecraft client) {
		return (int) Internals.get(client.currentScreen, GuiContainer.class, "guiTop");
	}

	/** Clicks at a place in the window. */
	private static void clickAt(final ClientGameTestContext context, final int x, final int y) {
		int left = context.computeOnClient(VersionCreativeGameTest::left);
		int top = context.computeOnClient(VersionCreativeGameTest::top);
		FakeMouse.click(context, left + x, top + y);
	}

	private static void open(final ClientGameTestContext context) {
		context.setScreen(() -> new GuiContainerCreative(Minecraft.getMinecraft().thePlayer));
		context.waitTick();
	}

	private static void close(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.closeScreen());
		waitForAnswer(context, 1);
	}
}
