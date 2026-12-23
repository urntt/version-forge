package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.hud.AirBubbles;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.GuiIngameForge;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Reads the HUD's pictures from the frame. */
final class VersionHudGameTest implements ClientGameTest {
	private static final int BUBBLES = 10;
	private static final int SIZE = 9;
	/** The index of the empty bubble among the shapes and their signs: a full, a popping, and an empty bubble. */
	private static final int EMPTY = 2;
	private static final char[] SIGNS = {'O', '*', 'o'};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		PlayedSounds.take(context);
		checkBubbles(context, 300, true, "OOOOOOOOOO");
		checkBubbles(context, 121, true, "OOOO*     ");
		checkBubbles(context, 0, true, "          ");
		checkBubbles(context, 150, false, "          ");
		check(PlayedSounds.take(context).isEmpty(), "1.8.9's bubbles should not be heard");

		Settings.choose(context, Features.AIR_BUBBLES, GameVersion.V26_4_1);
		checkBubbles(context, 300, true, "OOOOOOOOOO");
		// The sixth bubble has popped, and leaves nothing for one tick.
		checkBubbles(context, 150, true, "OOOOO oooo");
		checkBubbles(context, 149, true, "OOOOOooooo");
		checkBubbles(context, 0, true, "oooooooooo");
		checkBubbles(context, 150, false, "OOOOOooooo");
		checkBubbles(context, 300, false, "          ");
		check(PlayedSounds.take(context).isEmpty(), "bubbles should only be heard when they pop");
		checkPopping(context);
		Settings.choose(context, Features.AIR_BUBBLES, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** Each bubble is heard once, though it pops over several frames, and the later ones are louder and higher. */
	private static void checkPopping(final ClientGameTestContext context) {
		checkBubbles(context, 271, true, "OOOOOOOOO*");
		checkBubbles(context, 271, true, "OOOOOOOOO*");
		checkBubbles(context, 121, true, "OOOO*ooooo");
		checkBubbles(context, 1, true, "*ooooooooo");
		// Out of the water, nothing pops, and back in it, the same bubble is heard again.
		checkBubbles(context, 1, false, " ooooooooo");
		checkBubbles(context, 1, true, "*ooooooooo");
		StringBuilder heard = new StringBuilder();
		List<ISound> played = PlayedSounds.take(context);
		for (ISound sound : played) {
			check(sound.getSoundLocation().getResourcePath().equals("ui.hud.bubble_pop"), "was " + sound.getSoundLocation());
			heard.append(String.format("%.1f %.1f, ", sound.getVolume(), sound.getPitch()));
		}
		LOGGER.info("The bubbles pop with the volumes and pitches {}", heard);
		check(heard.toString().equals("0.5 1.0, 0.8 1.1, 1.2 1.5, 1.2 1.5, "), "the bubbles pop with the volumes and pitches " + heard);
	}

	/** Draws the bubbles for {@code air} ticks of air and reads them from the right to the left. */
	private static void checkBubbles(final ClientGameTestContext context, final int air, final boolean underwater,
			final String expected) {
		String bubbles = context.computeOnClient(client -> {
			BlockPos head = new BlockPos(client.thePlayer.getPositionEyes(1.0F));
			IBlockState before = client.theWorld.getBlockState(head);
			int airBefore = client.thePlayer.getAir();
			if (underwater) {
				client.theWorld.setBlockState(head, Blocks.water.getDefaultState(), 0);
			}
			client.thePlayer.setAir(air);
			try {
				return draw(client);
			} finally {
				client.thePlayer.setAir(airBefore);
				client.theWorld.setBlockState(head, before, 0);
			}
		});
		LOGGER.info("With {} ticks of air {} water, the bubbles are \"{}\"", air, underwater ? "under" : "above", bubbles);
		check(bubbles.equals(expected), "with " + air + " ticks of air " + (underwater ? "under" : "above")
				+ " water, the bubbles should be \"" + expected + "\", was \"" + bubbles + "\"");
	}

	private static String draw(final Minecraft client) {
		ScaledResolution resolution = new ScaledResolution(client);
		int scale = resolution.getScaleFactor();
		client.getFramebuffer().bindFramebuffer(true);
		GlStateManager.clearColor(0.0F, 1.0F, 0.0F, 1.0F);
		GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
		client.entityRenderer.setupOverlayRendering();
		GlStateManager.enableAlpha();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		client.getTextureManager().bindTexture(Gui.icons);
		GuiIngameForge.right_height = 39;
		renderAir(client, resolution);
		boolean drawn = GuiIngameForge.right_height == 49;

		int top = resolution.getScaledHeight() - 39;
		boolean[][][] shapes = {shape(client, Gui.icons, 16, 18), shape(client, Gui.icons, 25, 18),
				shape(client, AirBubbles.EMPTY_TEXTURE, 0, 0)};
		StringBuilder bubbles = new StringBuilder();
		for (int bubble = 0; bubble < BUBBLES; bubble++) {
			int left = resolution.getScaledWidth() / 2 + 91 - bubble * 8 - SIZE;
			// Empty bubbles may tremble by a pixel when all of them are empty.
			char sign = '?';
			for (int shift = 1; shift >= 0; shift--) {
				boolean[][] seen = seen(client, left, top + shift, scale);
				for (int shape = 0; shape < shapes.length; shape++) {
					if ((shift == 0 || shape == EMPTY) && same(seen, shapes[shape])) {
						sign = SIGNS[shape];
					}
				}
				if (shift == 0 && same(seen, new boolean[SIZE][SIZE])) {
					sign = ' ';
				}
			}
			bubbles.append(sign);
		}
		check(drawn || bubbles.toString().trim().isEmpty(), "the bubbles should take up a row");
		return bubbles.toString();
	}

	private static void renderAir(final Minecraft client, final ScaledResolution resolution) {
		try {
			Method method = GuiIngameForge.class.getDeclaredMethod("renderAir", int.class, int.class);
			method.setAccessible(true);
			method.invoke(client.ingameGUI, resolution.getScaledWidth(), resolution.getScaledHeight());
		} catch (NoSuchMethodException | IllegalAccessException e) {
			throw new AssertionError(e);
		} catch (InvocationTargetException e) {
			throw new AssertionError(e.getCause());
		}
	}

	/** Which pixels of the 9 x 9 at a place of the screen are not the background, except those the next bubble covers. */
	private static boolean[][] seen(final Minecraft client, final int left, final int top, final int scale) {
		ByteBuffer pixel = BufferUtils.createByteBuffer(16);
		boolean[][] seen = new boolean[SIZE][SIZE];
		for (int x = 1; x < SIZE - 1; x++) {
			for (int y = 0; y < SIZE; y++) {
				GL11.glReadPixels((left + x) * scale + scale / 2, client.displayHeight - 1 - (top + y) * scale - scale / 2, 1, 1,
						GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
				seen[x][y] = (pixel.get(0) & 0xFF) != 0 || (pixel.get(1) & 0xFF) != 0xFF || (pixel.get(2) & 0xFF) != 0;
			}
		}
		return seen;
	}

	/** Which pixels of a texture's 9 x 9 at a place are drawn, leaving out the same ones as {@link #seen}. */
	private static boolean[][] shape(final Minecraft client, final ResourceLocation texture, final int left, final int top) {
		try {
			BufferedImage image = ImageIO.read(client.getResourceManager().getResource(texture).getInputStream());
			boolean[][] shape = new boolean[SIZE][SIZE];
			for (int x = 1; x < SIZE - 1; x++) {
				for (int y = 0; y < SIZE; y++) {
					shape[x][y] = image.getRGB(left + x, top + y) >>> 24 > 25;
				}
			}
			return shape;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static boolean same(final boolean[][] first, final boolean[][] second) {
		return Arrays.deepEquals(first, second);
	}
}
