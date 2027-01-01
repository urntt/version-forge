package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.hud.DelayedChat;
import com.urntt.version.client.hud.SavingIndicator;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.Subtitles;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import com.urntt.version.gametest.DrawnVertices.Batch;
import com.urntt.version.gametest.DrawnVertices.Vertex;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.GuiIngameForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The options for the chat and for what is behind texts. */
final class VersionChatOptionsGameTest implements ClientGameTest {
	private static final Logger LOGGER = LogManager.getLogger("version-gametest");
	private static final byte FROM_PLAYER = 0;
	private static final byte FROM_GAME = 1;
	private static final int EVERYWHERE = 1;
	private static final int VERTICES = 4;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		try {
			checkSpacing(context);
			checkPointing(context);
			checkDelay(context);
			checkForgetting(context);
			checkBackgrounds(context);
		} finally {
			Settings.configure(context, config -> {
				for (NewerOption option : NewerOption.values()) {
					config.setOption(option, option.defaultValue());
				}
			});
		}
		context.leaveWorld();
	}

	private static void set(final ClientGameTestContext context, final NewerOption option, final int value) {
		Settings.configure(context, config -> config.setOption(option, value));
	}

	private static void expect(final String what, final Object expected, final Object found) {
		LOGGER.info("{}: {}", what, found);
		check(expected.equals(found), what + " should be " + expected + ", was " + found);
	}

	private static GuiNewChat chat(final Minecraft client) {
		return client.ingameGUI.getChatGUI();
	}

	private static void fill(final ClientGameTestContext context, final int count) {
		context.runOnClient(client -> {
			chat(client).clearChatMessages();
			for (int i = 1; i <= count; i++) {
				chat(client).printChatMessage(new ChatComponentText("line " + i));
			}
		});
	}

	private static void drawChat(final Minecraft client) {
		chat(client).drawChat(client.ingameGUI.getUpdateCounter());
	}

	// The lines

	/** Where the lowest three lines are, where their backgrounds end and start, and how many there are. */
	private static String lines(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<DrawnText> texts = new ArrayList<>();
			List<Batch> rectangles = rectangles(() -> texts.addAll(DrawnTexts.of(() -> drawChat(client))));
			StringBuilder lines = new StringBuilder();
			for (int i = 0; i < 3; i++) {
				List<Vertex> background = rectangles.get(i).vertices;
				lines.append(String.format("%s at %.0f on %.0f to %.0f, ", texts.get(i).text, texts.get(i).y, top(background), bottom(background)));
			}
			return lines.append(texts.size()).toString();
		});
	}

	private static double top(final List<Vertex> vertices) {
		return vertices.stream().mapToDouble(vertex -> vertex.y).min().getAsDouble();
	}

	private static double bottom(final List<Vertex> vertices) {
		return vertices.stream().mapToDouble(vertex -> vertex.y).max().getAsDouble();
	}

	private static void checkSpacing(final ClientGameTestContext context) {
		fill(context, 50);
		// The chat is 90 pixels high while no screen is open, and 180 otherwise.
		String usual = "line 50 at -8 on -9 to 0, line 49 at -17 on -18 to -9, line 48 at -26 on -27 to -18, ";
		String half = "line 50 at -10 on -13 to 0, line 49 at -23 on -26 to -13, line 48 at -36 on -39 to -26, ";
		String whole = "line 50 at -12 on -18 to 0, line 49 at -30 on -36 to -18, line 48 at -48 on -54 to -36, ";
		expect("the chat without a change", usual + 10, lines(context));
		set(context, NewerOption.CHAT_LINE_SPACING, 50);
		expect("the chat with half a line between lines", half + 6, lines(context));
		set(context, NewerOption.CHAT_LINE_SPACING, 100);
		expect("the chat with a line between lines", whole + 5, lines(context));
		context.setScreen(GuiChat::new);
		expect("the open chat with a line between lines", whole + 10, lines(context));
		context.tryTakeScreenshot("version-chat-spacing");
		set(context, NewerOption.CHAT_LINE_SPACING, 0);
		expect("the open chat without a change", usual + 20, lines(context));
		context.setScreen(() -> null);
	}

	/** The line that is so many pixels above the end of the chat, as the mouse finds it. */
	private static String lineAt(final Minecraft client, final int height) {
		int pixels = new ScaledResolution(client).getScaleFactor();
		IChatComponent found = chat(client).getChatComponent(6 * pixels, (27 + height) * pixels);
		return found == null ? "none" : found.getUnformattedText();
	}

	private static void checkPointing(final ClientGameTestContext context) {
		fill(context, 3);
		context.setScreen(GuiChat::new);
		for (int spacing : new int[] {0, 100}) {
			set(context, NewerOption.CHAT_LINE_SPACING, spacing);
			int height = spacing == 0 ? 9 : 18;
			String found = context.computeOnClient(client -> lineAt(client, 0) + ", " + lineAt(client, height - 1) + ", " + lineAt(client, height) + ", "
					+ lineAt(client, 3 * height - 1) + ", " + lineAt(client, 3 * height + 3));
			expect("what the mouse finds with a spacing of " + spacing + " %", "line 3, line 3, line 2, line 1, none", found);
		}
		set(context, NewerOption.CHAT_LINE_SPACING, 0);
		context.setScreen(() -> null);
	}

	// The delay

	private static void receive(final Minecraft client, final String text, final byte type) {
		client.getNetHandler().handleChat(new S02PacketChat(new ChatComponentText(text), type));
	}

	/** The messages that the chat shows, the first ones first. */
	private static String shown(final Minecraft client) {
		List<String> texts = new ArrayList<>();
		for (Object line : (List<?>) Internals.get(chat(client), GuiNewChat.class, "chatLines")) {
			texts.add(0, ((ChatLine) line).getChatComponent().getUnformattedText());
		}
		return String.join(" ", texts);
	}

	private static String shown(final ClientGameTestContext context) {
		return context.computeOnClient(VersionChatOptionsGameTest::shown);
	}

	private static List<String> texts(final Minecraft client) {
		return DrawnTexts.of(() -> drawChat(client)).stream().map(text -> text.text).collect(Collectors.toList());
	}

	/** Lets three players write and the game tell something, all at once. */
	private static void receiveAll(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			chat(client).clearChatMessages();
			receive(client, "a", FROM_PLAYER);
			receive(client, "b", FROM_PLAYER);
			receive(client, "c", FROM_PLAYER);
			receive(client, "game", FROM_GAME);
		});
	}

	private static void checkDelay(final ClientGameTestContext context) {
		receiveAll(context);
		expect("the chat without a delay", "a b c game", shown(context));

		set(context, NewerOption.CHAT_DELAY, 20);
		receiveAll(context);
		context.waitFor("the first message", client -> shown(client).endsWith(" a"));
		long first = ClientGameTestContext.now();
		expect("the chat with a delay", "game a", shown(context));
		String waiting = context.computeOnClient(client -> I18n.format(DelayedChat.WAITING_KEY, 2));
		check(waiting.contains("2"), "the text should tell how many messages wait, was " + waiting);
		List<String> texts = context.computeOnClient(VersionChatOptionsGameTest::texts);
		check(texts.contains(waiting), "the chat should tell that two messages wait, but it draws " + texts);
		context.setScreen(GuiChat::new);
		context.tryTakeScreenshot("version-chat-delay");
		context.waitFor("the second message", client -> shown(client).contains("b"));
		double seconds = (ClientGameTestContext.now() - first) / 1.0E3;
		LOGGER.info("The second message came {} seconds after the first", seconds);
		check(seconds > 1.8, "the second message should come after 2 seconds, not after " + seconds);
		expect("the chat after the delay", "game a b", shown(context));
		// The text is below the lowest line, whose end is 27 pixels above that of the screen.
		int height = context.computeOnClient(client -> client.currentScreen.height);
		FakeMouse.click(context, 10, height - 32);
		check(!shown(context).contains("c"), "a click above the text should not show a message");
		FakeMouse.click(context, 10, height - 23);
		expect("the chat after a click on the text", "game a b c", shown(context));
		texts = context.computeOnClient(VersionChatOptionsGameTest::texts);
		check(texts.stream().noneMatch(text -> text.contains("more messages")), "no message waits any more, but the chat draws " + texts);
		context.setScreen(() -> null);

		receiveAll(context);
		context.waitFor("the first message", client -> shown(client).endsWith(" a"));
		set(context, NewerOption.CHAT_DELAY, 0);
		context.waitTicks(2);
		expect("the chat after turning the delay off", "game a b c", shown(context));

		// What the player says goes to the server and comes back.
		set(context, NewerOption.CHAT_DELAY, 60);
		context.runOnClient(client -> {
			chat(client).clearChatMessages();
			receive(client, "first", FROM_PLAYER);
		});
		context.waitFor("the first message", client -> shown(client).contains("first"));
		context.runOnClient(client -> client.thePlayer.sendChatMessage("said"));
		context.waitFor("the player's own message", client -> ClientProxy.delayedChat().count() == 1);
		expect("the chat after the player's own message", "first", shown(context));
	}

	/** Messages that wait are gone with the others, and with the world. */
	private static void checkForgetting(final ClientGameTestContext context) {
		context.runOnClient(client -> chat(client).clearChatMessages());
		expect("the messages that wait after emptying the chat", 0, context.computeOnClient(client -> ClientProxy.delayedChat().count()));
		context.runOnClient(client -> {
			receive(client, "first", FROM_PLAYER);
			receive(client, "second", FROM_PLAYER);
			receive(client, "third", FROM_PLAYER);
		});
		context.reopenWorld();
		expect("the messages that wait in another world", 0, context.computeOnClient(client -> ClientProxy.delayedChat().count()));
		set(context, NewerOption.CHAT_DELAY, 0);
	}

	// What is behind texts

	/** What {@code draw} draws without a texture. */
	private static List<Batch> rectangles(final Runnable draw) {
		return DrawnVertices.batches(draw).stream().filter(batch -> !batch.state.hasTexture && batch.vertices.size() == VERTICES)
				.collect(Collectors.toList());
	}

	/** How strong the rectangles are that {@code draw} draws, with their color if they are not black. */
	private static String strengths(final Runnable draw) {
		return rectangles(draw).stream().map(batch -> {
			Vertex vertex = batch.vertices.get(0);
			float[] color = batch.state.color;
			// Rectangles have one color for all vertices, and names one in each.
			boolean isInVertices = vertex.alpha != 0;
			int alpha = isInVertices ? vertex.alpha : Math.round(batch.state.alpha * 255.0F);
			boolean isBlack = isInVertices ? vertex.color == 0 : color[0] + color[1] + color[2] == 0.0F;
			return alpha + (isBlack ? "" : " in color");
		}).distinct().collect(Collectors.joining(" and "));
	}

	private static void checkBackgrounds(final ClientGameTestContext context) {
		prepare(context);
		String[] names = {"chat", "scores", "players", "title", "message", "item", "saving", "spectator", "subtitles", "name", "older name",
				"sneaking name", "field for messages"};
		// 1.8.9's own, and those of the options.
		String[] usual = {"127", "80 and 96", "128 and 32 in color", "", "", "", "", "", "204", "63", "63", "63", "128"};
		String[] strongChat = usual.clone();
		strongChat[0] = "254";
		String[] everywhere = new String[usual.length];
		Arrays.fill(everywhere, "128");
		everywhere[0] = "127";
		// The names round down.
		Arrays.fill(everywhere, 9, 12, "127");
		String[] strong = new String[usual.length];
		Arrays.fill(strong, "255");
		strong[0] = "254";
		strong[2] = "128 and 255";
		checkBackgrounds(context, "without a change", 50, 0, names, usual);
		checkBackgrounds(context, "at 100 % in the chat", 100, 0, names, strongChat);
		checkBackgrounds(context, "at 50 % everywhere", 50, EVERYWHERE, names, everywhere);
		checkBackgrounds(context, "at 100 % everywhere", 100, EVERYWHERE, names, strong);
		context.waitTicks(2);
		context.tryTakeScreenshot("version-text-background");
		Settings.choose(context, Features.NAME_TAGS, GameVersion.VANILLA);
		context.runOnClient(client -> {
			Scoreboard scoreboard = client.theWorld.getScoreboard();
			scoreboard.removeObjective(scoreboard.getObjective("points"));
			client.ingameGUI.displayTitle(null, null, -1, -1, -1);
			client.ingameGUI.setRecordPlaying("", false);
		});
	}

	/** Gives the player something of everything to read. */
	private static void prepare(final ClientGameTestContext context) {
		fill(context, 1);
		set(context, NewerOption.SUBTITLES, 1);
		context.runOnClient(client -> {
			Scoreboard scoreboard = client.theWorld.getScoreboard();
			ScoreObjective points = scoreboard.addScoreObjective("points", IScoreObjectiveCriteria.DUMMY);
			scoreboard.setObjectiveInDisplaySlot(1, points);
			scoreboard.getValueFromObjective("Someone", points).setScorePoints(7);
			client.ingameGUI.displayTitle(null, null, 10, 10000, 20);
			client.ingameGUI.displayTitle("Title", null, -1, -1, -1);
			client.ingameGUI.displayTitle(null, "Subtitle", -1, -1, -1);
			client.ingameGUI.setRecordPlaying("A message", false);
			client.ingameGUI.getSpectatorGui().func_175260_a(0);
		});
		context.waitTicks(15);
	}

	private static void checkBackgrounds(final ClientGameTestContext context, final String when, final int percent, final int place, final String[] names,
			final String[] expected) {
		set(context, NewerOption.TEXT_BACKGROUND, percent);
		set(context, NewerOption.TEXT_BACKGROUND_PLACE, place);
		String[] found = context.computeOnClient(VersionChatOptionsGameTest::backgrounds);
		for (int i = 0; i < names.length; i++) {
			expect("the background of the " + names[i] + " " + when, expected[i], found[i]);
		}
	}

	private static String[] backgrounds(final Minecraft client) {
		GuiIngame hud = client.ingameGUI;
		ScaledResolution screen = new ScaledResolution(client);
		int width = screen.getScaledWidth();
		Scoreboard scoreboard = client.theWorld.getScoreboard();
		ScoreObjective points = scoreboard.getObjective("points");
		Internals.set(hud, GuiIngame.class, "highlightingItemStack", new ItemStack(Items.apple));
		Internals.set(hud, GuiIngame.class, "remainingHighlightTicks", 40);
		ClientProxy.subtitles().onSound(new PositionedSoundRecord(new ResourceLocation("mob.cow.say"), 1.0F, 1.0F, (float) client.thePlayer.posX,
				(float) client.thePlayer.posY, (float) client.thePlayer.posZ));
		EntityOtherPlayerMP player = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, 4L), "Named"));
		player.setPosition(client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ + 3.0);
		Render<Entity> renderer = client.getRenderManager().getEntityRenderObject(player);
		Runnable name = () -> Internals.call(Internals.method(Render.class, "renderLivingLabel", Entity.class, String.class, double.class, double.class,
				double.class, int.class), renderer, player, "Named", 0.0, 0.0, 3.0, 64);
		return new String[] {
				strengths(() -> drawChat(client)),
				strengths(() -> Internals.call(Internals.method(GuiIngame.class, "renderScoreboard", ScoreObjective.class, ScaledResolution.class), hud, points,
						screen)),
				strengths(() -> hud.getTabList().renderPlayerlist(width, scoreboard, null)),
				strengths(() -> Internals.call(Internals.method(GuiIngameForge.class, "renderTitle", int.class, int.class, float.class), hud, width, 240, 0.0F)),
				strengths(() -> Internals.call(Internals.method(GuiIngameForge.class, "renderRecordOverlay", int.class, int.class, float.class), hud, width, 240,
						0.0F)),
				strengths(() -> Internals.call(Internals.method(GuiIngameForge.class, "renderToolHightlight", ScaledResolution.class), hud, screen)),
				strengths(() -> Internals.call(Internals.method(SavingIndicator.class, "draw", int.class), ClientProxy.savingIndicator(), 255)),
				strengths(() -> hud.getSpectatorGui().renderSelectedItem(screen)),
				strengths(() -> Internals.call(Internals.method(Subtitles.class, "draw", ScaledResolution.class, float.class), ClientProxy.subtitles(), screen,
						1.0F)),
				in(GameVersion.V26_4_1, name), in(GameVersion.V1_8_9, name), in(GameVersion.V1_8_9, () -> {
					player.setSneaking(true);
					Internals.call(Internals.method(RendererLivingEntity.class, "renderName", EntityLivingBase.class, double.class, double.class, double.class),
							renderer, player, 0.0, 0.0, 3.0);
				}), strengths(() -> {
					GuiChat field = new GuiChat();
					field.setWorldAndResolution(client, width, screen.getScaledHeight());
					field.drawScreen(0, 0, 0.0F);
				})};
	}

	private static String in(final GameVersion version, final Runnable drawName) {
		Settings.chooseNow(Features.NAME_TAGS, version);
		return strengths(drawName);
	}
}
