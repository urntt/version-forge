package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.ScreenInvoker;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.event.ClickEvent;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.network.play.client.C14PacketTabComplete;
import net.minecraft.util.ChatComponentText;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.input.Keyboard;

/** Tests what the mod adds to the game's screens. */
final class VersionScreensGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final int PANEL_WIDTH = 106;
	/** Of the window, twice that of the interface. */
	/** The longest time to keep the server from answering. */
	private static final long PAUSE_SECONDS = 20;
	private static final int NARROW_WIDTH = 640;
	private static final int ROWS = 7;
	/** The colors of the list with command hints. */
	private static final int SELECTED = 0xFFFF00;
	private static final int OTHERS = 0xAAAAAA;
	private static final int REST = 0x808080;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		checkTradeList(context);
		checkCommandHints(context);
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		context.leaveWorld();
	}

	// Trade List

	private static void checkTradeList(final ClientGameTestContext context) {
		openTrades(context);
		context.runOnClient(client -> {
			check(buttons(client).size() == 2, "1.8.9 should have its two arrows");
			check(left(client) == (client.currentScreen.width - 176) / 2, "the window should be in the middle");
			check(DrawnTexts.of(() -> draw(client)).stream().noneMatch(text -> text.text.equals("Trades")), "1.8.9 should have no list");
		});
		context.runOnClient(client -> client.thePlayer.closeScreen());
		Settings.choose(context, Features.TRADE_LIST, GameVersion.V26_4_1);
		openTrades(context);
		expect(context, "0 0", client -> buttons(client).size() + " " + trade(client), "the list should replace the arrows");
		expect(context, "[3 emerald > 1 diamond, 1 emerald 5 coal > 2 apple, 2 paper > 1 emerald, 1 dye@4 > 1 emerald, 1 stick > 1 emerald, "
				+ "1 book+ > 4 emerald, 1 string > 1 emerald]", VersionScreensGameTest::list, "the list should show the first trades");
		context.tryTakeScreenshot("version-trades");

		// The list ends with the ninth trade.
		int left = context.computeOnClient(VersionScreensGameTest::left) - PANEL_WIDTH;
		int top = context.computeOnClient(VersionScreensGameTest::top);
		FakeMouse.turnWheel(context, left + 20, top + 40, -1);
		expect(context, "1 feather > 1 emerald", client -> last(list(client)), "the wheel should move the list by one trade");
		FakeMouse.turnWheel(context, left + 20, top + 40, -1);
		FakeMouse.turnWheel(context, left + 20, top + 40, -1);
		expect(context, "1 flint > 1 emerald", client -> last(list(client)), "the list should end with the last trade");
		FakeMouse.drag(context, left + 97, top + 150, top + 20);
		expect(context, "1 string > 1 emerald", client -> last(list(client)), "the bar should move the list");
		FakeMouse.drag(context, left + 97, top + 20, top + 150);
		expect(context, "1 flint > 1 emerald", client -> last(list(client)), "the bar should move the list to its end");
		FakeMouse.turnWheel(context, left + 20, top + 40, 1);
		FakeMouse.turnWheel(context, left + 20, top + 40, 1);

		checkPayments(context, left, top);
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.waitTicks(3);
		checkNarrowWindow(context);
		Settings.choose(context, Features.TRADE_LIST, GameVersion.VANILLA);
	}

	private static void checkPayments(final ClientGameTestContext context, final int left, final int top) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).inventory.setInventorySlotContents(0, new ItemStack(Items.emerald, 40));
			player(server).inventory.setInventorySlotContents(12, new ItemStack(Items.emerald, 40));
			player(server).inventory.setInventorySlotContents(20, new ItemStack(Items.coal, 7));
			// Looks like coal and is charcoal.
			player(server).inventory.setInventorySlotContents(21, new ItemStack(Items.coal, 9, 1));
			player(server).inventory.setInventorySlotContents(22, new ItemStack(Items.dye, 3, 1));
			player(server).inventory.setInventorySlotContents(23, new ItemStack(Items.book, 3));
			player(server).inventory.setInventorySlotContents(24, named(new ItemStack(Items.book, 2), "Wanted"));
		});
		// The server tells of the hotbar last.
		context.waitFor("the inventory", client -> client.thePlayer.inventory.getStackInSlot(0) != null);
		GameRuleValues.waitForAnswer(context, 2);
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expect(context, "0: null, null, null", VersionScreensGameTest::slots, "the key should do nothing before a trade is chosen");
		clickTrade(context, left, top, 0);
		expect(context, "0: 64 emerald, null, 1 diamond", VersionScreensGameTest::slots, "a click should pay with as much as fits");
		expectOnServer(context, "0: 64 emerald, null, 1 diamond");
		context.tryTakeScreenshot("version-trades-paid");
		// 21 diamonds later, the rest does not fill the slot.
		FakeMouse.click(context, left + PANEL_WIDTH + 128, top + 61);
		expectOnServer(context, "0: 61 emerald, null, 1 diamond");
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		expectOnServer(context, "0: 61 emerald, null, 1 diamond");
		context.runOnServer(server -> player(server).inventory.setItemStack(null));
		context.runOnClient(client -> client.thePlayer.inventory.setItemStack(null));
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		GameRuleValues.waitForAnswer(context, 3);
		expectOnServer(context, "0: 64 emerald, null, 1 diamond");
		context.runOnServer(server -> player(server).inventory.addItemStackToInventory(new ItemStack(Items.emerald, 3)));
		clickTrade(context, left, top, 1);
		expectOnServer(context, "1: 64 emerald, 7 coal, 2 apple");
		FakeKeyboard.tap(context, Keyboard.KEY_R);
		GameRuleValues.waitForAnswer(context, 3);
		expectOnServer(context, "1: 64 emerald, 7 coal, 2 apple");
		clickTrade(context, left, top, 3);
		expect(context, "3: null, null, null", VersionScreensGameTest::slots, "another dye should not pay for lapis lazuli");
		expectOnServer(context, "3: null, null, null");
		check(context.computeOnServer(server -> count(player(server).inventory.mainInventory, Items.emerald)) == 80, "the emeralds should be back");
		clickTrade(context, left, top, 5);
		expectOnServer(context, "5: 2 book+, null, 4 emerald");
		// What is taken is really paid for.
		FakeMouse.click(context, left + PANEL_WIDTH + 128, top + 61);
		expectOnServer(context, "5: 1 book+, null, 4 emerald");
		check(context.computeOnClient(client -> client.thePlayer.inventory.getItemStack().stackSize) == 4, "the player should hold what they bought");
		// Clicks beside the list must neither throw it away nor sort anything.
		clickTrade(context, left, top, 0);
		FakeMouse.click(context, left + 2, top + 2);
		// The first trade stands for any that the payment is enough for.
		expect(context, "0: 1 book+, null, 4 emerald", VersionScreensGameTest::slots, "a player whose hand is full should only select a trade");
		check(context.computeOnServer(server -> player(server).inventory.getItemStack() != null
				&& player(server).inventory.getItemStack().stackSize == 4), "the player should still hold what they bought");
	}

	private static void checkNarrowWindow(final ClientGameTestContext context) {
		int width = context.computeOnClient(client -> client.displayWidth);
		context.runOnClient(client -> client.displayWidth = NARROW_WIDTH);
		openTrades(context);
		check(context.computeOnClient(VersionScreensGameTest::left) == PANEL_WIDTH, "the window should make room for the list");
		context.tryTakeScreenshot("version-trades-narrow");
		int top = context.computeOnClient(VersionScreensGameTest::top);
		clickTrade(context, 0, top, 0);
		expect(context, "0: 64 emerald, null, 1 diamond", VersionScreensGameTest::slots, "the list should work there as well");
		// The slot with the emeralds, which moves with the window.
		FakeMouse.click(context, PANEL_WIDTH + 36 + 8, top + 53 + 8);
		check(context.computeOnClient(client -> client.thePlayer.inventory.getItemStack() != null), "the slots should be where the window is");
		context.runOnClient(client -> {
			client.thePlayer.closeScreen();
			client.displayWidth = width;
		});
		context.waitTicks(3);
	}

	private static void openTrades(final ClientGameTestContext context) {
		// A server that hears of the last window's end only after this one is open closes this one.
		GameRuleValues.waitForAnswer(context, 2);
		context.runOnServer(server -> {
			EntityVillager villager = new EntityVillager(world(server));
			villager.setPosition(0.5, GROUND, 3.5);
			villager.setNoAI(true);
			try {
				Internals.set(villager, EntityVillager.class, "buyingList", new MerchantRecipeList(JsonToNBT.getTagFromJson("{Recipes:["
						+ "{buy:{id:emerald,Count:3b},sell:{id:diamond,Count:1b},maxUses:9},"
						+ "{buy:{id:emerald,Count:1b},buyB:{id:coal,Count:5b},sell:{id:apple,Count:2b},maxUses:9},"
						+ "{buy:{id:paper,Count:2b},sell:{id:emerald,Count:1b},maxUses:0},"
						+ "{buy:{id:dye,Damage:4s,Count:1b},sell:{id:emerald,Count:1b},maxUses:9},"
						+ "{buy:{id:stick,Count:1b},sell:{id:emerald,Count:1b},maxUses:9},"
						+ "{buy:{id:book,Count:1b,tag:{display:{Name:Wanted}}},sell:{id:emerald,Count:4b},maxUses:9},"
						+ "{buy:{id:string,Count:1b},sell:{id:emerald,Count:1b},maxUses:9},"
						+ "{buy:{id:feather,Count:1b},sell:{id:emerald,Count:1b},maxUses:9},"
						+ "{buy:{id:flint,Count:1b},sell:{id:emerald,Count:1b},maxUses:9}]}")));
			} catch (NBTException e) {
				throw new AssertionError(e);
			}
			world(server).spawnEntityInWorld(villager);
			villager.setCustomer(player(server));
			player(server).displayVillagerTradeGui(villager);
		});
		context.waitFor("the trades", client -> client.currentScreen instanceof GuiMerchant
				&& ((GuiMerchant) client.currentScreen).getMerchant().getRecipes(client.thePlayer) != null);
		context.waitTicks(3);
	}

	private static void clickTrade(final ClientGameTestContext context, final int left, final int top, final int row) {
		FakeMouse.click(context, left + 60, top + 18 + row * 20 + 10);
		GameRuleValues.waitForAnswer(context, 3);
	}

	private static ItemStack named(final ItemStack stack, final String name) {
		return stack.setStackDisplayName(name);
	}

	/** What the list shows, each trade as its costs and its result. */
	private static List<String> list(final Minecraft client) {
		MerchantRecipeList trades = ((GuiMerchant) client.currentScreen).getMerchant().getRecipes(client.thePlayer);
		List<ItemStack> drawn = DrawnItems.of(() -> draw(client)).stream().map(item -> item.stack).collect(Collectors.toList());
		// The panel comes first.
		int next = 0;
		List<String> rows = new ArrayList<>();
		for (int row = 0; row < ROWS; row++) {
			ItemStack first = drawn.get(next++);
			MerchantRecipe trade = trades.stream().filter(candidate -> candidate.getItemToBuy() == first).findFirst().orElse(null);
			check(trade != null, "the list should show trades, but has " + first);
			String costs = describe(first);
			if (trade.hasSecondItemToBuy()) {
				costs += " " + describe(drawn.get(next++));
			}
			rows.add(costs + " > " + describe(drawn.get(next++)));
		}
		return rows;
	}

	private static String last(final List<String> rows) {
		return rows.get(rows.size() - 1);
	}

	/** The selected trade, the payment, and the result. */
	private static String slots(final Container window, final Object merchant) {
		return Internals.get(merchant, merchant.getClass(), "currentRecipeIndex") + ": " + describe(window.getSlot(0).getStack()) + ", "
				+ describe(window.getSlot(1).getStack()) + ", " + describe(window.getSlot(2).getStack());
	}

	private static String slots(final Minecraft client) {
		ContainerMerchant window = (ContainerMerchant) client.thePlayer.openContainer;
		return slots(window, window.getMerchantInventory());
	}

	private static void expectOnServer(final ClientGameTestContext context, final String expected) {
		String found = context.computeOnServer(server -> {
			ContainerMerchant window = (ContainerMerchant) player(server).openContainer;
			return slots(window, window.getMerchantInventory());
		});
		check(found.equals(expected), "the server should have " + expected + ", but has " + found);
	}

	private static String describe(final ItemStack stack) {
		if (stack == null) {
			return "null";
		}
		String name = Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath();
		return stack.stackSize + " " + name + (stack.getMetadata() == 0 ? "" : "@" + stack.getMetadata()) + (stack.hasTagCompound() ? "+" : "");
	}

	private static int count(final ItemStack[] stacks, final Item item) {
		int count = 0;
		for (ItemStack stack : stacks) {
			count += stack != null && stack.getItem() == item ? stack.stackSize : 0;
		}
		return count;
	}

	private static int trade(final Minecraft client) {
		return (int) Internals.get(client.currentScreen, GuiMerchant.class, "selectedMerchantRecipe");
	}

	private static int left(final Minecraft client) {
		return (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft");
	}

	private static int top(final Minecraft client) {
		return (int) Internals.get(client.currentScreen, GuiContainer.class, "guiTop");
	}

	@SuppressWarnings("unchecked")
	private static List<GuiButton> buttons(final Minecraft client) {
		return (List<GuiButton>) Internals.get(client.currentScreen, GuiScreen.class, "buttonList");
	}

	/** Draws the screen as the game does in every frame, far away from the mouse. */
	private static void draw(final Minecraft client) {
		ForgeHooksClient.drawScreen(client.currentScreen, -1, -1, 1.0F);
	}

	// Command Hints

	private static void checkCommandHints(final ClientGameTestContext context) {
		context.runOnServer(server -> server.getConfigurationManager().setCommandsAllowedForAll(true));
		List<String> questions = Collections.synchronizedList(new ArrayList<>());
		context.runOnClient(client -> client.getNetHandler().getNetworkManager().channel().pipeline().addLast("version-questions", new ChannelOutboundHandlerAdapter() {
			@Override
			public void write(final ChannelHandlerContext pipeline, final Object packet, final ChannelPromise promise) throws Exception {
				if (packet instanceof C14PacketTabComplete) {
					questions.add(((C14PacketTabComplete) packet).getMessage());
				}
				super.write(pipeline, packet, promise);
			}
		}));

		context.setScreen(() -> new GuiChat(""));
		FakeKeyboard.type(context, "/gamer");
		context.waitTicks(10);
		check(questions.isEmpty() && hints(context).isEmpty(), "1.8.9 should show nothing before the Tab key, but asked " + questions);
		Settings.choose(context, Features.COMMAND_HINTS, GameVersion.V26_4_1);

		context.setScreen(() -> new GuiChat(""));
		FakeKeyboard.type(context, "/");
		FakeKeyboard.type(context, "g");
		FakeKeyboard.type(context, "am");
		check(questions.isEmpty(), "the server should not be asked while the player types, but was: " + questions);
		waitForHints(context, "gamemode");
		expectHints(context, "[>gamemode, gamerule]", "/gam", "the list should have the commands");
		check(questions.equals(Collections.singletonList("/gam")), "the server should be asked once, but was: " + questions);
		check(rest(context).equals("emode"), "the rest of the word should follow, but there is " + rest(context));
		context.tryTakeScreenshot("version-command-hints");
		FakeKeyboard.type(context, "er");
		expectHints(context, "[>gamerule]", "/gamer", "more letters should make the list shorter at once");
		context.waitTicks(10);
		questions.clear();
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		expectHints(context, "[>gamerule]", "/gamerule", "the Tab key should use the word");
		FakeKeyboard.type(context, " d");
		waitForHints(context, "doDaylightCycle");
		check(questions.equals(Collections.singletonList("/gamerule d")), "the server should be asked about the next word, but was: " + questions);
		List<String> rules = hints(context);
		LOGGER.info("The game rules with a d are {}", rules);
		check(rules.size() > 5 && rules.get(0).startsWith(">d") && rules.stream().skip(1).allMatch(rule -> rule.startsWith("d")),
				"there should be the rules with a d, the first of them selected, but there are " + rules);

		// Through the list with the keys.
		FakeKeyboard.tap(context, Keyboard.KEY_DOWN);
		check(hints(context).get(1).startsWith(">"), "the second word should be selected");
		FakeKeyboard.tap(context, Keyboard.KEY_UP);
		FakeKeyboard.tap(context, Keyboard.KEY_UP);
		String last = selected(context);
		check(hints(context).indexOf(">" + last) == hints(context).size() - 1, "before the first word comes the last one, but there is " + hints(context));
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		check(text(context).equals("/gamerule " + last), "the Tab key should use the selected word, but the text is " + text(context));
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		String first = rules.get(0).substring(1);
		check(text(context).equals("/gamerule " + first), "the Tab key should go on to the next word, but the text is " + text(context));

		// Escape closes the list first and then the chat.
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiChat) && hints(context).isEmpty(), "Escape should close the list only");
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		check(context.computeOnClient(client -> client.currentScreen == null), "Escape should close the chat");

		checkHintsWithMouse(context);
		checkHintsAfterLink(context);
		checkOtherHints(context, questions);
		context.setScreen(() -> null);
		context.runOnClient(client -> client.getNetHandler().getNetworkManager().channel().pipeline().remove("version-questions"));
		context.runOnServer(server -> server.getConfigurationManager().setCommandsAllowedForAll(false));
		Settings.choose(context, Features.COMMAND_HINTS, GameVersion.VANILLA);
	}

	private static void checkHintsWithMouse(final ClientGameTestContext context) {
		// The word below the cursor is the selected one.
		context.moveCursor(0, 0);
		context.setScreen(() -> new GuiChat(""));
		FakeKeyboard.type(context, "/give @p s");
		waitForHints(context, "minecraft:saddle");
		List<String> items = hints(context);
		check(items.size() == 10, "the list should have 10 lines, but has " + items.size());
		int bottom = context.computeOnClient(client -> client.currentScreen.height) - 15;
		int x = context.computeOnClient(client -> client.fontRendererObj.getStringWidth("/give @p ") + 20);
		FakeMouse.turnWheel(context, x, bottom - 30, -1);
		check(hints(context).get(0).equals(items.get(1)), "the wheel should move the list by a line, but it is " + hints(context));
		String second = items.get(2);
		FakeMouse.click(context, x, bottom - 120 + 12 + 6);
		check(text(context).equals("/give @p " + second), "a click should use the word below it, but the text is " + text(context));
		context.setScreen(() -> null);
	}

	/** A click on a link in the chat can put a command into the field. */
	private static void checkHintsAfterLink(final ClientGameTestContext context) {
		context.setScreen(() -> new GuiChat(""));
		FakeKeyboard.type(context, "/gam");
		waitForHints(context, "gamemode");
		context.runOnClient(client -> {
			ChatComponentText link = new ChatComponentText("link");
			link.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/gamerule doF"));
			((ScreenInvoker) client.currentScreen).version$click(link);
		});
		check(hints(context).isEmpty(), "the list should not stay for another text, but there is " + hints(context));
		waitForHints(context, "doFireTick");
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		check(text(context).equals("/gamerule doFireTick"), "the Tab key should go on with the text of the link, but it is " + text(context));
		context.setScreen(() -> null);
	}

	private static void checkOtherHints(final ClientGameTestContext context, final List<String> questions) {
		questions.clear();
		String name = context.computeOnClient(client -> client.thePlayer.getName());
		context.setScreen(() -> new GuiChat(""));
		FakeKeyboard.type(context, name.substring(0, 3));
		context.waitTicks(10);
		check(questions.isEmpty(), "messages should ask nothing by themselves, but asked " + questions);
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		waitForHints(context, name);
		FakeKeyboard.tap(context, Keyboard.KEY_TAB);
		check(text(context).equals(name), "the Tab key should complete names, but the text is " + text(context));

		// Older messages come back with the arrow keys and need no list.
		context.runOnClient(client -> client.ingameGUI.getChatGUI().addToSentMessages("/gamerule doFireTick"));
		context.setScreen(() -> new GuiChat(""));
		questions.clear();
		FakeKeyboard.tap(context, Keyboard.KEY_UP);
		context.waitTicks(10);
		check(text(context).equals("/gamerule doFireTick") && questions.isEmpty(), "the message before should come back without a question, but "
				+ text(context) + " asked " + questions);

		// Nothing is asked again before the server has answered.
		context.setScreen(() -> new GuiChat(""));
		CountDownLatch pause = new CountDownLatch(1);
		context.computeOnClient(Minecraft::getIntegratedServer).addScheduledTask(() -> {
			try {
				pause.await(PAUSE_SECONDS, TimeUnit.SECONDS);
			} catch (InterruptedException e) {
				throw new AssertionError(e);
			}
		});
		FakeKeyboard.type(context, "/s");
		context.waitTicks(10);
		FakeKeyboard.type(context, "e");
		context.waitTicks(10);
		int early = questions.size();
		pause.countDown();
		waitForHints(context, "setblock");
		check(early == 1 && questions.size() == 2, "the client should wait for the answer before it asks again, but asked " + early + " and then " + questions);
	}

	/** The words of the list, the selected one with a mark. */
	private static List<String> hints(final ClientGameTestContext context) {
		return context.computeOnClient(client -> DrawnTexts.of(() -> draw(client)).stream().filter(text -> text.color == SELECTED || text.color == OTHERS)
				.map(text -> (text.color == SELECTED ? ">" : "") + text.text).collect(Collectors.toList()));
	}

	private static String selected(final ClientGameTestContext context) {
		return hints(context).stream().filter(word -> word.startsWith(">")).findFirst().map(word -> word.substring(1)).orElse("");
	}

	private static String rest(final ClientGameTestContext context) {
		return context.computeOnClient(client -> DrawnTexts.of(() -> draw(client)).stream().filter(text -> text.color == REST)
				.map(text -> text.text).findFirst().orElse(""));
	}

	private static String text(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ((GuiTextField) Internals.get(client.currentScreen, GuiChat.class, "inputField")).getText());
	}

	private static void waitForHints(final ClientGameTestContext context, final String word) {
		context.waitFor("the word " + word, client -> DrawnTexts.of(() -> draw(client)).stream().anyMatch(text -> text.text.equals(word)));
	}

	private static void expectHints(final ClientGameTestContext context, final String expected, final String text, final String message) {
		List<String> found = hints(context);
		check(found.toString().equals(expected) && text(context).equals(text), message + ", which means " + expected + " for " + text + ", but there is "
				+ found + " for " + text(context));
	}

	private static void expect(final ClientGameTestContext context, final String expected, final Function<Minecraft, Object> value, final String message) {
		String found = context.computeOnClient(client -> String.valueOf(value.apply(client)));
		check(found.equals(expected), message + ", which means " + expected + ", but there is " + found);
	}
}
