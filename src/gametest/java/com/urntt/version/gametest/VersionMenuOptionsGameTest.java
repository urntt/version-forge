package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.start.DarkStart;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiButtonLanguage;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiLockIconButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraftforge.fml.client.SplashProgress;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.util.vector.Matrix4f;

/** The options for what menus, the title screen, and the start of the game look like. */
final class VersionMenuOptionsGameTest implements ClientGameTest {
	private static final int COLORS = WorldPicture.COLORS;
	private static final int BYTE = 0xFF;
	private static final int BRIGHT = 0x57FFE1;
	private static final int UNUSABLE = 0xB88BF8;
	private static final int POINTED = 0x0D4039;
	private static final int ON = 1;

	@Override
	public void run(final ClientGameTestContext context) {
		checkSplashText(context);
		checkPanorama(context);
		checkStart(context);
		checkBackground(context);
		context.createWorld();
		try {
			checkBlur(context);
			checkBlurredScreens(context);
			checkButtons(context);
			checkHighContrast(context);
		} finally {
			context.runOnClient(client -> {
				for (NewerOption option : NewerOption.values()) {
					set(option, option.defaultValue());
				}
			});
		}
		context.leaveWorld();
	}

	private static void set(final NewerOption option, final int value) {
		ClientProxy.config().setOption(option, value);
	}

	/** The colors of what the framebuffer that is bound right now has, from the bottom left. */
	private static int[] read(final Minecraft client) {
		ByteBuffer bytes = BufferUtils.createByteBuffer(client.displayWidth * client.displayHeight * 4);
		GL11.glReadPixels(0, 0, client.displayWidth, client.displayHeight, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bytes);
		int[] colors = new int[client.displayWidth * client.displayHeight * COLORS];
		for (int i = 0; i < colors.length; i++) {
			colors[i] = bytes.get(i / COLORS * 4 + i % COLORS) & BYTE;
		}
		return colors;
	}

	/** One color, at a place as the screens count them. */
	private static int color(final Minecraft client, final int[] picture, final int x, final int y) {
		int scale = client.displayWidth / client.currentScreen.width;
		int index = ((client.displayHeight - 1 - y * scale) * client.displayWidth + x * scale) * COLORS;
		return picture[index] << 16 | picture[index + 1] << 8 | picture[index + 2];
	}

	/** The picture after {@code draw} has drawn something in the units of the screens. */
	private static int[] picture(final Minecraft client, final Runnable draw) {
		client.getFramebuffer().bindFramebuffer(true);
		client.entityRenderer.setupOverlayRendering();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		draw.run();
		return read(client);
	}

	// The title screen

