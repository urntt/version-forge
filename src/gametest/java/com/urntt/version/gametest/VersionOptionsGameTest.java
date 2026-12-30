package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.biome.BiomeColorHelper;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/** The options of the newer game's menus, except those for the glint, which {@link VersionItemLooksGameTest} checks. */
final class VersionOptionsGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final float PRECISION = 1.0E-4F;
	private static final ResourceLocation NAUSEA = new ResourceLocation(VersionMod.MOD_ID, "textures/misc/nausea.png");
	private static final int WHOLE_CHUNK = 0xFFFF;
	/** How far the obstacles of the course are away. */
	private static final int OBSTACLE = 3;
	private static final int WALK_TICKS = 40;
	/** The time in which a second tap of the jump key makes a creative player fly. */
	private static final int TAP_TICKS = 7;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		try {
			checkToggles(context);
			checkDrafts(context);
			checkFov(context);
			checkDistortion(context);
			checkBiomeBlend(context);
			checkNewChunks(context);
			checkOutline(context);
			checkAutoJump(context);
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

	// Keys

	private static void checkToggles(final ClientGameTestContext context) {
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		Function<GameSettings, KeyBinding> sneak = settings -> settings.keyBindSneak;
		Function<GameSettings, KeyBinding> attack = settings -> settings.keyBindAttack;
		Function<GameSettings, KeyBinding> use = settings -> settings.keyBindUseItem;

		expect("down up", press(context, sneak), "1.8.9's sneak key should only be down while it is held");
		set(context, NewerOption.SNEAK_TOGGLE, 1);
		expect("down down", press(context, sneak), "a press should turn sneaking on");
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.thePlayer.isSneaking()), "the player should sneak");
		expect("up down", throughScreen(context, sneak), "sneaking should pause while a screen is open");
		expect("up up", press(context, sneak), "another press should turn sneaking off");
		expect("up up", throughScreen(context, sneak), "a screen should not turn sneaking on");
		expect("down up", press(context, attack), "the other keys should not be switched");
		checkSprintToggle(context);

		set(context, NewerOption.ATTACK_TOGGLE, 1);
		set(context, NewerOption.USE_TOGGLE, 1);
		// Into the air, where neither does anything.
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		expect("down down", press(context, attack), "a press should turn attacking on");
		expect("up up", throughScreen(context, attack), "a mouse button should not go on after a screen");
		int button = context.computeOnClient(client -> attack.apply(client.gameSettings).getKeyCode());
		bind(context, attack, Keyboard.KEY_K);
		expect("down down", press(context, attack), "a press should turn attacking on, also with a key");
		expect("up down", throughScreen(context, attack), "attacking with a key should go on after a screen");
		expect("up up", press(context, attack), "another press should turn attacking off");
		bind(context, attack, button);
		int useButton = context.computeOnClient(client -> use.apply(client.gameSettings).getKeyCode());
		bind(context, use, Keyboard.KEY_L);
		expect("down down", press(context, use), "a press should turn using on");
		expect("up up", throughScreen(context, use), "using should end with a screen, also with a key");
		bind(context, use, useButton);

		checkNewLife(context, sneak, attack);
		// What was on while the option is turned off.
		press(context, sneak);
		set(context, NewerOption.SNEAK_TOGGLE, 0);
		set(context, NewerOption.ATTACK_TOGGLE, 0);
		set(context, NewerOption.USE_TOGGLE, 0);
		expect("down up", press(context, sneak), "with the option off, the sneak key should work as before");
		context.runOnClient(client -> WindowFocus.pretend(client, false));
	}

	/** Once toggled, sprinting starts with the forward key alone, also after a screen, until the key is pressed again. */
	private static void checkSprintToggle(final ClientGameTestContext context) {
		Function<GameSettings, KeyBinding> sprint = settings -> settings.keyBindSprint;
		expect("down up", press(context, sprint), "1.8.9's sprint key should only be down while it is held");
		check(!sprintsForward(context), "walking should not be sprinting");
		set(context, NewerOption.SPRINT_TOGGLE, 1);
		expect("down down", press(context, sprint), "a press should turn sprinting on");
		check(sprintsForward(context), "the player should sprint with the forward key alone");
		expect("up down", throughScreen(context, sprint), "sprinting should pause while a screen is open");
		check(sprintsForward(context), "the player should sprint again after a screen");
		expect("up up", press(context, sprint), "another press should turn sprinting off");
		check(!sprintsForward(context), "the player should walk then");
		set(context, NewerOption.SPRINT_TOGGLE, 0);
	}

	private static boolean sprintsForward(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(3);
		boolean sprints = context.computeOnClient(client -> client.thePlayer.isSprinting());
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(3);
		check(!context.computeOnClient(client -> client.thePlayer.isSprinting()), "the player should stop without the forward key");
		return sprints;
	}

	/** Dying opens a screen, which must not turn sneaking on again in the new life. */
	private static void checkNewLife(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> sneak,
			final Function<GameSettings, KeyBinding> attack) {
		press(context, sneak);
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		context.runCommand("kill @p");
		context.waitFor("the player's death", client -> client.currentScreen instanceof GuiGameOver);
		check(!isDown(context, sneak), "the screen should release the sneak key");
		context.runOnClient(client -> {
			client.thePlayer.respawnPlayer();
			client.displayGuiScreen(null);
		});
		context.waitFor("the new life", client -> client.currentScreen == null && client.thePlayer.getHealth() > 0.0F);
		check(!isDown(context, sneak), "the new life should start without sneaking");

		// Without a screen in between, as with an instant respawn.
		press(context, sneak);
		press(context, attack);
		check(isDown(context, sneak) && isDown(context, attack), "both keys should be on");
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		check(!isDown(context, sneak) && !isDown(context, attack), "a new life should turn both keys off");
	}

	private static void bind(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key, final int code) {
		context.runOnClient(client -> {
			key.apply(client.gameSettings).setKeyCode(code);
			KeyBinding.resetKeyBindingArrayAndHash();
		});
	}

	private static boolean isDown(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key) {
		return context.computeOnClient(client -> key.apply(client.gameSettings).isKeyDown());
	}

	private static String describe(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key) {
		return isDown(context, key) ? "down" : "up";
	}

	private static void expect(final String expected, final String found, final String message) {
		check(found.equals(expected), message + ", so its key should be " + expected + ", but was " + found);
	}

	/** The key after pressing it and after releasing it. */
	private static String press(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key) {
		context.holdKey(key);
		String held = describe(context, key);
		context.releaseKey(key);
		return held + " " + describe(context, key);
	}

	/** The key while a screen is open and after it. */
	private static String throughScreen(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key) {
		// A screen releases the keys only if the game had the focus, which closing the last one could not give it.
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		context.setScreen(GuiChat::new);
		String open = describe(context, key);
		context.setScreen(() -> null);
		return open + " " + describe(context, key);
	}

	// Chat

	private static void checkDrafts(final ClientGameTestContext context) {
		String[] expected = {"", "", "hello", "hello", "hello!", "/", "/time", "/time", "", ""};
		check(chat(context, "", "hello", Keyboard.KEY_ESCAPE).isEmpty() && chat(context, "", "", Keyboard.KEY_ESCAPE).isEmpty(),
				"1.8.9 should forget a message that was not sent");
		set(context, NewerOption.CHAT_DRAFTS, 1);
		List<String> shown = new ArrayList<>();
		shown.add(chat(context, "", "", Keyboard.KEY_ESCAPE));
		shown.add(chat(context, "", "hello", Keyboard.KEY_ESCAPE));
		// Opening and closing the chat keeps it, and letters go on after it.
		shown.add(chat(context, "", "", Keyboard.KEY_ESCAPE));
		shown.add(chat(context, "", "!", Keyboard.KEY_ESCAPE));
		shown.add(chat(context, "", "", Keyboard.KEY_ESCAPE));
		// The key for commands does not find messages; both keys find commands.
		shown.add(chat(context, "/", "time", Keyboard.KEY_ESCAPE));
		shown.add(chat(context, "/", "", Keyboard.KEY_ESCAPE));
		shown.add(chat(context, "", "", Keyboard.KEY_BACK));
		shown.add(chat(context, "", "sent", Keyboard.KEY_RETURN));
		shown.add(chat(context, "", "", Keyboard.KEY_ESCAPE));
		LOGGER.info("The chat opens with {}", shown);
		check(shown.equals(Arrays.asList(expected)), "the chat should open with " + Arrays.toString(expected) + ", but did with " + shown);

		checkDraftLooks(context);
		// A suggestion of the game or another mod stays.
		chat(context, "", "draft", Keyboard.KEY_ESCAPE);
		check(chat(context, "/msg Someone ", "", Keyboard.KEY_ESCAPE).equals("/msg Someone "), "a suggested message should stay");
		set(context, NewerOption.CHAT_DRAFTS, 0);
		chat(context, "", "", Keyboard.KEY_ESCAPE);
	}

	/** An unchanged draft is gray and italic, and the first letter makes it a message like any other. */
	private static void checkDraftLooks(final ClientGameTestContext context) {
		chat(context, "", "draft", Keyboard.KEY_ESCAPE);
		context.setScreen(GuiChat::new);
		context.runOnClient(client -> {
			check(texts(client).contains("\u00a77\u00a7odraft"), "a draft should be gray and italic, but was " + texts(client));
			type(client, "!", Keyboard.KEY_NONE);
			check(texts(client).contains("draft!"), "an edited draft should look like any message, but was " + texts(client));
			type(client, "", Keyboard.KEY_BACK);
			check(field(client).getText().equals("draft"), "an edited draft should lose one letter, but was " + field(client).getText());
			check(texts(client).contains("draft"), "a draft that is edited back should look like any message, but was " + texts(client));
		});
		context.setScreen(() -> null);
		context.setScreen(GuiChat::new);
		context.runOnClient(client -> {
			replaceChat(client);
			check(texts(client).contains("\u00a77\u00a7odraft"), "a draft in another chat should be gray and italic, but was " + texts(client));
			type(client, "", Keyboard.KEY_BACK);
			check(field(client).getText().isEmpty(), "a draft in another chat should go at once, but left " + field(client).getText());
		});
		context.setScreen(() -> null);
		context.setScreen(() -> new GuiChat("/"));
		context.runOnClient(client -> {
			replaceChat(client);
			check(texts(client).contains("/"), "a command in another chat should look like any message, but was " + texts(client));
		});
		context.setScreen(() -> null);
	}

	/** OptiFine does this with every chat that opens. */
	private static void replaceChat(final Minecraft client) {
		client.displayGuiScreen(new GuiChat(field(client).getText()));
	}

	private static List<String> texts(final Minecraft client) {
		return DrawnTexts.of(() -> field(client).drawTextBox()).stream().map(text -> text.formatted).collect(Collectors.toList());
	}

	/** Opens a chat that starts with {@code start}, types {@code text}, presses {@code key}, and returns what the chat opened with. */
	private static String chat(final ClientGameTestContext context, final String start, final String text, final int key) {
		context.setScreen(() -> start.isEmpty() ? new GuiChat() : new GuiChat(start));
		String shown = context.computeOnClient(client -> {
			String opened = field(client).getText();
			type(client, text, Keyboard.KEY_NONE);
			type(client, "", key);
			return opened;
		});
		context.setScreen(() -> null);
		return shown;
	}

	private static GuiTextField field(final Minecraft client) {
		return (GuiTextField) Internals.get(client.currentScreen, GuiChat.class, "inputField");
	}

	/** Types letters, or presses {@code key} once if there are none. */
	private static void type(final Minecraft client, final String text, final int key) {
		for (char letter : text.isEmpty() ? new char[] {key == Keyboard.KEY_BACK ? '\b' : '\0'} : text.toCharArray()) {
			Internals.call(Internals.method(GuiChat.class, "keyTyped", char.class, int.class), client.currentScreen, letter, key);
		}
	}

	// Field of view

	private static void checkFov(final ClientGameTestContext context) {
		BlockPos tank = new BlockPos(0, GROUND, 0);
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5");
		context.runCommand("fill -1 " + GROUND + " -1 1 " + (GROUND + 3) + " 1 glass");
		context.waitFor("the glass", client -> client.theWorld.getBlockState(tank).getBlock() == Blocks.glass);
		String[] expected = {"1.100 60.000 65.000", "1.050 65.000 67.407", "1.000 70.000 70.000"};
		int[] percentages = {100, 50, 0};
		for (int i = 0; i < percentages.length; i++) {
			set(context, NewerOption.FOV_EFFECTS, percentages[i]);
			String found = context.computeOnClient(VersionOptionsGameTest::fieldOfView);
			LOGGER.info("With {} % FOV effects: flying, under water, and dead for 20 ticks {}", percentages[i], found);
			check(found.equals(expected[i]), "with " + percentages[i] + " % FOV effects the fields of view should be " + expected[i]
					+ ", but were " + found);
		}
		context.runCommand("fill -1 " + GROUND + " -1 1 " + (GROUND + 3) + " 1 air");
		checkSprintingFov(context);
	}

	/** How much wider the picture gets while the player sprints, up to what the game gives to OpenGL. */
	private static void checkSprintingFov(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		int[] percentages = {100, 10, 3, 0};
		double[] expected = {1.15, 1.015, 1.0045, 1.0};
		for (int i = 0; i < percentages.length; i++) {
			set(context, NewerOption.FOV_EFFECTS, percentages[i]);
			context.runOnClient(client -> client.thePlayer.setPosition(0.5, GROUND, 0.5));
			context.waitTicks(20);
			double wider = context.computeOnClient(client -> (Float) Internals.call(Internals.method(EntityRenderer.class, "getFOVModifier", float.class,
					boolean.class), client.entityRenderer, 1.0F, true) / client.gameSettings.fovSetting);
			LOGGER.info("With {} % FOV effects, sprinting makes the field of view {} times as wide", percentages[i], wider);
			check(Math.abs(wider - expected[i]) < 1.0E-4, "with " + percentages[i] + " % FOV effects, sprinting should make the field of view "
					+ expected[i] + " times as wide, as in 26.4.1, but made it " + wider);
		}
		context.releaseKey(settings -> settings.keyBindSprint);
		context.releaseKey(settings -> settings.keyBindForward);
		set(context, NewerOption.FOV_EFFECTS, 100);
	}

	private static String fieldOfView(final Minecraft client) {
		EntityPlayerSP player = client.thePlayer;
		player.capabilities.isFlying = true;
		float flying = player.getFovModifier();
		player.capabilities.isFlying = false;
		BlockPos eyes = new BlockPos(player.posX, player.posY + player.getEyeHeight(), player.posZ);
		client.theWorld.setBlockState(eyes, Blocks.water.getDefaultState());
		client.theWorld.setBlockState(eyes.up(), Blocks.water.getDefaultState());
		float inWater = fov(client);
		client.theWorld.setBlockToAir(eyes.up());
		client.theWorld.setBlockToAir(eyes);
		float health = player.getHealth();
		player.setHealth(0.0F);
		player.deathTime = 19;
		float dead = fov(client);
		player.deathTime = 0;
		player.setHealth(health);
		return String.format(Locale.ROOT, "%.3f %.3f %.3f", flying, inWater, dead);
	}

	private static float fov(final Minecraft client) {
		return (Float) Internals.call(Internals.method(EntityRenderer.class, "getFOVModifier", float.class, boolean.class),
				client.entityRenderer, 1.0F, false);
	}

	// Nausea and portals

	private static void checkDistortion(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Matrix4f straight = camera(client, 0.0F);
			Matrix4f full = camera(client, 1.0F);
			check(ModelView.difference(straight, full) > 0.1, "a portal should distort the view");
			Matrix4f quarter = camera(client, 0.25F);
			Settings.configureNow(config -> config.setOption(NewerOption.DISTORTION, 50));
			check(ModelView.difference(camera(client, 1.0F), quarter) < PRECISION, "half the slider should distort like a quarter of the portal");
			Settings.configureNow(config -> config.setOption(NewerOption.DISTORTION, 0));
			check(ModelView.difference(camera(client, 1.0F), straight) < PRECISION, "without distortion the view should be straight");
		});
		for (int percentage : new int[] {100, 50, 0}) {
			set(context, NewerOption.DISTORTION, percentage);
			String withNausea = context.computeOnClient(client -> overlay(client, true));
			String without = context.computeOnClient(client -> overlay(client, false));
			LOGGER.info("With {} % distortion the overlay of nausea is {}", percentage, withNausea);
			check(without.equals("none"), "a portal should not have the overlay of nausea, but had " + without);
			String expected = percentage == 100 ? "none" : percentage == 50 ? "26 51 26, 1.50 times the screen, added: true"
					: "51 102 51, 1.00 times the screen, added: true";
			check(withNausea.equals(expected), "with " + percentage + " % distortion the overlay should be " + expected + ", but was " + withNausea);
		}
		context.runOnClient(client -> client.thePlayer.addPotionEffect(new PotionEffect(Potion.confusion.id, 400)));
		context.waitFor("the full nausea", client -> client.thePlayer.timeInPortal > 0.9F);
		context.takeScreenshot("version-nausea-overlay");
		set(context, NewerOption.DISTORTION, 100);
		context.takeScreenshot("version-nausea-distortion");
		context.runOnClient(client -> client.thePlayer.removePotionEffect(Potion.confusion.id));
		context.waitFor("the end of the nausea", client -> client.thePlayer.timeInPortal == 0.0F);
	}

	/** How the camera is placed while the player is in a portal, by how far its effect is. */
	private static Matrix4f camera(final Minecraft client, final float time) {
		client.thePlayer.timeInPortal = time;
		client.thePlayer.prevTimeInPortal = time;
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.pushMatrix();
		Matrix4f camera = ModelView.of(() -> Internals.call(Internals.method(EntityRenderer.class, "setupCameraTransform", float.class,
				int.class), client.entityRenderer, 1.0F, 0));
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		client.thePlayer.timeInPortal = 0.0F;
		client.thePlayer.prevTimeInPortal = 0.0F;
		return camera;
	}

	/** The color, the size, and the blending of what the HUD draws over the screen with the texture of nausea. */
	private static String overlay(final Minecraft client, final boolean isNauseous) {
		EntityPlayerSP player = client.thePlayer;
		if (isNauseous) {
			player.addPotionEffect(new PotionEffect(Potion.confusion.id, 100));
		}
		player.timeInPortal = 1.0F;
		player.prevTimeInPortal = 1.0F;
		client.entityRenderer.setupOverlayRendering();
		List<DrawnVertices.Batch> batches = DrawnVertices.batches(() -> client.ingameGUI.renderGameOverlay(1.0F));
		player.timeInPortal = 0.0F;
		player.prevTimeInPortal = 0.0F;
		player.removePotionEffect(Potion.confusion.id);
		if (client.getTextureManager().getTexture(NAUSEA) == null) {
			return "none";
		}
		int texture = client.getTextureManager().getTexture(NAUSEA).getGlTextureId();
		for (DrawnVertices.Batch batch : batches) {
			if (batch.state.texture == texture) {
				float[] color = batch.state.color;
				Vec3 first = corner(batch, 1);
				Vec3 second = corner(batch, 3);
				double screen = new ScaledResolution(client).getScaledWidth_double();
				return String.format(Locale.ROOT, "%d %d %d, %.2f times the screen, added: %s", Math.round(color[0] * 255), Math.round(color[1] * 255),
						Math.round(color[2] * 255), Math.abs(first.xCoord - second.xCoord) / screen,
						batch.state.source == GL11.GL_ONE && batch.state.destination == GL11.GL_ONE);
			}
		}
		return "none";
	}

	private static Vec3 corner(final DrawnVertices.Batch batch, final int index) {
		DrawnVertices.Vertex vertex = batch.vertices.get(index);
		return ModelView.transform(batch.state.place, vertex.x, vertex.y, vertex.z);
	}

	// Biomes

	private static void checkBiomeBlend(final ClientGameTestContext context) {
		context.runCommand("tp @p 8.5 " + GROUND + " 2.5 0 50");
		context.waitFor("the player beside the biomes", client -> client.thePlayer.posX > 8.0 && client.thePlayer.posX < 9.0);
		context.runOnClient(client -> {
			byte[] biomes = client.theWorld.getChunkFromChunkCoords(0, 0).getBiomeArray();
			for (int i = 0; i < biomes.length; i++) {
				biomes[i] = (byte) ((i & 15) < 8 ? BiomeGenBase.desert.biomeID : BiomeGenBase.jungle.biomeID);
			}
		});
		IntUnaryOperator[] resolvers = {x -> biome(x).getGrassColorAtPos(new BlockPos(x, GROUND, 8)),
				x -> biome(x).getFoliageColorAtPos(new BlockPos(x, GROUND, 8)), x -> biome(x).getWaterColorMultiplier()};
		for (int radius : new int[] {1, 0, 3, 7}) {
			set(context, NewerOption.BIOME_BLEND, radius);
			Object before = context.computeOnClient(client -> Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum"));
			context.waitTicks(2);
			boolean isNew = before != context.computeOnClient(client -> Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum"));
			check(isNew == (radius != 1), "all chunks should be drawn again exactly after a change, not so with a radius of " + radius);
			BlockPos pos = new BlockPos(8, GROUND, 8);
			int[] found = context.computeOnClient(client -> new int[] {BiomeColorHelper.getGrassColorAtPos(client.theWorld, pos),
					BiomeColorHelper.getFoliageColorAtPos(client.theWorld, pos), BiomeColorHelper.getWaterColorAtPos(client.theWorld, pos)});
			for (int i = 0; i < resolvers.length; i++) {
				int expected = mix(resolvers[i], 8, radius);
				LOGGER.info("With a radius of {}, color {} is {}, and {} in one biome", radius, i, hex(found[i]), hex(resolvers[i].applyAsInt(8)));
				check(found[i] == expected, "with a radius of " + radius + ", color " + i + " should be " + hex(expected) + ", but was " + hex(found[i]));
			}
			if (radius == 1 || radius == 7) {
				context.waitTicks(20);
				context.takeScreenshot("version-biome-blend-" + radius);
			}
		}
	}

	private static BiomeGenBase biome(final int x) {
		return x < 8 ? BiomeGenBase.desert : BiomeGenBase.jungle;
	}

	private static String hex(final int color) {
		return String.format(Locale.ROOT, "%06x", color & 0xFFFFFF);
	}

	/** Every row across the border has the same colors, so one of them is enough. */
	private static int mix(final IntUnaryOperator colors, final int middle, final int radius) {
		int mixed = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int sum = 0;
			for (int x = middle - radius; x <= middle + radius; x++) {
				sum += (colors.applyAsInt(x) >> shift & 0xFF) * (2 * radius + 1);
			}
			mixed |= sum / ((2 * radius + 1) * (2 * radius + 1)) << shift;
		}
		return mixed;
	}

	/** Colors near a chunk change when it arrives, as far as they are mixed. */
	private static void checkNewChunks(final ClientGameTestContext context) {
		for (int radius : new int[] {0, 1, 7}) {
			set(context, NewerOption.BIOME_BLEND, radius);
			context.waitTicks(2);
			List<String> ranges = context.computeOnClient(client -> {
				Chunk chunk = client.theWorld.getChunkFromChunkCoords(1, 1);
				RedrawnRanges redrawn = new RedrawnRanges();
				client.theWorld.addWorldAccess(redrawn);
				client.getNetHandler().handleChunkData(new S21PacketChunkData(chunk, true, WHOLE_CHUNK));
				client.getNetHandler().handleMapChunkBulk(new S26PacketMapChunkBulk(Collections.singletonList(chunk)));
				client.theWorld.removeWorldAccess(redrawn);
				return redrawn.ranges;
			});
			String expected = radius == 7 ? "10 10 37 37" : "16 16 31 31";
			LOGGER.info("With a radius of {}, a new chunk draws {} again", radius, ranges);
			check(Collections.frequency(ranges, expected) == 2, "with a radius of " + radius + " a new chunk should draw " + expected
					+ " again, but drew " + ranges);
		}
		set(context, NewerOption.BIOME_BLEND, NewerOption.BIOME_BLEND.defaultValue());
	}

	/** Remembers the blocks from west to east and north to south that the game draws again. */
	private static final class RedrawnRanges implements IWorldAccess {
		private final List<String> ranges = new ArrayList<>();

		@Override
		public void markBlockRangeForRenderUpdate(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
			this.ranges.add(x1 + " " + z1 + " " + x2 + " " + z2);
		}

		@Override
		public void markBlockForUpdate(final BlockPos pos) {
		}

		@Override
		public void notifyLightSet(final BlockPos pos) {
		}

		@Override
		public void playSound(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
		}

		@Override
		public void playSoundToNearExcept(final EntityPlayer except, final String name, final double x, final double y, final double z,
				final float volume, final float pitch) {
		}

		@Override
		public void spawnParticle(final int id, final boolean ignoreRange, final double x, final double y, final double z, final double speedX,
				final double speedY, final double speedZ, final int... parameters) {
		}

		@Override
		public void onEntityAdded(final Entity entity) {
		}

		@Override
		public void onEntityRemoved(final Entity entity) {
		}

		@Override
		public void playRecord(final String name, final BlockPos pos) {
		}

		@Override
		public void broadcastSound(final int sound, final BlockPos pos, final int data) {
		}

		@Override
		public void playAuxSFX(final EntityPlayer player, final int type, final BlockPos pos, final int data) {
		}

		@Override
		public void sendBlockBreakProgress(final int breaker, final BlockPos pos, final int progress) {
		}
	}

	// Outline

	private static void checkOutline(final ClientGameTestContext context) {
		BlockPos pos = new BlockPos(8, GROUND, 4);
		context.runCommand("tp @p 8.5 " + GROUND + " 2.5 0 35");
		context.runCommand("setblock 8 " + (GROUND - 1) + " 4 farmland");
		// Vanilla draws the box of stone, and the mod the shape of wheat in 26.4.1.
		Settings.choose(context, Features.CROP_OUTLINE, GameVersion.V26_4_1);
		for (Block block : new Block[] {Blocks.stone, Blocks.wheat}) {
			context.runCommand("setblock 8 " + GROUND + " 4 " + Block.blockRegistry.getNameForObject(block) + (block == Blocks.wheat ? " 7" : ""));
			context.waitFor("the block under the crosshair", client -> client.theWorld.getBlockState(pos).getBlock() == block
					&& pos.equals(client.objectMouseOver.getBlockPos()));
			List<String> vanilla = lines(context);
			check(vanilla.equals(Collections.singletonList("0 0 0, 2.0 wide")), "1.8.9 should draw a thin black outline, but drew " + vanilla);
			set(context, NewerOption.CONTRAST_OUTLINE, 1);
			List<String> bright = lines(context);
			LOGGER.info("The outline of {} is {} in 1.8.9 and {} with the option", block, vanilla, bright);
			check(bright.equals(Arrays.asList("0 0 0, 7.0 wide", "87 255 225, 2.5 wide")), "the bold outline should have a border, but was " + bright);
			context.takeScreenshot("version-bold-outline-" + (block == Blocks.stone ? "stone" : "wheat"));
			set(context, NewerOption.CONTRAST_OUTLINE, 0);
		}
		Settings.choose(context, Features.CROP_OUTLINE, GameVersion.VANILLA);
	}

	private static List<String> lines(final ClientGameTestContext context) {
		DrawnOutline.forget();
		context.waitForFrames(3);
		return DrawnOutline.lines();
	}

	// Auto-Jump

	private static void checkAutoJump(final ClientGameTestContext context) {
		Course course = new Course(context);
		IBlockState stone = Blocks.stone.getDefaultState();
		course.clear(new BlockPos(-4, GROUND, -4), new BlockPos(4, GROUND + 6, 12));

		set(context, NewerOption.AUTO_JUMP, 1);
		check(highestJump(context, course) == 0.0, "the player should not jump without an obstacle");
		course.fill(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND, OBSTACLE + 1), stone);
		check(walksUp(context, course), "the player should jump onto a block");
		check(context.computeOnClient(client -> !client.thePlayer.movementInput.jump), "the player should not go on jumping");
		set(context, NewerOption.AUTO_JUMP, 0);
		check(!walksUp(context, course), "without the option, a block should stop the player");
		set(context, NewerOption.AUTO_JUMP, 1);
		context.holdKey(settings -> settings.keyBindSneak);
		check(!walksUp(context, course), "a sneaking player should not jump");
		context.releaseKey(settings -> settings.keyBindSneak);
		context.waitTicks(3);

		// Vanilla's player jumps 1.25 blocks high.
		course.fill(new BlockPos(-2, GROUND + 1, OBSTACLE), new BlockPos(2, GROUND + 1, OBSTACLE + 1), stone);
		check(highestJump(context, course) == 0.0, "the player should not jump at a wall");
		context.runCommand("effect @p 8 1000 1 true");
		context.waitFor("the effect", client -> client.thePlayer.isPotionActive(Potion.jump));
		check(walksUp(context, course), "the player should jump onto a wall that Jump Boost is enough for");
		context.runCommand("effect @p clear");
		context.waitFor("no effect", client -> !client.thePlayer.isPotionActive(Potion.jump));
		course.clear(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND + 1, OBSTACLE + 1));
		course.fill(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND, OBSTACLE + 1), Blocks.oak_fence.getDefaultState());
		check(highestJump(context, course) == 0.0, "the player should not jump at a fence");
		course.fill(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND, OBSTACLE + 1), Blocks.stone_slab.getDefaultState());
		check(highestJump(context, course) == 0.5, "the player should step onto a slab without jumping");
		course.fill(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND, OBSTACLE + 1), stone);
		course.fill(new BlockPos(-2, GROUND + 2, -1), new BlockPos(2, GROUND + 2, OBSTACLE - 1), stone);
		check(highestJump(context, course) == 0.0, "the player should not jump below a ceiling");
		course.clear(new BlockPos(-2, GROUND, -1), new BlockPos(2, GROUND + 2, OBSTACLE + 1));

		// The jump is no tap of the key: for a player who has just tapped it, the next tap would mean to fly.
		context.runCommand("gamemode 1 @p");
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.allowFlying);
		course.fill(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND, OBSTACLE + 1), stone);
		course.stand(0.5, GROUND, 0.5, 0.0F);
		context.holdKey(settings -> settings.keyBindForward);
		for (int tick = 0; tick < WALK_TICKS && context.computeOnClient(client -> client.thePlayer.posZ < OBSTACLE + 0.5); tick++) {
			context.runOnClient(client -> Internals.set(client.thePlayer, EntityPlayer.class, "flyToggleTimer", TAP_TICKS));
			context.waitTick();
		}
		context.releaseKey(settings -> settings.keyBindForward);
		check(context.computeOnClient(client -> client.thePlayer.posY > GROUND && !client.thePlayer.capabilities.isFlying),
				"Auto-Jump should not make the player fly");
		context.runCommand("gamemode 0 @p");
		course.clear(new BlockPos(-2, GROUND, OBSTACLE), new BlockPos(2, GROUND + 1, OBSTACLE + 1));
		set(context, NewerOption.AUTO_JUMP, 0);
	}

	/** Whether the player is on something after walking forwards. */
	private static boolean walksUp(final ClientGameTestContext context, final Course course) {
		highestJump(context, course);
		return context.computeOnClient(client -> client.thePlayer.posY > GROUND);
	}

	/** How high the feet get while the player walks forwards. */
	private static double highestJump(final ClientGameTestContext context, final Course course) {
		course.stand(0.5, GROUND, 0.5, 0.0F);
		context.holdKey(settings -> settings.keyBindForward);
		double highest = 0.0;
		for (int tick = 0; tick < WALK_TICKS; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.posY - GROUND));
			if (context.computeOnClient(client -> client.thePlayer.posZ > OBSTACLE + 1.5)) {
				break;
			}
		}
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(5);
		LOGGER.info("Walking on, the feet get {} blocks high and the player to {}", highest,
				context.computeOnClient(client -> client.thePlayer.getPositionVector()));
		return highest;
	}
}
