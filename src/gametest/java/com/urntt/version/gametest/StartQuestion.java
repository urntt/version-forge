package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.assets.NewerAssetsScreen;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.fml.common.Loader;

/**
 * Checks that a player who needs the newer release's files is asked about them as the game starts, and sees the
 * question. No later test can check that: Forge's loading screen changes OpenGL's state just as the title screen opens.
 */
final class StartQuestion {
	/** The question has 62 colors; without textures, only 7 of its shapes' and texts' own colors are left. */
	private static final int MIN_COLORS = 30;

	private StartQuestion() {
	}

	/** Makes a feature need the files, before the title screen opens. The tests change the mod's own settings. */
	static void prepare() {
		if (Loader.isModLoaded(OneConfigBridge.MOD_ID)) {
			ClientProxy.config().setMode(ConfigMode.CUSTOM);
		}
		ClientProxy.config().setVersion(Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
	}

	/** Runs before every other test, and answers the question with "no" for them. */
	static void check(final ClientGameTestContext context) {
		if (context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty()) {
			LOGGER.info("A launcher on this computer has the newer release's files, so nothing asks about them");
		} else {
			context.waitFor("the question at the start of the game", client -> client.currentScreen instanceof NewerAssetsScreen);
			int colors = colorsIn(context.takeScreenshot("version-newer-assets-start"));
			LOGGER.info("The question at the start of the game has {} colors", colors);
			ClientGameTestContext.check(colors > MIN_COLORS, "the question at the start of the game should be visible, but it has "
					+ colors + " colors");
		}
		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(false));
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
		context.setScreen(GuiMainMenu::new);
	}

	private static int colorsIn(final File screenshot) {
		BufferedImage image;
		try {
			image = ImageIO.read(screenshot);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Set<Integer> colors = new HashSet<>();
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				colors.add(image.getRGB(x, y));
			}
		}
		return colors.size();
	}
}
