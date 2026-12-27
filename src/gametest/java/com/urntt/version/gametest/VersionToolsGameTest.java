package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.debug.ModeSwitcherScreen;
import com.urntt.version.client.hud.SavedHotbars;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.Subtitles;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import com.urntt.version.gametest.DrawnVertices.Batch;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Boss bars, the size of the interface, what F3 does with other keys, saved hotbars, and subtitles. */
final class VersionToolsGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos CHEST = new BlockPos(8, GROUND, 4);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("tp @p 8.5 " + GROUND + " 2.5 0 35");
		checkBossBars(context);
		checkGuiScale(context);
		checkDebugScreen(context);
		checkChunkBorders(context);
		checkCopies(context);
		checkCrashKeys(context);
		checkHelp(context);
		checkModeSwitcher(context);
		checkSavedHotbars(context);
		checkSubtitles(context);
		context.leaveWorld();
	}

	// Boss bars

	private static void checkBossBars(final ClientGameTestContext context) {
		List<String> older = context.computeOnClient(VersionToolsGameTest::drawBosses);
		LOGGER.info("In 1.8.9, three bosses have {}", older);
		check(older.equals(Collections.singletonList("Second at 2")), "1.8.9 should draw one bar, but drew " + older);
		Settings.choose(context, Features.BOSS_BARS, GameVersion.V26_4_1);
		List<String> newer = context.computeOnClient(VersionToolsGameTest::drawBosses);
		LOGGER.info("In 26.4.1, three bosses have {}", newer);
		check(newer.equals(Arrays.asList("First at 3", "purple_background 182 at 12", "purple_progress 91 at 12",
				"Second at 22", "purple_background 182 at 31", "purple_progress 1 at 31", "Third at 41", "pink_background 182 at 50",
				"pink_progress 182 at 50")), "26.4.1 should draw three bars, but drew " + newer);

		// A mod or a server's trick that only has a bar, no boss.
		List<String> lone = context.computeOnClient(client -> {
			BossStatus.bossName = "Alone";
			BossStatus.healthScale = 1.0F;
			BossStatus.statusBarTime = 100;
			return drawBars(client);
		});
		check(lone.equals(Collections.singletonList("Alone at 2")), "a bar without a boss should stay, but there is " + lone);
		context.runOnClient(client -> BossStatus.statusBarTime = 0);
		check(context.computeOnClient(VersionToolsGameTest::drawBars).isEmpty(), "there should be no bar without a boss");

		// How long a bar takes to follow the health.
		List<Integer> widths = context.computeOnClient(client -> {
			EntityWither wither = wither(client, "Slow", 300.0F, 1);
			List<Integer> drawn = new ArrayList<>();
			drawn.add(progress(client));
			wither.setHealth(150.0F);
			drawn.add(progress(client));
			sleep(50L);
			drawn.add(progress(client));
			sleep(100L);
			drawn.add(progress(client));
			client.theWorld.removeEntity(wither);
			return drawn;
		});
		LOGGER.info("When a boss loses half of its health, its bar is {} pixels long", widths);
		check(widths.get(0) == 182 && widths.get(1) >= 180 && widths.get(2) > 95 && widths.get(2) < 180 && widths.get(3) == 91,
				"the bar should take a tenth of a second, but was " + widths);

		context.runOnClient(client -> {
			wither(client, "First", 150.0F, 10);
			wither(client, "Second", 60.0F, 14);
		});
		context.takeScreenshot("version-boss-bars");
		context.runOnClient(client -> client.theWorld.loadedEntityList.stream().filter(IBossDisplayData.class::isInstance)
				.collect(Collectors.toList()).forEach(client.theWorld::removeEntity));
		context.waitTick();
		Settings.choose(context, Features.BOSS_BARS, GameVersion.VANILLA);
	}

	private static EntityWither wither(final Minecraft client, final String name, final float health, final int distance) {
		EntityWither wither = new EntityWither(client.theWorld);
		wither.setCustomNameTag(name);
		wither.setPosition(8.5, GROUND, distance);
		wither.setHealth(health);
		client.theWorld.addEntityToWorld(-distance - 1, wither);
		return wither;
	}

	/** The bars of two withers and a dragon, of which 1.8.9 has drawn the second last. */
	private static List<String> drawBosses(final Minecraft client) {
		EntityWither first = wither(client, "First", 150.0F, 1);
		EntityWither second = wither(client, "Second", 1.0F, 2);
		EntityDragon third = new EntityDragon(client.theWorld);
		third.setCustomNameTag("Third");
		client.theWorld.addEntityToWorld(-9, third);
		BossStatus.setBossStatus(second, false);
		try {
			return drawBars(client);
		} finally {
			Arrays.asList(first, second, third).forEach(client.theWorld::removeEntity);
			BossStatus.statusBarTime = 0;
		}
	}

	private static int progress(final Minecraft client) {
		return drawBars(client).stream().filter(bar -> bar.contains("_progress")).mapToInt(bar -> Integer.parseInt(bar.split(" ")[1]))
				.findFirst().orElse(0);
	}

	/** The mod's bars with their widths, and the names that are written, from the top down. */
	private static List<String> drawBars(final Minecraft client) {
		List<String> bars = new ArrayList<>();
		List<DrawnText> texts = new ArrayList<>();
		for (Batch batch : DrawnVertices.batches(() -> texts.addAll(DrawnTexts.of(() -> Internals.call(
				Internals.method(GuiIngameForge.class, "renderBossHealth"), client.ingameGUI))))) {
			for (String name : new String[] {"purple_background", "purple_progress", "pink_background", "pink_progress"}) {
				if (isFrom(client, batch, "sprites/boss_bar/" + name)) {
					bars.add(name + " " + Math.round(right(batch) - left(batch)) + " at " + Math.round(top(batch)));
				}
			}
		}
		texts.forEach(text -> bars.add(text.text + " at " + Math.round(text.y)));
		bars.sort(Comparator.comparingInt(bar -> Integer.parseInt(bar.substring(bar.lastIndexOf(' ') + 1))));
		return bars;
	}

	static boolean isFrom(final Minecraft client, final Batch batch, final String texture) {
		ResourceLocation location = new ResourceLocation(VersionMod.MOD_ID, "textures/gui/" + texture + ".png");
		return client.getTextureManager().getTexture(location) != null
				&& client.getTextureManager().getTexture(location).getGlTextureId() == batch.state.texture;
	}

	static float left(final Batch batch) {
		return (float) batch.vertices.stream().mapToDouble(vertex -> vertex.x).min().getAsDouble();
	}

	static float right(final Batch batch) {
		return (float) batch.vertices.stream().mapToDouble(vertex -> vertex.x).max().getAsDouble();
	}

	static float top(final Batch batch) {
		return (float) batch.vertices.stream().mapToDouble(vertex -> vertex.y).min().getAsDouble();
	}

	// The size of the interface

	private static void checkGuiScale(final ClientGameTestContext context) {
		String older = scales(context);
		Settings.choose(context, Features.GUI_SCALE, GameVersion.V26_4_1);
		String newer = scales(context);
		LOGGER.info("The button for the size of the interface goes through {} in 1.8.9 and {} in 26.4.1", older, newer);
		check(older.equals("Auto 4, Small 1, Normal 2, Large 3, Auto 4, Large 3"), "1.8.9 should offer three sizes, but offers " + older);
		check(newer.equals("Auto 4, 1 1, 2 2, 3 3, 4 4, Auto 4, 4 4"), "26.4.1 should offer every size, but offers " + newer);

		context.switchLanguage("zh_CN");
		int[] sizes = inLargeWindow(context, client -> {
			client.gameSettings.guiScale = 3;
			int odd = new ScaledResolution(client).getScaleFactor();
			client.gameSettings.forceUnicodeFont = true;
			int even = new ScaledResolution(client).getScaleFactor();
			client.gameSettings.forceUnicodeFont = false;
			Settings.chooseNow(Features.GUI_SCALE, GameVersion.VANILLA);
			int inOlder = new ScaledResolution(client).getScaleFactor();
			return new int[] {inOlder, odd, even};
		});
		LOGGER.info("In Chinese, the size 3 is {} in 1.8.9, {} in 26.4.1, and {} with the Unicode font for every language",
				sizes[0], sizes[1], sizes[2]);
		check(Arrays.equals(sizes, new int[] {2, 3, 2}), "in Chinese, the size 3 is " + Arrays.toString(sizes));

		// An open screen follows when the feature changes how large it is.
		context.setScreen(() -> new GuiScreen() {
		});
		int[] widths = inLargeWindow(context, client -> {
			ScaledResolution screen = new ScaledResolution(client);
			client.currentScreen.setWorldAndResolution(client, screen.getScaledWidth(), screen.getScaledHeight());
			int before = client.currentScreen.width;
			Settings.chooseNow(Features.GUI_SCALE, GameVersion.V26_4_1);
			return new int[] {before, client.currentScreen.width};
		});
		check(Arrays.equals(widths, new int[] {800, 534}), "the screen should follow the size, but was " + Arrays.toString(widths) + " wide");
		context.setScreen(() -> null);
		context.switchLanguage("en_US");
		context.runOnClient(client -> {
			Settings.chooseNow(Features.GUI_SCALE, GameVersion.VANILLA);
			client.gameSettings.guiScale = 0;
			client.gameSettings.saveOptions();
		});
	}

	/** The labels of the button and how large the interface is. */
	private static String scales(final ClientGameTestContext context) {
		return inLargeWindow(context, client -> {
			GameSettings settings = client.gameSettings;
			settings.guiScale = 0;
			List<String> scales = new ArrayList<>();
			do {
				scales.add(scale(client));
				settings.setOptionValue(GameSettings.Options.GUI_SCALE, 1);
			} while (settings.guiScale != 0);
			scales.add(scale(client));
			settings.setOptionValue(GameSettings.Options.GUI_SCALE, -1);
			scales.add(scale(client));
			settings.guiScale = 0;
			return String.join(", ", scales);
		});
	}

	/** Lets the game believe that its window has room for four sizes. */
	private static <T> T inLargeWindow(final ClientGameTestContext context, final Function<Minecraft, T> action) {
		return context.computeOnClient(client -> {
			int width = client.displayWidth;
			int height = client.displayHeight;
			client.displayWidth = 1600;
			client.displayHeight = 1000;
			try {
				return action.apply(client);
			} finally {
				client.displayWidth = width;
				client.displayHeight = height;
			}
		});
	}

	private static String scale(final Minecraft client) {
		String label = client.gameSettings.getKeyBinding(GameSettings.Options.GUI_SCALE);
		check(label.startsWith("GUI Scale: "), "the button says " + label);
		return label.substring("GUI Scale: ".length()) + " " + new ScaledResolution(client).getScaleFactor();
	}

	// F3

	private static void checkDebugScreen(final ClientGameTestContext context) {
		String older = debugScreen(context);
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.V26_4_1);
		String newer = debugScreen(context);
		LOGGER.info("The debug screen after pressing and releasing F3, twice, and then after F3 with H and with G: {} in 1.8.9, {} in 26.4.1",
				older, newer);
		check(older.equals("shown shown, hidden hidden, shown shown, hidden hidden, shown chart shown chart, hidden hidden"),
				"in 1.8.9, F3 should work when it is pressed, but the screen is " + older);
		check(newer.equals("hidden shown, shown hidden, hidden hidden, hidden hidden, hidden shown chart, shown chart hidden"),
				"in 26.4.1, F3 should work when it is released, but the screen is " + newer);

		// A screen that opens while F3 is held does not swallow its release.
		FakeKeyboard.press(context, Keyboard.KEY_F3);
		context.setScreen(() -> new GuiScreen() {
		});
		FakeKeyboard.release(context, Keyboard.KEY_F3);
		check(isDebugShown(context), "releasing F3 in a screen should show the debug screen");
		context.setScreen(() -> null);
		FakeKeyboard.tap(context, Keyboard.KEY_F3);
		check(!isDebugShown(context), "the debug screen should be hidden again");
		// It showed the chunk borders above.
		combine(context, Keyboard.KEY_G);
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
	}

	private static String debugScreen(final ClientGameTestContext context) {
		List<String> states = new ArrayList<>();
		for (int[] keys : new int[][] {{}, {}, {Keyboard.KEY_H}, {Keyboard.KEY_G}, {}, {}}) {
			if (states.size() == 4) {
				FakeKeyboard.press(context, Keyboard.KEY_LSHIFT);
			}
			FakeKeyboard.press(context, Keyboard.KEY_F3);
			String pressed = debugState(context);
			for (int key : keys) {
				FakeKeyboard.tap(context, key);
			}
			FakeKeyboard.release(context, Keyboard.KEY_LSHIFT);
			FakeKeyboard.release(context, Keyboard.KEY_F3);
			states.add(pressed + " " + debugState(context));
		}
		context.runOnClient(client -> client.gameSettings.advancedItemTooltips = false);
		return String.join(", ", states);
	}

	private static String debugState(final ClientGameTestContext context) {
		return context.computeOnClient(client -> !client.gameSettings.showDebugInfo ? "hidden"
				: client.gameSettings.showDebugProfilerChart ? "shown chart" : "shown");
	}

	private static boolean isDebugShown(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gameSettings.showDebugInfo);
	}

	private static void checkChunkBorders(final ClientGameTestContext context) {
		combine(context, Keyboard.KEY_G);
		check(borders(context).isEmpty(), "1.8.9 should draw no chunk borders");
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.V26_4_1);
		check(borders(context).isEmpty(), "F3 and G should not have done anything in 1.8.9");
		forgetChat(context);
		combine(context, Keyboard.KEY_G);
		List<String> borders = borders(context);
		LOGGER.info("The chunk borders are {}", borders);
		// 16 pillars of the neighbors and 4 of the chunk, 17 rings; 28 pillars and 129 rings; one section.
		check(borders.equals(Arrays.asList("88 lines 4 wide from -16 0 -16 to 32 256 32", "544 lines 1 wide from 0 0 0 to 16 256 16",
				"12 lines 1 wide from 0 0 0 to 16 16 16 through everything")), "the chunk borders should not be " + borders);
		context.runCommand("tp @p 8.5 " + (GROUND + 30) + " 2.5 0 35");
		context.takeScreenshot("version-chunk-borders");
		context.runCommand("tp @p 8.5 " + GROUND + " 2.5 0 35");
		context.runCommand("gamerule reducedDebugInfo true");
		context.waitFor("less debug information", client -> client.thePlayer.hasReducedDebug());
		check(borders(context).isEmpty(), "there should be no chunk borders with less debug information");
		combine(context, Keyboard.KEY_G);
		context.runCommand("gamerule reducedDebugInfo false");
		context.waitFor("all debug information", client -> !client.thePlayer.hasReducedDebug());
		check(!borders(context).isEmpty(), "F3 and G should do nothing with less debug information");
		combine(context, Keyboard.KEY_G);
		check(borders(context).isEmpty(), "F3 and G should hide the chunk borders again");
		expectChat(context, "[Debug]: Chunk borders: hidden", "[Debug]: Chunk borders: shown");
		// Its key does nothing else together with F3.
		context.runOnClient(client -> client.gameSettings.keyBindInventory.setKeyCode(Keyboard.KEY_G));
		context.runOnClient(client -> KeyBinding.resetKeyBindingArrayAndHash());
		combine(context, Keyboard.KEY_G);
		check(context.computeOnClient(client -> client.currentScreen == null), "F3 and G should not open the inventory");
		combine(context, Keyboard.KEY_G);
		context.runOnClient(client -> client.gameSettings.keyBindInventory.setKeyCode(Keyboard.KEY_E));
		context.runOnClient(client -> KeyBinding.resetKeyBindingArrayAndHash());
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
	}

	/** Each group of lines that is drawn after the world, relative to the chunk's corner. */
	private static List<String> borders(final ClientGameTestContext context) {
		return context.computeOnClient(client -> DrawnVertices.batches(() -> {
			// As it is while the game draws the world.
			GlStateManager.enableDepth();
			MinecraftForge.EVENT_BUS.post(new RenderWorldLastEvent(client.renderGlobal, 1.0F));
		})
				.stream().map(batch -> String.format(Locale.ROOT, "%d lines %.0f wide from %.0f %.0f %.0f to %.0f %.0f %.0f%s", batch.vertices.size() / 2,
						batch.state.lineWidth, left(batch), top(batch), batch.vertices.stream().mapToDouble(vertex -> vertex.z).min().getAsDouble(),
						right(batch), batch.vertices.stream().mapToDouble(vertex -> vertex.y).max().getAsDouble(),
						batch.vertices.stream().mapToDouble(vertex -> vertex.z).max().getAsDouble(), batch.state.hasDepth ? "" : " through everything"))
				.collect(Collectors.toList()));
	}

	private static void combine(final ClientGameTestContext context, final int key) {
		FakeKeyboard.press(context, Keyboard.KEY_F3);
		FakeKeyboard.tap(context, key);
		FakeKeyboard.release(context, Keyboard.KEY_F3);
		context.runOnClient(client -> client.gameSettings.showDebugInfo = false);
	}

	private static void checkCopies(final ClientGameTestContext context) {
		context.runCommand("setblock 8 " + GROUND + " 4 chest 2");
		context.runOnServer(server -> {
			TileEntityChest chest = (TileEntityChest) server.worldServers[0].getTileEntity(CHEST);
			chest.setInventorySlotContents(3, new ItemStack(Items.apple, 2));
		});
		context.waitFor("the chest under the crosshair", client -> CHEST.equals(client.objectMouseOver.getBlockPos()));
		clear(context);
		combine(context, Keyboard.KEY_C);
		combine(context, Keyboard.KEY_I);
		check(clipboard(context).equals("nothing"), "1.8.9 should copy nothing, but copied " + clipboard(context));

		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.V26_4_1);
		forgetChat(context);
		combine(context, Keyboard.KEY_C);
		String location = clipboard(context);
		check(location.equals("/tp 8.50 4.00 2.50 0.00 35.00"), "F3 and C copied " + location);
		context.runOnClient(client -> client.thePlayer.rotationYaw = 120.0F);
		context.runCommand("tp @p " + location.substring("/tp ".length()));
		context.waitFor("the player to look as before", client -> client.thePlayer.rotationYaw == 0.0F);
		context.waitFor("the chest under the crosshair", client -> CHEST.equals(client.objectMouseOver.getBlockPos()));

		combine(context, Keyboard.KEY_I);
		String block = clipboard(context);
		FakeKeyboard.press(context, Keyboard.KEY_LSHIFT);
		combine(context, Keyboard.KEY_I);
		FakeKeyboard.release(context, Keyboard.KEY_LSHIFT);
		String clientBlock = clipboard(context);
		LOGGER.info("F3 and I copy {} and with shift {}", block, clientBlock);
		check(block.equals("/setblock 8 4 4 minecraft:chest 2 replace {Items:[0:{Slot:3b,id:\"minecraft:apple\",Count:2b,Damage:0s}],Lock:\"\"}"),
				"F3 and I copied " + block);
		check(clientBlock.equals("/setblock 8 4 4 minecraft:chest 2 replace {Items:[],Lock:\"\"}"), "F3, shift, and I copied " + clientBlock);
		context.runCommand("setblock 8 4 4 stone");
		context.runCommand(block.substring(1));
		int apples = context.computeOnServer(server -> ((TileEntityChest) server.worldServers[0].getTileEntity(CHEST)).getStackInSlot(3).stackSize);
		check(apples == 2, "the copied command should bring back the apples");
		context.runCommand("setblock 8 4 4 stone");
		context.waitFor("the stone", client -> client.theWorld.getBlockState(CHEST).getBlock() == Blocks.stone);
		combine(context, Keyboard.KEY_I);
		check(clipboard(context).equals("/setblock 8 4 4 minecraft:stone 0 replace"), "F3 and I copied " + clipboard(context));
		context.runCommand("setblock 8 4 4 air");

		context.runCommand("execute @p ~ ~ ~ summon ArmorStand 8.5 4 4.5 {CustomName:\"Copy\",Small:0b}");
		context.waitFor("the armor stand under the crosshair", client -> client.objectMouseOver.entityHit instanceof EntityArmorStand);
		combine(context, Keyboard.KEY_I);
		String entity = clipboard(context);
		LOGGER.info("F3 and I copy {}", entity);
		check(entity.startsWith("/summon ArmorStand 8.50 4.00 4.50 {") && entity.contains("CustomName:\"Copy\"") && !entity.contains("UUID")
				&& !entity.contains("Pos:"), "F3 and I copied " + entity);
		context.runCommand("kill @e[type=ArmorStand]");
		context.runCommand("execute @p ~ ~ ~ " + entity.substring(1));
		context.runCommand("kill @e[type=ArmorStand,name=Copy]");
		context.waitFor("no armor stand", client -> client.objectMouseOver.entityHit == null);
		expectChat(context, "[Debug]: Copied the entity with the server's data", "[Debug]: Copied the block with the server's data",
				"[Debug]: Copied the block with the client's data", "[Debug]: Copied the block with the server's data",
				"[Debug]: Copied your location as a /tp command");
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
	}

	private static void clear(final ClientGameTestContext context) {
		context.runOnClient(client -> GuiScreen.setClipboardString("nothing"));
	}

	/** After the integrated server had time to answer. */
	private static String clipboard(final ClientGameTestContext context) {
		context.computeOnServer(server -> null);
		context.waitForScheduledTasks();
		return context.computeOnClient(client -> GuiScreen.getClipboardString());
	}

	private static void forgetChat(final ClientGameTestContext context) {
		context.runOnClient(client -> client.ingameGUI.getChatGUI().clearChatMessages());
	}

	/** What the mod has written to the chat since it was cleared, the last line first. */
	private static List<String> chat(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<?> lines = (List<?>) Internals.get(client.ingameGUI.getChatGUI(), GuiNewChat.class, "chatLines");
			return lines.stream().map(line -> ((ChatLine) line).getChatComponent().getUnformattedText())
					.filter(line -> line.startsWith("[Debug]: ")).collect(Collectors.toList());
		});
	}

	private static void expectChat(final ClientGameTestContext context, final String... lines) {
		check(chat(context).equals(Arrays.asList(lines)), "the chat should say " + Arrays.toString(lines) + ", but says " + chat(context));
	}

	/** Held F3 and C crash the game in both versions, but only after 10 seconds in 26.4.1, not after the 6 of 1.8.9. */
	private static void checkCrashKeys(final ClientGameTestContext context) {
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.V26_4_1);
		forgetChat(context);
		FakeKeyboard.press(context, Keyboard.KEY_F3);
		FakeKeyboard.press(context, Keyboard.KEY_C);
		sleep(6_500L, context);
		FakeKeyboard.release(context, Keyboard.KEY_C);
		FakeKeyboard.release(context, Keyboard.KEY_F3);
		List<String> lines = chat(context);
		LOGGER.info("Holding F3 and C for 6.5 seconds says {}", lines);
		check(lines.size() == 7 && lines.get(6).equals("[Debug]: Copied your location as a /tp command")
				&& lines.get(5).equals("[Debug]: F3 + C are held. The game will crash unless you release them.")
				&& lines.get(4).equals("[Debug]: Crashing in 8...") && lines.get(0).equals("[Debug]: Crashing in 4..."), "the chat says " + lines);
		sleep(1_500L, context);
		check(chat(context).size() == 7, "the countdown should stop when the keys are released");
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
	}

	/** Lets the game run for some time, however long its ticks take. */
	private static void sleep(final long millis, final ClientGameTestContext context) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) {
			context.waitTick();
		}
	}

	private static void sleep(final long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
	}

	/** The list of what F3 does: only what works right now. */
	private static void checkHelp(final ClientGameTestContext context) {
		forgetChat(context);
		combine(context, Keyboard.KEY_Q);
		check(help(context).isEmpty(), "1.8.9 has no list, but says " + help(context));
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.V26_4_1);
		combine(context, Keyboard.KEY_Q);
		String withoutModes = help(context);
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.V26_4_1);
		forgetChat(context);
		combine(context, Keyboard.KEY_Q);
		String all = help(context);
		context.runOnClient(client -> client.gameSettings.reducedDebugInfo = true);
		forgetChat(context);
		combine(context, Keyboard.KEY_Q);
		String reduced = help(context);
		context.runOnClient(client -> client.gameSettings.reducedDebugInfo = false);
		LOGGER.info("F3 and Q list {}, without the game mode switcher {}, and with reduced debug info {}", all, withoutModes, reduced);
		check(all.equals("A B C D F G H I N P Q T F4") && withoutModes.equals("A B C D F G H I P Q T") && reduced.equals("A B D F H N P Q T F4"),
				"F3 and Q should list what works, but list " + all + ", " + withoutModes + ", and " + reduced);
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.VANILLA);
		Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
	}

	/** The keys of the lines in the chat, the first line first. */
	private static String help(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<String> lines = ((List<?>) Internals.get(client.ingameGUI.getChatGUI(), GuiNewChat.class, "chatLines")).stream()
					.map(line -> ((ChatLine) line).getChatComponent().getUnformattedText()).collect(Collectors.toList());
			check(lines.isEmpty() || lines.get(lines.size() - 1).equals("[Debug]: Key bindings:"), "the list should have a title, but the chat has " + lines);
			Collections.reverse(lines);
			return lines.stream().skip(1).map(line -> line.replaceAll("^F3 \\+ (\\w+) = \\w.*$", "$1")).collect(Collectors.joining(" "));
		});
	}

	// F3 and F4

	private static void checkModeSwitcher(final ClientGameTestContext context) {
		combine(context, Keyboard.KEY_F4);
		check(context.computeOnClient(client -> client.currentScreen == null), "1.8.9 has no game mode switcher");
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.V26_4_1);
		boolean usesShader = usesShader(context);

		// The world does not allow commands.
		forgetChat(context);
		combine(context, Keyboard.KEY_F4);
		check(context.computeOnClient(client -> client.currentScreen == null), "the game mode switcher should not open without permission");
		expectChat(context, "[Debug]: You may not change your game mode");
		combine(context, Keyboard.KEY_N);
		expectChat(context, "[Debug]: You may not change your game mode", "[Debug]: You may not change your game mode");
		check(usesShader(context) == usesShader, "F3 and F4 should not change how a spectated mob sees");
		context.runOnServer(server -> server.getConfigurationManager().setCommandsAllowedForAll(true));
		context.runOnServer(server -> server.worldServers[0].getWorldInfo().setAllowCommands(true));

		FakeKeyboard.press(context, Keyboard.KEY_F3);
		check(!isDebugShown(context), "F3 should wait for F4");
		FakeKeyboard.tap(context, Keyboard.KEY_F4);
		check(context.computeOnClient(client -> client.currentScreen instanceof ModeSwitcherScreen && !client.isGamePaused()),
				"F3 and F4 should open the game mode switcher");
		context.runOnClient(VersionToolsGameTest::moveAway);
		List<String> names = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			names.add(switcher(context));
			FakeKeyboard.tap(context, Keyboard.KEY_F4);
		}
		LOGGER.info("The game mode switcher shows {}", names);
		check(names.equals(Arrays.asList("Creative Mode slot 0", "Survival Mode slot 1", "Adventure Mode slot 2", "Spectator Mode slot 3",
				"Creative Mode slot 0")), "F4 should go through the modes, but goes through " + names);
		FakeKeyboard.tap(context, Keyboard.KEY_F4);
		check(switcher(context).equals("Adventure Mode slot 2"), "it should be " + switcher(context));
		context.takeScreenshot("version-mode-switcher");
		// The mouse selects the last one once it moves there.
		context.moveCursor(context.computeOnClient(client -> client.currentScreen.width / 2 - 59 + 3 * 31 + 13),
				context.computeOnClient(client -> client.currentScreen.height / 2 - 31 + 13));
		context.waitForFrames(3);
		check(switcher(context).equals("Spectator Mode slot 3"), "the mouse should select a mode, but it is " + switcher(context));
		// Then it stays there, and F4 goes on.
		FakeKeyboard.tap(context, Keyboard.KEY_F4);
		context.waitForFrames(3);
		check(switcher(context).equals("Creative Mode slot 0"), "a resting mouse should not select a mode, but it is " + switcher(context));
		FakeKeyboard.release(context, Keyboard.KEY_F3);
		check(context.computeOnClient(client -> client.currentScreen == null), "releasing F3 should close the game mode switcher");
		check(!isDebugShown(context), "F3 with F4 should not show the debug screen");
		waitForMode(context, WorldSettings.GameType.CREATIVE);

		// The next one starts with the mode before.
		FakeKeyboard.press(context, Keyboard.KEY_F3);
		FakeKeyboard.tap(context, Keyboard.KEY_F4);
		check(switcher(context).equals("Survival Mode slot 1"), "it should start with the mode before, but starts with " + switcher(context));
		// Escape changes nothing.
		FakeKeyboard.tap(context, Keyboard.KEY_ESCAPE);
		FakeKeyboard.release(context, Keyboard.KEY_F3);
		context.waitTicks(10);
		waitForMode(context, WorldSettings.GameType.CREATIVE);

		// To spectating and back, and to creative mode for someone who has always been spectating.
		combine(context, Keyboard.KEY_N);
		waitForMode(context, WorldSettings.GameType.SPECTATOR);
		combine(context, Keyboard.KEY_N);
		waitForMode(context, WorldSettings.GameType.CREATIVE);
		context.runCommand("gamemode survival @p");
		waitForMode(context, WorldSettings.GameType.SURVIVAL);
		combine(context, Keyboard.KEY_N);
		waitForMode(context, WorldSettings.GameType.SPECTATOR);
		combine(context, Keyboard.KEY_N);
		waitForMode(context, WorldSettings.GameType.SURVIVAL);
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.VANILLA);
		combine(context, Keyboard.KEY_N);
		context.waitTicks(10);
		waitForMode(context, WorldSettings.GameType.SURVIVAL);
		context.runCommand("gamemode creative @p");
		waitForMode(context, WorldSettings.GameType.CREATIVE);
	}

	private static void moveAway(final Minecraft client) {
		Mouse.setCursorPosition(1, 1);
	}

	private static void waitForMode(final ClientGameTestContext context, final WorldSettings.GameType mode) {
		context.waitFor(mode.getName() + " mode", client -> client.playerController.getCurrentGameType() == mode);
		check(context.computeOnServer(server -> ((EntityPlayerMP) server.getConfigurationManager().getPlayerList().get(0))
				.theItemInWorldManager.getGameType()) == mode, "the server should know the mode");
	}

	/** The name above the slots and which slot is selected. */
	private static String switcher(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			GuiScreen screen = client.currentScreen;
			List<DrawnText> texts = new ArrayList<>();
			// Far away from the slots, and without having moved.
			List<Batch> batches = DrawnVertices.batches(() -> texts.addAll(DrawnTexts.of(() -> screen.drawScreen(
					(Integer) Internals.get(screen, ModeSwitcherScreen.class, "firstMouseX"),
					(Integer) Internals.get(screen, ModeSwitcherScreen.class, "firstMouseY"), 1.0F))));
			check(texts.get(1).text.equals("[ F4 ] Next") && texts.get(1).formatted.startsWith("§b"), "the hint is " + texts.get(1).formatted);
			check(batches.stream().filter(batch -> isFrom(client, batch, "sprites/gamemode_switcher/slot")).count() == 4, "there should be four slots");
			check(batches.stream().anyMatch(batch -> isFrom(client, batch, "container/gamemode_switcher") && right(batch) - left(batch) == 125.0F
					&& top(batch) == screen.height / 2 - 58), "there should be a panel");
			String slots = batches.stream().filter(batch -> isFrom(client, batch, "sprites/gamemode_switcher/selection"))
					.map(batch -> Integer.toString(Math.round((left(batch) - screen.width / 2 + 59) / 31))).collect(Collectors.joining(" "));
			return texts.get(0).text + " slot " + slots;
		});
	}

	private static boolean usesShader(final ClientGameTestContext context) {
		return context.computeOnClient(client -> (Boolean) Internals.get(client.entityRenderer, EntityRenderer.class, "useShader"));
	}

	// Saved hotbars

	private static void checkSavedHotbars(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			ItemStack sword = new ItemStack(Items.diamond_sword);
			sword.setStackDisplayName("Saved");
			setHotbar(client.thePlayer, sword, null, new ItemStack(Blocks.wool, 5, 14));
			client.thePlayer.inventory.currentItem = 8;
		});
		String saved = "Saved 1 0, -, Red Wool 5 14";
		hold(context, Keyboard.KEY_C, Keyboard.KEY_3);
		check(context.computeOnClient(client -> client.thePlayer.inventory.currentItem) == 2, "in 1.8.9, 3 should select the third slot");

		Settings.choose(context, Features.SAVED_HOTBARS, GameVersion.V26_4_1);
		hold(context, Keyboard.KEY_C, Keyboard.KEY_4);
		check(context.computeOnClient(client -> client.thePlayer.inventory.currentItem) == 2, "saving should not select a slot");
		String message = context.computeOnClient(client -> (String) Internals.get(client.ingameGUI, GuiIngame.class, "recordPlaying"));
		check(message.equals("Hotbar saved (load it with X + 4)"), "the message is " + message);
		context.runOnClient(client -> setHotbar(client.thePlayer, null, new ItemStack(Items.stick), null));
		context.leaveWorld();

		// Another world, after a new start of the game.
		context.createWorld();
		context.runOnClient(client -> Internals.set(ClientProxy.savedHotbars(),
				SavedHotbars.class, "hotbars", null));
		hold(context, Keyboard.KEY_X, Keyboard.KEY_4);
		check(hotbar(context, false).equals("-, -, -"), "a survival player should not get a saved hotbar, but has " + hotbar(context, false));
		context.runCommand("gamemode 1 @p");
		waitForMode(context, WorldSettings.GameType.CREATIVE);
		hold(context, Keyboard.KEY_X, Keyboard.KEY_4);
		context.waitForScheduledTasks();
		GameRuleValues.waitForAnswer(context, 2);
		LOGGER.info("The hotbar from another world: {}, and on the server {}", hotbar(context, false), hotbar(context, true));
		check(hotbar(context, false).equals(saved) && hotbar(context, true).equals(saved), "the saved hotbar should come back, but was "
				+ hotbar(context, false) + ", and on the server " + hotbar(context, true));
		hold(context, Keyboard.KEY_X, Keyboard.KEY_9);
		check(hotbar(context, false).equals("-, -, -"), "a hotbar that was never saved should be empty, but was " + hotbar(context, false));
		hold(context, Keyboard.KEY_NONE, Keyboard.KEY_6);
		check(context.computeOnClient(client -> client.thePlayer.inventory.currentItem) == 5, "6 alone should select the sixth slot");
		Settings.choose(context, Features.SAVED_HOTBARS, GameVersion.VANILLA);

		// A key that both use still belongs to the other key binding.
		boolean isDown = context.computeOnClient(client -> {
			int before = client.gameSettings.keyBindDrop.getKeyCode();
			client.gameSettings.keyBindDrop.setKeyCode(Keyboard.KEY_C);
			KeyBinding.resetKeyBindingArrayAndHash();
			KeyBinding.setKeyBindState(Keyboard.KEY_C, true);
			boolean down = client.gameSettings.keyBindDrop.isKeyDown();
			KeyBinding.setKeyBindState(Keyboard.KEY_C, false);
			client.gameSettings.keyBindDrop.setKeyCode(before);
			KeyBinding.resetKeyBindingArrayAndHash();
			return down;
		});
		check(isDown, "saving hotbars should not take C from another key binding");
	}

	private static void clearSubtitles() {
		Internals.call(Internals.method(List.class, "clear"), Internals.get(ClientProxy.subtitles(), Subtitles.class, "subtitles"));
	}

	/** Holds one key while pressing another. */
	private static void hold(final ClientGameTestContext context, final int held, final int key) {
		FakeKeyboard.press(context, held);
		FakeKeyboard.tap(context, key);
		FakeKeyboard.release(context, held);
	}

	private static void setHotbar(final EntityPlayerSP player, final ItemStack... items) {
		for (int slot = 0; slot < items.length; slot++) {
			player.inventory.setInventorySlotContents(slot, items[slot]);
			Minecraft.getMinecraft().playerController.sendSlotPacket(items[slot], 36 + slot);
		}
	}

	private static String hotbar(final ClientGameTestContext context, final boolean onServer) {
		return onServer ? context.computeOnServer(server -> hotbar(server.getConfigurationManager().getPlayerList().get(0).inventory))
				: context.computeOnClient(client -> hotbar(client.thePlayer.inventory));
	}

	private static String hotbar(final InventoryPlayer inventory) {
		List<String> items = new ArrayList<>();
		for (int slot = 0; slot < 3; slot++) {
			ItemStack stack = inventory.getStackInSlot(slot);
			items.add(stack == null ? "-" : stack.getDisplayName() + " " + stack.stackSize + " " + stack.getMetadata());
		}
		return String.join(", ", items);
	}

	// Subtitles

	private static void checkSubtitles(final ClientGameTestContext context) {
		context.runCommand("tp @p 8.5 " + GROUND + " 2.5 0 0");
		context.waitFor("the player to look south", client -> client.thePlayer.rotationYaw == 0.0F && client.thePlayer.prevRotationYaw == 0.0F);
		check(subtitles(context, () -> play("mob.cow.say", 0.0, 5.0)).isEmpty(), "1.8.9 should have no subtitles");
		Settings.configure(context, config -> config.setOption(NewerOption.SUBTITLES, 1));
		List<String> heard = subtitles(context, () -> {
			play("mob.cow.say", 0.0, 5.0);
			play("mob.pig.say", 5.0, 0.0);
			play("random.explode", -3.0, -5.0);
			// Too quiet to be heard from there.
			play("mob.sheep.say", 0.0, 17.0);
			play("music.game", 0.0, 1.0);
			play("step.stone", 0.0, 1.0);
			play("step.stone", 0.5F, 1.0F, 0.0, 1.0);
			play("mob.wither.idle", 1.0F, 3.0F, 0.0, 40.0);
		});
		LOGGER.info("The subtitles are {}", heard);
		check(heard.equals(Arrays.asList("Cow moos", "< Pig oinks", "Explosion >", "Footsteps", "Block breaking", "Wither angers")),
				"the subtitles should not be " + heard);
		context.takeScreenshot("version-subtitles");

		List<String> foreign = subtitles(context, () -> {
			clearSubtitles();
			net.minecraft.client.resources.Locale locale = (net.minecraft.client.resources.Locale) Internals.get(null, I18n.class, "i18nLocale");
			@SuppressWarnings("unchecked")
			Map<String, String> texts = (Map<String, String>) Internals.get(locale, net.minecraft.client.resources.Locale.class,
					"properties");
			texts.put("subtitles.other_mod.thing.named", "Other thing");
			play("other_mod:thing.named", 5.0, 0.0);
			play("other_mod:thing.nameless", 5.0, 0.0);
		});
		check(foreign.equals(Collections.singletonList("< Other thing")), "only a named sound of another mod should be seen, not " + foreign);

		// The volume does not matter.
		context.runOnClient(client -> client.getSoundHandler().setSoundLevel(SoundCategory.MASTER, 0.0F));
		List<String> silent = subtitles(context, () -> {
			clearSubtitles();
			play("mob.cow.say", 5.0, 0.0);
		});
		context.runOnClient(client -> client.getSoundHandler().setSoundLevel(SoundCategory.MASTER, 1.0F));
		check(silent.equals(Collections.singletonList("< Cow moos")), "without volume, the cow should still be seen, not " + silent);
		String colors = context.computeOnClient(client -> {
			clearSubtitles();
			play("mob.cow.say", 0.0, 5.0);
			String fresh = color(client);
			sleep(1_500L);
			String half = color(client);
			sleep(1_600L);
			return fresh + " " + half + " " + color(client);
		});
		LOGGER.info("A subtitle fades: {}", colors);
		String[] shades = colors.split(" ");
		int middle = Integer.parseInt(shades[1], 16) & 0xFF;
		check(Integer.parseInt(shades[0], 16) >= 0xFAFAFA && middle > 145 && middle <= 165 && shades[2].equals("none"),
				"a subtitle should fade for three seconds, but its colors were " + colors);
		Settings.configure(context, config -> config.setOption(NewerOption.SUBTITLES, 0));
	}

	private static String color(final Minecraft client) {
		return DrawnTexts.of(() -> client.ingameGUI.renderGameOverlay(1.0F)).stream().filter(text -> text.text.equals("Cow moos"))
				.map(text -> String.format("%06x", text.color)).findFirst().orElse("none");
	}

	/** To the west (positive x) and to the south of the player, where they look. */
	private static void play(final String sound, final double x, final double z) {
		play(sound, 1.0F, 1.0F, x, z);
	}

	private static void play(final String sound, final float pitch, final float volume, final double x, final double z) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(sound), volume, pitch,
				(float) (player.posX + x), (float) (player.posY + player.getEyeHeight()), (float) (player.posZ + z)));
	}

	/** What {@code sounds} write in the bottom right corner, from the bottom up, with arrows on their side. */
	private static List<String> subtitles(final ClientGameTestContext context, final Runnable sounds) {
		return context.computeOnClient(client -> {
			sounds.run();
			ScaledResolution screen = new ScaledResolution(client);
			List<DrawnText> texts = DrawnTexts.of(() -> client.ingameGUI.renderGameOverlay(1.0F)).stream()
					.filter(text -> text.x > screen.getScaledWidth() * 0.6F && text.y < screen.getScaledHeight() - 30).collect(Collectors.toList());
			List<String> lines = new ArrayList<>();
			for (int row = 0; row < 20; row++) {
				int y = screen.getScaledHeight() - 39 - 10 * row;
				String line = texts.stream().filter(text -> Math.round(text.y) == y).sorted((one, other) -> Float.compare(one.x, other.x))
						.map(text -> text.text).collect(Collectors.joining(" "));
				if (!line.isEmpty()) {
					lines.add(line);
				}
			}
			return lines;
		});
	}
}