	private static void checkSplashText(final ClientGameTestContext context) {
		for (int option : new int[] {0, ON}) {
			context.runOnClient(client -> set(NewerOption.HIDE_SPLASH_TEXTS, option));
			context.setScreen(GuiMainMenu::new);
			context.waitForFrames(2);
			context.runOnClient(client -> {
				Internals.set(client.currentScreen, GuiMainMenu.class, "splashText", "A splash");
				List<String> texts = DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).stream().map(text -> text.text).collect(Collectors.toList());
				check(texts.contains("A splash") == (option == 0) && texts.size() > 3, "the title screen should " + (option == 0 ? "" : "not ")
						+ "have its yellow text, but has " + texts);
			});
		}
		context.runOnClient(client -> set(NewerOption.HIDE_SPLASH_TEXTS, 0));
	}

	/** Where the landscape is after the title screen has been shown for some ticks. */
	private static Matrix4f panorama(final GuiScreen screen, final float partialTicks) {
		return DrawnVertices.batches(() -> Internals.call(Internals.method(GuiMainMenu.class, "drawPanorama", int.class, int.class, float.class), screen, 0, 0,
				partialTicks)).get(0).state.place;
	}

	private static Matrix4f panorama(final Minecraft client, final int percent, final int ticks, final float partialTicks) {
		set(NewerOption.PANORAMA_SPEED, percent);
		GuiMainMenu screen = new GuiMainMenu();
		screen.setWorldAndResolution(client, client.currentScreen.width, client.currentScreen.height);
		for (int tick = 0; tick < ticks; tick++) {
			screen.updateScreen();
		}
		// What vanilla counts stays what it was, for whoever reads it.
		check((int) Internals.get(screen, GuiMainMenu.class, "panoramaTimer") == ticks, "the game should count " + ticks + " ticks");
		return panorama(screen, partialTicks);
	}

	private static double difference(final Matrix4f first, final Matrix4f second) {
		return Math.max(Math.max(Math.abs(first.m00 - second.m00), Math.abs(first.m20 - second.m20)),
				Math.max(Math.abs(first.m11 - second.m11), Math.abs(first.m21 - second.m21)));
	}

	private static void checkPanorama(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Matrix4f start = panorama(client, 0, 1, 0.0F);
			Matrix4f whole = panorama(client, 100, 200, 1.0F);
			double still = difference(start, panorama(client, 0, 200, 1.0F));
			double half = difference(whole, panorama(client, 50, 400, 1.0F));
			double between = difference(panorama(client, 100, 200, 0.0F), panorama(client, 100, 199, 1.0F));
			double turned = Math.toDegrees(Math.atan2(whole.m20, whole.m00) - Math.atan2(start.m20, start.m00));
			LOGGER.info("The landscape turns by {} degrees in 200 ticks, by {} without the speed, and by the same but {} in 400 with half of it", turned, still, half);
			check(Math.abs(Math.abs(turned) - 20.0) < 1.0, "the landscape should turn by 20 degrees in 200 ticks, but turns by " + turned);
			check(still < 1.0E-5, "the landscape should stand still at 0 %");
			check(half < 1.0E-4, "the landscape should turn half as fast at 50 %");
			check(between < 1.0E-4, "the landscape should turn evenly between two ticks");
			set(NewerOption.PANORAMA_SPEED, 100);
		});
	}

	// The start of the game

	private static boolean isDark(final Path path) {
		return (boolean) Internals.call(Internals.method(DarkStart.class, "read", Path.class), null, path);
	}

	private static void checkStart(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Path config = client.mcDataDir.toPath().resolve("config").resolve("version.json");
			for (int option : new int[] {ON, 0}) {
				set(NewerOption.MONOCHROME_LOGO, option);
				try {
					String settings = new String(Files.readAllBytes(config), StandardCharsets.UTF_8);
					check(isDark(config) == (option == ON), "the game should know how to start next time, but has " + settings);
				} catch (IOException e) {
					throw new AssertionError(e);
				}
			}
			for (boolean isDark : new boolean[] {false, true}) {
				Internals.set(null, DarkStart.class, "isOn", isDark);
				for (boolean isForges : new boolean[] {false, true}) {
					checkStart(client, isForges, isDark);
				}
			}
			Internals.set(null, DarkStart.class, "isOn", false);
		});
	}

	/** What the window has after the game has shown one of its pictures. */
	private static void checkStart(final Minecraft client, final boolean isForges, final boolean isDark) {
		if (isForges) {
			// It has ended once. Another thread draws it, of whose changes the game would not know here.
			Internals.set(null, SplashProgress.class, "done", false);
			GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
			SplashProgress.start();
			try {
				Thread.sleep(700L);
			} catch (InterruptedException e) {
				throw new AssertionError(e);
			}
			SplashProgress.finish();
			GL11.glPopAttrib();
		} else {
			Internals.call(Internals.method(Minecraft.class, "drawSplashScreen", TextureManager.class), client, client.getTextureManager());
		}
		OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, 0);
		int usual = GL11.glGetInteger(GL11.GL_READ_BUFFER);
		// Mesa copies the picture to the window, and keeps it.
		GL11.glReadBuffer(GL11.GL_BACK);
		int[] picture = read(client);
		GL11.glReadBuffer(usual);
		int white = 0;
		int black = 0;
		int red = 0;
		for (int i = 0; i < picture.length; i += COLORS) {
			white += Math.min(picture[i], Math.min(picture[i + 1], picture[i + 2])) > 240 ? 1 : 0;
			black += Math.max(picture[i], Math.max(picture[i + 1], picture[i + 2])) < 15 ? 1 : 0;
			red += picture[i] > picture[i + 1] + 60 ? 1 : 0;
		}
		String what = (isForges ? "Forge's" : "the game's") + " " + (isDark ? "dark" : "usual") + " start";
		int pixels = picture.length / COLORS;
		LOGGER.info("{} has {} white, {} black, and {} red of {} pixels", what, white, black, red, pixels);
		save(client, picture, "version-start-" + (isForges ? "forge" : "vanilla") + (isDark ? "-dark" : ""));
		check((isDark ? black : white) > pixels * 0.8, what + " should be " + (isDark ? "black" : "white"));
		check((isDark ? white : red) > pixels * 0.005, what + " should show the logo");
		check(!isDark || red == 0, what + " should have no red, but has " + red + " red pixels");
	}

	/** The window is not what the other screenshots are taken of. */
	private static void save(final Minecraft client, final int[] picture, final String name) {
		BufferedImage image = new BufferedImage(client.displayWidth, client.displayHeight, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < picture.length; i += COLORS) {
			int pixel = i / COLORS;
			image.setRGB(pixel % client.displayWidth, client.displayHeight - 1 - pixel / client.displayWidth, picture[i] << 16 | picture[i + 1] << 8 | picture[i + 2]);
		}
		try {
			File directory = new File(client.mcDataDir, "screenshots");
			Files.createDirectories(directory.toPath());
			ImageIO.write(image, "png", new File(directory, name + ".png"));
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	// The blur

	private static void nextFrame() {
		TickEvent.RenderTickEvent start = new TickEvent.RenderTickEvent(TickEvent.Phase.START, 1.0F);
		ClientProxy.menuBlur().onFrame(start);
	}

	private static void checkBlur(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 20.0F;
			GuiScreen menu = new GuiIngameMenu();
			for (int radius : new int[] {0, 1, 5, 10}) {
				set(NewerOption.MENU_BLUR, radius);
				int[] sharp = WorldPicture.draw(client, 0.0F, 20.0F);
				Framebuffer framebuffer = client.getFramebuffer();
				int filter = framebuffer.framebufferFilter;
				nextFrame();
				GlStateManager.enableBlend();
				ClientProxy.menuBlur().beforeBackground(client, menu);
				check(GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING) == framebuffer.framebufferObject && GL11.glIsEnabled(GL11.GL_BLEND)
						&& GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == 0 && framebuffer.framebufferFilter == filter, "the blur should leave everything as it was");
				int[] blurred = read(client);
				double[] expected = Arrays.stream(sharp).asDoubleStream().toArray();
				for (int time = 0; time < 3; time++) {
					expected = average(expected, client.displayWidth, client.displayHeight, COLORS, radius, true);
					expected = average(expected, client.displayWidth, client.displayHeight, COLORS, radius, false);
				}
				double worst = 0.0;
				double change = 0.0;
				for (int i = 0; i < sharp.length; i++) {
					worst = Math.max(worst, Math.abs(blurred[i] - expected[i]));
					change = Math.max(change, Math.abs(blurred[i] - sharp[i]));
				}
				LOGGER.info("A blur of {} changes the picture by up to {} of 255, and is off by {} at most", radius, change, worst);
				check(worst < 4.0, "a blur of " + radius + " should be the average of the pixels around, but is off by " + worst);
				check(change > 30.0 == radius > 0, "a blur of " + radius + " changes the picture by up to " + change);
				// Some menus draw their background twice.
				ClientProxy.menuBlur().beforeBackground(client, menu);
				check(Arrays.equals(blurred, read(client)), "a picture should only be blurred once");
			}
		});
	}

	/** Gives every pixel the average of those up to {@code radius} away, where those at the edges count for all beyond. */
	private static double[] average(final double[] picture, final int width, final int height, final int colors, final int radius, final boolean isSideways) {
		double[] averages = new double[picture.length];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				for (int color = 0; color < colors; color++) {
					double sum = 0.0;
					for (int away = -radius; away <= radius; away++) {
						int fromX = isSideways ? Math.max(0, Math.min(x + away, width - 1)) : x;
						int fromY = isSideways ? y : Math.max(0, Math.min(y + away, height - 1));
						sum += picture[(fromY * width + fromX) * colors + color];
					}
					averages[(y * width + x) * colors + color] = sum / (2 * radius + 1);
				}
			}
		}
		return averages;
	}

	/** How much pixels differ from those next to them in the upper left corner, where no screen has anything. */
	private static double sharpness(final Minecraft client) {
		int[] picture = read(client);
		double sum = 0.0;
		int count = 0;
		for (int y = client.displayHeight / 10; y < client.displayHeight * 4 / 10; y++) {
			for (int x = 0; x < client.displayWidth / 6; x++) {
				int index = (y * client.displayWidth + x) * COLORS;
				sum += Math.abs(picture[index + 1] - picture[index + COLORS + 1]);
				count++;
			}
		}
		return sum / count;
	}

	private static void checkBlurredScreens(final ClientGameTestContext context) {
		double[] menu = new double[2];
		double[] inventory = new double[2];
		for (int i = 0; i < 2; i++) {
			int blur = i * 5;
			context.runOnClient(client -> set(NewerOption.MENU_BLUR, blur));
			context.setScreen(GuiIngameMenu::new);
			menu[i] = sharpness(context);
			if (blur > 0) {
				context.tryTakeScreenshot("version-menu-blur");
			}
			context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
			inventory[i] = sharpness(context);
			context.setScreen(() -> null);
		}
		LOGGER.info("The world behind the menu has a sharpness of {} and {} with a blur, behind the inventory {} and {}", menu[0], menu[1], inventory[0], inventory[1]);
		check(menu[0] > 0.1 && menu[1] < menu[0] / 3.0, "the menu should blur the world");
		check(inventory[1] > inventory[0] * 0.8, "the inventory should not blur the world");
		context.runOnClient(client -> set(NewerOption.MENU_BLUR, 0));
	}

	private static double sharpness(final ClientGameTestContext context) {
		context.waitForFrames(3);
		return context.computeOnClient(client -> {
			client.getFramebuffer().bindFramebuffer(true);
			return sharpness(client);
		});
	}

	// High contrast

	private static void checkBackground(final ClientGameTestContext context) {
		for (int option : new int[] {0, ON}) {
			context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, option));
			context.waitTicks(2);
			context.setScreen(() -> new GuiLanguage(new GuiMainMenu(), Minecraft.getMinecraft().gameSettings, Minecraft.getMinecraft().getLanguageManager()));
			context.waitForFrames(2);
			context.runOnClient(client -> {
				int[] picture = picture(client, () -> client.currentScreen.drawBackground(0));
				Set<Integer> colors = new TreeSet<>();
				for (int x = 0; x < 64; x++) {
					colors.add(color(client, picture, x, 40 + x / 4));
				}
				check(option == ON ? colors.equals(Collections.singleton(0)) : colors.size() > 3, "behind menus outside of a world, the colors " + colors
						+ " are seen with the option " + option);
				List<DrawnVertices.Vertex> drawn = DrawnVertices.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F));
				long edges = drawn.stream().filter(vertex -> vertex.color == 0xFFFF55).count();
				// Two lines with four corners each, drawn with the color of the state, so only the picture shows them.
				int[] list = picture(client, () -> client.currentScreen.drawScreen(0, 0, 1.0F));
				int lines = 0;
				for (int y = 0; y < client.currentScreen.height; y++) {
					lines += color(client, list, 5, y) == 0xFFFF55 ? 1 : 0;
				}
				LOGGER.info("With high contrast {}, the list has {} lines at its edges and {} colors in its background", option, lines, colors.size());
				check(lines == 2 * option && edges == 0, "the list should have " + 2 * option + " lines at its edges, but has " + lines);
			});
			context.tryTakeScreenshot("version-list-contrast-" + option);
		}
		context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, 0));
		context.setScreen(GuiMainMenu::new);
		context.waitTicks(2);
	}

	private static void drawButton(final Minecraft client, final GuiButton button, final boolean isEnabled, final boolean isPointed) {
		button.enabled = isEnabled;
		button.drawButton(client, isPointed ? button.xPosition + 1 : 0, isPointed ? button.yPosition + 1 : 0);
	}

	private static void checkButtons(final ClientGameTestContext context) {
		context.setScreen(GuiIngameMenu::new);
		for (int option : new int[] {ON, 0, ON}) {
			context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, option));
			context.waitTicks(2);
			Consumer<String> checkAll = when -> context.runOnClient(client -> {
				int[] picture = picture(client, () -> {
					Gui.drawRect(0, 0, client.currentScreen.width, client.currentScreen.height, 0xFF808080);
					GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
					drawButton(client, new GuiButton(0, 10, 10, ""), true, false);
					drawButton(client, new GuiButton(1, 10, 40, ""), true, true);
					drawButton(client, new GuiButton(2, 10, 70, ""), false, false);
					drawButton(client, new GuiButtonLanguage(3, 220, 10), true, false);
					GuiLockIconButton lock = new GuiLockIconButton(4, 220, 40);
					lock.func_175229_b(true);
					drawButton(client, lock, true, true);
				});
				int[][] expected = {{10, BRIGHT, 0}, {40, BRIGHT, POINTED}, {70, UNUSABLE, 0}};
				for (int[] button : expected) {
					int edge = color(client, picture, 60, button[0]);
					int inside = color(client, picture, 60, button[0] + 5);
					int corner = color(client, picture, 10, button[0]);
					int right = color(client, picture, 209, button[0] + 10);
					boolean isPainted = edge == button[1] && inside == button[2] && corner == 0x808080 && right == button[1];
					check(isPainted == (option == ON), String.format("the button at %d has the edge %06x, %06x on the right, %06x inside, and %06x at its corner"
							+ " %s with high contrast %d", button[0], edge, right, inside, corner, when, option));
				}
				int globe = 0;
				for (int x = 223; x < 237; x++) {
					for (int y = 13; y < 27; y++) {
						globe += color(client, picture, x, y) == BRIGHT ? 1 : 0;
					}
				}
				int lock = color(client, picture, 226, 50);
				check(option == ON ? globe > 30 && globe < 150 : globe == 0, "the globe has " + globe + " bright pixels " + when + " with high contrast " + option);
				check((lock == BRIGHT) == (option == ON), String.format("the lock has the color %06x %s with high contrast %d", lock, when, option));
				save(client, picture, "version-buttons-contrast-" + option);
			});
			checkAll.accept("at first");
			if (option == ON) {
				context.runOnClient(client -> client.getTextureManager().onResourceManagerReload(client.getResourceManager()));
				checkAll.accept("after the textures were loaded again");
			}
		}
		context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, 0));
		context.setScreen(() -> null);
	}

	/** What lies over the world, and tooltips. */
	private static void checkHighContrast(final ClientGameTestContext context) {
		for (int option : new int[] {0, ON}) {
			context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, option));
			context.waitTicks(2);
			context.setScreen(GuiIngameMenu::new);
			context.waitForFrames(2);
			context.runOnClient(client -> {
				expectColors(client, "behind a menu", () -> client.currentScreen.drawWorldBackground(0), option == ON ? "204 000000" : "192 101010, 208 101010");
				expectColors(client, "of a tooltip", () -> GuiUtils.drawHoveringText(Collections.singletonList("A text"), 50, 50, client.currentScreen.width,
						client.currentScreen.height, -1, client.fontRendererObj), option == ON ? "242 000000, 255 57ffe1" : "80 28007f, 80 5000ff, 240 100010");
			});
			context.tryTakeScreenshot("version-menu-contrast-" + option);
			context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
			context.runOnClient(client -> expectColors(client, "behind the inventory", () -> client.currentScreen.drawWorldBackground(0), "192 101010, 208 101010"));
		}
		context.setScreen(() -> null);
		context.runOnClient(client -> set(NewerOption.HIGH_CONTRAST, 0));
		context.waitTicks(2);
	}

	private static void expectColors(final Minecraft client, final String what, final Runnable draw, final String expected) {
		// The texts of a tooltip have a color, too, but are drawn in another way.
		String found = DrawnVertices.batches(draw).stream().flatMap(batch -> batch.vertices.stream()).filter(vertex -> vertex.alpha > 0)
				.map(vertex -> String.format("%d %06x", vertex.alpha, vertex.color)).distinct()
				.sorted((first, second) -> Integer.compare(Integer.parseInt(first.split(" ")[0]) * 2 + (first.endsWith("ff") ? 1 : 0),
						Integer.parseInt(second.split(" ")[0]) * 2 + (second.endsWith("ff") ? 1 : 0))).collect(Collectors.joining(", "));
		LOGGER.info("The colors {}: {}", what, found);
		check(found.equals(expected), "the colors " + what + " should be " + expected + ", were " + found);
	}
}
