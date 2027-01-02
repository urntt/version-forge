package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.VersionTriggersGameTest.get;
import static com.urntt.version.gametest.VersionTriggersGameTest.own;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.advancement.Advancement;
import com.urntt.version.advancement.Advancements;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.toast.AdvancementToast;
import com.urntt.version.client.advancement.AdvancementsScreen;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnItems.DrawnItem;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.achievement.GuiAchievement;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S37PacketStatistics;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/** Tests what players see of advancements, the command, the data packs, and what is saved. */
final class VersionAdvancementsGameTest implements ClientGameTest {
	private static final int BUILT_IN = 49;
	/** Where 26.4.1 has the window on a screen of 427 by 240, and its inside. */
	private static final int WINDOW_X = 87;
	private static final int WINDOW_Y = 50;
	private static final int INSIDE_X = WINDOW_X + 9;
	private static final int INSIDE_Y = WINDOW_Y + 18;
	private static final int ACHIEVEMENTS_X = 213 - 50;
	private static final int NOTICE_TICKS = 3;
	/** After these, a message has come in as a whole. */
	private static final int SLIDE_TICKS = 15;
	private static final int TOAST_WIDTH = 160;
	private static final int TOAST_HEIGHT = 32;
	private static final int TOAST_EDGE = 4;
	private static final int SAME_COLOR = 2;
	private static final int DARKENING_TICKS = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		new Course(context).stand(0.5, 4, 0.5, 0.0F);
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		this.checkAchievements(context);
		check(showsHint(context), "1.8.9 should tell players to open the inventory");
		Settings.choose(context, Features.ADVANCEMENTS, GameVersion.V26_4_1);
		context.waitFor("the advancements", client -> ClientProxy.advancements().isOn());
		check(context.computeOnClient(client -> Internals.get(client.guiAchievement, GuiAchievement.class, "theAchievement") == null)
				&& !showsHint(context), "the hint to open the inventory should disappear and not come back");
		this.checkBuiltIn(context);
		this.checkEmptyScreen(context);
		this.checkNews(context);
		this.checkScreen(context);
		this.checkCommand(context);
		this.checkPacks(context);
		this.checkOthers(context);
		this.checkSaving(context);
		this.checkTurnedOff(context);
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		context.leaveWorld();
		context.waitFor("the end of the advancements", client -> !ClientProxy.advancements().isOn());
	}

	private static void expect(final ClientGameTestContext context, final String expected, final Function<Minecraft, String> actual, final String what) {
		String found = context.computeOnClient(actual::apply);
		check(found.equals(expected), what + ", so it should be " + expected + ", not " + found);
	}

	private static List<DrawnText> texts(final Minecraft client, final int mouseX, final int mouseY) {
		return DrawnTexts.of(() -> client.currentScreen.drawScreen(mouseX, mouseY, 1.0F));
	}

	/** The texts that the screen draws in {@code color}, with their places. */
	private static String texts(final Minecraft client, final int color) {
		return texts(client, 0, 0).stream().filter(text -> text.color == color)
				.map(text -> text.text + " " + Math.round(text.x) + " " + Math.round(text.y)).distinct().collect(Collectors.joining(", "));
	}

	/** The items that the screen draws, with the places of their middles. */
	private static String items(final Minecraft client) {
		return DrawnItems.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).stream().map(VersionAdvancementsGameTest::describe).distinct()
				.collect(Collectors.joining(", "));
	}

	private static String describe(final DrawnItem item) {
		Vec3 middle = ModelView.transform(item.place, 0.0, 0.0, 0.0);
		return Item.itemRegistry.getNameForObject(item.stack.getItem()).getResourcePath() + " " + Math.round(middle.xCoord) + " " + Math.round(middle.yCoord);
	}

	private static void openMenu(final ClientGameTestContext context) {
		context.setScreen(GuiIngameMenu::new);
		context.waitTick();
	}

	private static void openWithKey(final ClientGameTestContext context) {
		FakeKeyboard.tap(context, Keyboard.KEY_L);
		context.waitTicks(2);
	}

	private static void close(final ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.waitTick();
	}

	private static void give(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> player(server).inventory.addItemStackToInventory(stack));
		context.waitTicks(NOTICE_TICKS);
	}

	/** What 1.8.9 does. */
	private void checkAchievements(final ClientGameTestContext context) {
		openWithKey(context);
		expect(context, "null", client -> "" + client.currentScreen, "1.8.9 should have no key for advancements");
		openMenu(context);
		FakeMouse.click(context, ACHIEVEMENTS_X, 240 / 4 + 48 - 16 + 10);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiAchievements), "1.8.9's menu should open the achievements");
		close(context);
		context.runOnServer(server -> {
			player(server).triggerAchievement(AchievementList.openInventory);
			check(player(server).getStatFile().hasAchievementUnlocked(AchievementList.openInventory), "1.8.9 should give achievements");
		});
	}

	/** Whether a player who joins without any achievement gets the hint to open the inventory. */
	private static boolean showsHint(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			client.gameSettings.showInventoryAchievementHint = true;
			NetHandlerPlayClient connection = client.thePlayer.sendQueue;
			Internals.set(connection, NetHandlerPlayClient.class, "field_147308_k", false);
			connection.handleStatistics(new S37PacketStatistics(new HashMap<>()));
			return Internals.get(client.guiAchievement, GuiAchievement.class, "theAchievement") != null;
		});
	}

	private void checkBuiltIn(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			check(Advancements.tree().all().size() == BUILT_IN, "all advancements that come with the mod should work, but only "
					+ Advancements.tree().all().size() + " did");
			player(server).triggerAchievement(AchievementList.mineWood);
			check(!player(server).getStatFile().hasAchievementUnlocked(AchievementList.mineWood), "there should be no achievements any more");
		});
	}

	private void checkEmptyScreen(final ClientGameTestContext context) {
		openWithKey(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof AdvancementsScreen), "the key should open the advancements");
		expect(context, "Advancements 95 56", client -> texts(client, 0x404040), "the window should have a name");
		expect(context, "Advancements 178 12, There doesn't seem to be anything here... 109 120, :( 210 172",
				client -> texts(client, 0xFFFFFF), "nothing should be there yet");
		expect(context, "", VersionAdvancementsGameTest::items, "there should be no advancements yet");
		context.tryTakeScreenshot("version-advancements-empty");
		FakeKeyboard.tap(context, Keyboard.KEY_L);
		context.waitTicks(2);
		expect(context, "null", client -> "" + client.currentScreen, "the key should close the advancements");
	}

	/** What the player hears of new advancements. */
	private void checkNews(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		try (ChatRecorder chat = new ChatRecorder()) {
			give(context, new ItemStack(Blocks.crafting_table));
			context.waitForFrames(2);
			expect(context, "[]", client -> ClientProxy.toasts().visible().toString(), "a root should be no news");
			check(chat.toString().equals("[]"), "a root should not be announced, but the chat said " + chat);
			give(context, new ItemStack(Blocks.cobblestone));
			context.waitForFrames(2);
			expect(context, "[story/mine_stone]", VersionAdvancementsGameTest::toasts, "an advancement should be news");
			String name = context.computeOnClient(client -> client.thePlayer.getName());
			check(chat.toString().contains(name + " has made the advancement [Stone Age]"), "it should be announced, but the chat said " + chat);
		}
		check(PlayedSounds.takeNames(context, "ui.toast.").equals("in"), "the message should be heard");
		context.waitFor("the whole message", client -> toast(client).equals("Advancement Made! 30 7 ffff00, Stone Age 30 18 ffffff, wooden_pickaxe 283 16"));
		context.tryTakeScreenshot("version-advancements-toast");
		checkOverInventory(context);
		context.waitFor("the end of the message", client -> ClientProxy.toasts().visible().isEmpty());
		check(PlayedSounds.takeNames(context, "ui.toast.").equals("out"), "its end should be heard");
		// A challenge has a purple name and its own sound, and gives experience.
		int experience = context.computeOnServer(server -> player(server).experienceTotal);
		context.runCommand("advancement grant @p only adventure/sniper_duel");
		context.waitTicks(NOTICE_TICKS);
		context.waitFor("the challenge", client -> toast(client).equals("Challenge Complete! 30 7 ff88ff, Sniper Duel 30 18 ffffff, arrow 283 16"));
		check(PlayedSounds.takeNames(context, "ui.toast.").equals("in challenge_complete"), "a challenge should be heard");
		check(context.computeOnServer(server -> player(server).experienceTotal) == experience + 50, "a challenge should give experience");
		context.runCommand("advancement revoke @p only adventure/sniper_duel");
		context.waitFor("the end of the message", client -> ClientProxy.toasts().visible().isEmpty());
	}

	/** The message looks the same over a screen with items, after which the light is on. */
	private static void checkOverInventory(final ClientGameTestContext context) {
		context.waitTicks(SLIDE_TICKS);
		int changed = context.computeOnClient(client -> {
			ByteBuffer alone = toastPixels(client);
			client.displayGuiScreen(new GuiInventory(client.thePlayer));
			ByteBuffer over = toastPixels(client);
			client.displayGuiScreen(null);
			int different = 0;
			for (int i = 0; i < alone.capacity(); i++) {
				different += Math.abs((alone.get(i) & 0xFF) - (over.get(i) & 0xFF)) > SAME_COLOR ? 1 : 0;
			}
			return different;
		});
		check(changed == 0, changed + " colors of the message changed over the inventory");
	}

	/** What a frame shows of the first message, without its edge. */
	private static ByteBuffer toastPixels(final Minecraft client) {
		client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
		FMLCommonHandler.instance().onRenderTickEnd(1.0F);
		int scale = new ScaledResolution(client).getScaleFactor();
		int width = (TOAST_WIDTH - 2 * TOAST_EDGE) * scale;
		int height = (TOAST_HEIGHT - 2 * TOAST_EDGE) * scale;
		ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 3);
		GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
		GL11.glReadPixels(client.displayWidth - (TOAST_WIDTH - TOAST_EDGE) * scale, client.displayHeight - (TOAST_HEIGHT - TOAST_EDGE) * scale, width, height,
				GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, pixels);
		return pixels;
	}

	private static String toasts(final Minecraft client) {
		return ClientProxy.toasts().visible().stream().map(toast -> ((AdvancementToast) toast).advancement().id.getResourcePath()).collect(Collectors.toList()).toString();
	}

	/** The texts of the messages with their places in the message, and their items with their places on the screen. */
	private static String toast(final Minecraft client) {
		return Stream.concat(DrawnTexts.of(() -> ClientProxy.toasts().draw(client)).stream()
						.map(text -> String.format("%s %.0f %.0f %06x", text.text, text.x, text.y, text.color)),
				DrawnItems.of(() -> ClientProxy.toasts().draw(client)).stream().map(VersionAdvancementsGameTest::describe)).collect(Collectors.joining(", "));
	}

	private void checkScreen(final ClientGameTestContext context) {
		openMenu(context);
		check(context.computeOnClient(client -> texts(client, 0, 0).stream().anyMatch(text -> text.text.equals("Advancements"))),
				"the menu should have advancements instead of achievements");
		FakeMouse.click(context, ACHIEVEMENTS_X, 240 / 4 + 48 - 16 + 10);
		check(context.computeOnClient(client -> client.currentScreen instanceof AdvancementsScreen), "the menu should open the advancements");
		// The root, the stone age, and the two steps behind it, in the middle of the window, and no tab for a single tree.
		expect(context, "grass 173 124, wooden_pickaxe 201 124, stone_pickaxe 229 124, iron_ingot 257 124", VersionAdvancementsGameTest::items,
				"two steps ahead should be visible");
		expect(context, "Minecraft 95 56", client -> texts(client, 0x404040), "the window should have the name of the tree");
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		context.waitTicks(2);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiIngameMenu), "the menu should come back");
		close(context);

		context.runCommand("advancement grant @p everything");
		context.runCommand("advancement revoke @p only husbandry/balanced_diet");
		context.runCommand("advancement grant @p only husbandry/balanced_diet apple");
		context.waitTicks(NOTICE_TICKS);
		openWithKey(context);
		context.tryTakeScreenshot("version-advancements-story");
		check(context.computeOnClient(VersionAdvancementsGameTest::items).contains("grass "), "the story should still be open");
		this.checkTabs(context);
		this.checkScrolling(context);
		this.checkDetails(context);
		close(context);
	}

	private void checkTabs(final ClientGameTestContext context) {
		String[] names = {"Minecraft", "Nether", "The End", "Adventure", "Husbandry"};
		String icons = context.computeOnClient(VersionAdvancementsGameTest::items);
		check(icons.endsWith("grass 101 39, nether_brick 133 39, end_stone 165 39, map 197 39, hay_block 229 39"),
				"the trees should have tabs above the window, but there were " + icons);
		for (int tab = names.length - 1; tab >= 0; tab--) {
			int x = WINDOW_X + tab * 32 + 14;
			String hovered = names[tab];
			check(context.computeOnClient(client -> texts(client, x, WINDOW_Y - 14).stream().anyMatch(text -> text.text.equals(hovered) && text.y < WINDOW_Y)),
					"the tab should tell the name " + hovered);
			FakeMouse.click(context, x, WINDOW_Y - 14);
			expect(context, hovered + " 95 56", client -> texts(client, 0x404040), "the click should open the tree");
			context.tryTakeScreenshot("version-advancements-" + tab);
		}
	}

	/** The place of the first item, which is the root's. */
	private static String root(final Minecraft client) {
		return items(client).split(", ")[0];
	}

	private void checkScrolling(final ClientGameTestContext context) {
		FakeMouse.click(context, WINDOW_X + 3 * 32 + 14, WINDOW_Y - 14);
		int[] before = place(context.computeOnClient(VersionAdvancementsGameTest::root));
		FakeMouse.turnWheel(context, 200, 120, -1);
		int[] after = place(context.computeOnClient(VersionAdvancementsGameTest::root));
		check(after[0] == before[0] && after[1] < before[1] && after[1] >= before[1] - 16,
				"the wheel should move the tree up by 16 pixels at most, but it went from " + before[1] + " to " + after[1]);
		for (int turn = 0; turn < 10; turn++) {
			FakeMouse.turnWheel(context, 200, 120, 1);
		}
		int[] top = place(context.computeOnClient(VersionAdvancementsGameTest::root));
		FakeMouse.turnWheel(context, 200, 120, 1);
		check(place(context.computeOnClient(VersionAdvancementsGameTest::root))[1] == top[1], "the tree should stop at its edge");
		FakeMouse.drag(context, 200, 150, 130, 110);
		int[] dragged = place(context.computeOnClient(VersionAdvancementsGameTest::root));
		// The first movement only takes hold of the tree.
		check(dragged[1] == top[1] - 20, "dragging should move the tree by 20 pixels, but it went from " + top[1] + " to " + dragged[1]);
	}

	private static int[] place(final String item) {
		String[] parts = item.split(" ");
		return new int[] {Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
	}

	private void checkDetails(final ClientGameTestContext context) {
		FakeMouse.click(context, WINDOW_X + 4 * 32 + 14, WINDOW_Y - 14);
		String diet = context.computeOnClient(client -> DrawnItems.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).stream()
				.filter(item -> item.stack.getItem() == Items.apple).map(VersionAdvancementsGameTest::describe).findFirst().get());
		int[] place = place(diet);
		context.moveCursor(place[0], place[1]);
		context.waitTicks(DARKENING_TICKS);
		context.tryTakeScreenshot("version-advancements-details");
		expect(context, "Husbandry A Balanced Diet 1/32 Eat everything that is edible, even if it's not good for you", client -> texts(client, 0, 0).stream()
				.map(text -> text.text).filter(text -> !text.equals("Done") && !text.equals("Advancements")).collect(Collectors.joining(" ")),
				"the advancement under the mouse should be explained");
		context.moveCursor(0, 0);
		context.waitTicks(2);
		check(context.computeOnClient(client -> texts(client, 0, 0).stream().noneMatch(text -> text.text.contains("Diet"))),
				"the details should disappear again");
	}

	private static void expectReply(final ClientGameTestContext context, final String command, final String reply) {
		String answer = reply(context, command);
		check(answer.contains(reply), "/" + command + " should answer \"" + reply + "\", not " + answer);
	}

	private static String reply(final ClientGameTestContext context, final String command) {
		try (ChatRecorder chat = new ChatRecorder()) {
			context.sendChat("/" + command);
			GameRuleValues.waitForAnswer(context, 2);
			return chat.toString();
		}
	}

	private void checkCommand(final ClientGameTestContext context) {
		context.runOnServer(server -> server.getConfigurationManager().setCommandsAllowedForAll(true));
		String name = context.computeOnClient(client -> client.thePlayer.getName());
		expectReply(context, "advancement revoke " + name + " everything", "Revoked " + BUILT_IN + " advancements from " + name);
		// Where the player is counts once a second, which may have been just now.
		String none = "Couldn't revoke " + BUILT_IN + " advancements from " + name;
		if (!reply(context, "advancement revoke " + name + " everything").contains(none)) {
			expectReply(context, "advancement revoke " + name + " everything", none);
		}
		expectReply(context, "advancement grant @p only story/root", "Granted the advancement [Minecraft] to " + name);
		expectReply(context, "advancement grant @p only story/root", "Couldn't grant advancement [Minecraft] to " + name);
		expectReply(context, "advancement grant @p until story/iron_tools", "Granted 5 advancements to " + name);
		context.runOnServer(server -> check(own(server).isDone(get("story/smelt_iron")) && !own(server).isDone(get("story/mine_diamond"))
				&& !own(server).isDone(get("story/lava_bucket")), "everything before should be done"));
		expectReply(context, "advancement revoke @p from story/smelt_iron", "Revoked 12 advancements from " + name);
		context.runOnServer(server -> check(own(server).isDone(get("story/upgrade_tools")) && !own(server).isDone(get("story/smelt_iron"))
				&& !own(server).isDone(get("story/iron_tools")), "everything behind should be revoked"));
		expectReply(context, "advancement grant @p through story/smelt_iron", "Granted 15 advancements to " + name);
		expectReply(context, "advancement grant @p only adventure/kill_all_mobs creeper", "Granted criterion 'creeper' of advancement [Monsters Hunted] to " + name);
		expectReply(context, "advancement grant @p only adventure/kill_all_mobs pig", "The advancement [Monsters Hunted] does not contain the criterion 'pig'");
		expectReply(context, "advancement grant @p only story/nothing", "There is no advancement story/nothing");
		expectReply(context, "advancement grant", "Usage: /advancement <grant | revoke>");
		context.runOnServer(server -> {
			String completed = server.getCommandManager().getTabCompletionOptions(player(server), "advancement grant @p only story/s",
					player(server).getPosition()).toString();
			check(completed.equals("[minecraft:story/shiny_gear, minecraft:story/smelt_iron]"), "names should be completed, not " + completed);
		});
		context.waitForFrames(2);
	}

	private void checkPacks(final ClientGameTestContext context) {
		LogWatch.expect("^The advancement test:newer does not work here: .* has no item trident");
		LogWatch.expect("^The advancement test:broken is malformed");
		LogWatch.expect("^The advancement test:lost is behind test:newer");
		context.runOnServer(server -> {
			VersionTriggersGameTest.write(server, "pack.mcmeta", "{'pack': {'pack_format': 1, 'description': ''}}");
			VersionTriggersGameTest.write(server, "data/test/advancements/dirt.json", "{'display': {'icon': {'item': 'minecraft:dirt'}, 'title': 'Dirty', "
					+ "'description': {'text': 'Get dirt'}, 'background': 'minecraft:textures/blocks/dirt.png', 'frame': 'goal'}, "
					+ "'criteria': {'dirt': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ['dirt']}]}}}, "
					+ "'rewards': {'experience': 7}}");
			VersionTriggersGameTest.write(server, "data/test/advancements/hidden.json", "{'parent': 'test:dirt', 'display': {'icon': {'id': 'gravel'}, "
					+ "'title': 'Hidden', 'description': '', 'hidden': true}, 'criteria': {'done': {'trigger': 'impossible'}}}");
			VersionTriggersGameTest.write(server, "data/test/advancements/newer.json",
					"{'criteria': {'done': {'trigger': 'inventory_changed', 'conditions': {'items': [{'items': 'trident'}]}}}}");
			VersionTriggersGameTest.write(server, "data/test/advancements/broken.json", "{");
			VersionTriggersGameTest.write(server, "data/test/advancements/lost.json", "{'parent': 'test:newer', 'criteria': {'done': {'trigger': 'tick'}}}");
			VersionTriggersGameTest.write(server, "data/minecraft/advancements/story/root.json", "{'display': {'icon': {'id': 'sand'}, 'title': 'Other', "
					+ "'description': '', 'background': 'gui/advancements/backgrounds/end'}, 'criteria': {'other': {'trigger': 'impossible'}}}");
		});
		expectReply(context, "reload", "Reloading!");
		context.waitTicks(NOTICE_TICKS);
		context.runOnServer(server -> {
			List<String> found = Advancements.tree().all().stream().map(Advancement::id).filter(id -> id.getResourceDomain().equals("test"))
					.map(ResourceLocation::getResourcePath).sorted().collect(Collectors.toList());
			check(found.toString().equals("[dirt, hidden]"), "only what works should be there, not " + found);
			check(!own(server).isDone(get("story/root")) && own(server).isDone(get("story/mine_stone")), "a pack should replace what comes with the mod");
		});
		context.runOnClient(client -> ClientProxy.toasts().reset());
		int experience = context.computeOnServer(server -> player(server).experienceTotal);
		give(context, new ItemStack(Blocks.dirt));
		check(context.computeOnServer(server -> player(server).experienceTotal) == experience + 7, "the pack's advancement should give experience");
		context.waitFor("the goal", client -> toast(client).contains("Goal Reached! 30 7 ffff00, Dirty 30 18 ffffff"));
		openWithKey(context);
		FakeMouse.click(context, WINDOW_X + 14, WINDOW_Y - 14);
		context.tryTakeScreenshot("version-advancements-pack");
		String items = context.computeOnClient(VersionAdvancementsGameTest::items);
		check(items.contains("sand ") && !items.contains("gravel "), "the hidden one should not be visible, and the other root should, but there were " + items);
		close(context);
		context.runCommand("advancement grant @p only test:hidden");
		context.waitFor("news about the hidden one", client -> toasts(client).contains("hidden"));
	}

	/** Players whose client does not have the mod keep what 1.8.9 has. */
	private void checkOthers(final ClientGameTestContext context) {
		int id = SecondPlayer.join(context, other -> other.setPosition(3.5, 4.0, 3.5));
		context.runOnServer(server -> {
			check(!Advancements.of(SecondPlayer.get(server, id)).isPresent(), "a player without the mod should have no advancements");
			SecondPlayer.get(server, id).triggerAchievement(AchievementList.openInventory);
			check(SecondPlayer.get(server, id).getStatFile().hasAchievementUnlocked(AchievementList.openInventory),
					"a player without the mod should have achievements");
		});
		SecondPlayer.leave(context, id);
	}

	private void checkSaving(final ClientGameTestContext context) {
		context.runCommand("advancement grant @p only adventure/kill_all_mobs zombie");
		context.waitTicks(NOTICE_TICKS);
		File file = context.computeOnServer(server -> VersionTriggersGameTest.inWorld(server, "advancements/" + player(server).getUniqueID() + ".json"));
		context.reopenWorld();
		context.waitFor("the advancements", client -> ClientProxy.advancements().isOn());
		context.waitTicks(NOTICE_TICKS);
		context.runOnServer(server -> {
			check(own(server).isDone(get("story/smelt_iron")) && !own(server).isDone(get("nether/root")), "what is done should be saved");
			check(!own(server).grant(player(server), get("adventure/kill_all_mobs"), "zombie"), "a part should be saved, too");
		});
		expect(context, "[]", VersionAdvancementsGameTest::toasts, "what was done before should be no news");
		JsonObject saved;
		try {
			saved = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		String iron = saved.getAsJsonObject("minecraft:story/smelt_iron").toString();
		check(iron.matches("\\{\"criteria\":\\{\"iron\":\"\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d [+-]\\d{4}\"\\},\"done\":true\\}"),
				"the file should look as in newer versions, not " + iron);
	}

	private void checkTurnedOff(final ClientGameTestContext context) {
		Settings.choose(context, Features.ADVANCEMENTS, GameVersion.V1_8_9);
		context.waitFor("the end of the advancements", client -> !ClientProxy.advancements().isOn());
		context.runOnServer(server -> {
			player(server).triggerAchievement(AchievementList.mineWood);
			check(player(server).getStatFile().hasAchievementUnlocked(AchievementList.mineWood), "the achievements should come back");
		});
	}
}
