package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.assets.NewerAssetsScreen;
import com.urntt.version.client.config.ConfigScreenAccess;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.hud.AirBubbles;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/**
 * Checks when the player is asked about the newer release's sounds and textures, what the game uses without them, and
 * that a real download from Mojang's servers replaces it. Needs a computer without that release, and the internet.
 */
final class VersionAssetsGameTest implements ClientGameTest {
	private static final String TEXTS = "screen.version.newer_assets.";
	/** The download may fail for reasons outside the test. */
	private static final int DOWNLOAD_ATTEMPTS = 3;
	/** Enough picks to see every sound of an event. */
	private static final int PICKS = 500;
	/** The row of the empty bubble's upper edge in both drawings. */
	private static final int OWN_EDGE = 1;
	private static final int NEWER_EDGE = 2;

	@Override
	public void run(final ClientGameTestContext context) {
		int total = context.computeOnClient(client -> ClientProxy.newerAssets().total());
		check(context.computeOnClient(client -> NewerAssetsAccess.missing()).size() == total,
				"this test needs a computer on which no launcher has installed the newer release");
		checkOwnFiles(context);
		checkQuestion(context);
		checkDownload(context);
		checkNewerFiles(context);
		checkLaterQuestion(context);
		Map<String, List<String>> events = context.computeOnClient(client -> NewerAssetsAccess.soundEvents());
		Set<String> sounds = new TreeSet<>();
		events.values().forEach(sounds::addAll);
		SoundEngine.checkFiles(sounds);
		SoundEngine.checkRush(context, events.keySet(), sounds);
	}

	private static void checkOwnFiles(final ClientGameTestContext context) {
		String strong = sounds(context, NewerSounds.ATTACK_STRONG);
		check(strong.equals("[minecraft:sounds/dig/cloth1.ogg, minecraft:sounds/dig/cloth2.ogg, minecraft:sounds/dig/cloth3.ogg, "
				+ "minecraft:sounds/dig/cloth4.ogg]"), "without the newer sounds, a hit should sound like cloth, was " + strong);
		int color = texturePixel(context, OWN_EDGE);
		check(color == 0xBE28345C, "without the newer textures, the mod's own should be used, was " + Integer.toHexString(color));
	}

	/** Closing the settings asks once a feature needs the files; the answer is kept, and putting it off lasts for the session. */
	private static void checkQuestion(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(true));
		openAndCloseSettings(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu),
				"nothing should ask while every feature behaves like 1.8.9");

		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(false));
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		openAndCloseSettings(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu),
				"a player who declined should not be asked again");

		context.runOnClient(client -> NewerAssetsAccess.forgetAnswer());
		// With this feature, the question has the most text.
		Settings.choose(context, Features.MUSIC, GameVersion.V26_4_1);
		for (String language : new String[] {"zh_CN", "en_US"}) {
			context.switchLanguage(language);
			context.setScreen(() -> ClientProxy.newerAssets().screen(new GuiMainMenu()));
			context.takeScreenshot("version-newer-assets-" + language);
			int room = context.computeOnClient(client -> NewerAssetsAccess.roomBelowText(screen(), client.fontRendererObj));
			LOGGER.info("The question in {} leaves {} pixels above the buttons", language, room);
			check(room > 0, "the question in " + language + " should end above the buttons, but " + room + " pixels are left");
		}
		context.setScreen(GuiMainMenu::new);
		Settings.choose(context, Features.MUSIC, GameVersion.VANILLA);

		context.runOnClient(client -> NewerAssetsAccess.askAgain());
		openAndCloseSettings(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof NewerAssetsScreen),
				"closing the settings should ask about the missing sounds");
		check(!context.computeOnClient(client -> NewerAssetsAccess.areDownloadsAllowed()), "nothing should be allowed before the answer");
		context.runOnClient(client -> escape());
		context.waitTick();
		openAndCloseSettings(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu),
				"a player who put it off should not be asked again before the game starts again");

		context.runOnClient(client -> NewerAssetsAccess.askAgain());
		context.setScreen(GuiMainMenu::new);
		check(context.computeOnClient(client -> client.currentScreen instanceof NewerAssetsScreen), "the title screen should ask too");
		press(context, "decline");
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu), "declining should lead to the title screen");
		context.runOnClient(client -> NewerAssetsAccess.askAgain());
		context.setScreen(GuiMainMenu::new);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu), "the answer should be kept");
	}

	/** Downloads the real files with the button in the settings. */
	private static void checkDownload(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(new GuiMainMenu()));
		context.runOnClient(client -> ConfigScreenAccess.scrollTo((VersionConfigScreen) client.currentScreen, SettingKeys.NEWER_ASSETS));
		context.waitForFrames(2);
		context.runOnClient(client -> ConfigScreenAccess.click((VersionConfigScreen) client.currentScreen, SettingKeys.NEWER_ASSETS));
		context.waitTick();
		press(context, "download");
		check(context.computeOnClient(client -> NewerAssetsAccess.areDownloadsAllowed()), "the answer should be saved");
		context.tryTakeScreenshot("version-newer-assets-download");
		for (int attempt = 1; ; attempt++) {
			context.waitFor("the download", client -> !(client.currentScreen instanceof NewerAssetsScreen)
					|| NewerAssetsAccess.captions(screen()).contains(I18n.format(TEXTS + "retry")));
			if (context.computeOnClient(client -> !(client.currentScreen instanceof NewerAssetsScreen))) {
				break;
			}
			context.takeScreenshot("version-newer-assets-failed-" + attempt);
			check(attempt < DOWNLOAD_ATTEMPTS, "the download should work, see the log for the reason");
			press(context, "retry");
		}
		check(context.computeOnClient(client -> client.currentScreen instanceof VersionConfigScreen),
				"after the download, the settings should be open again");
		check(context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty(), "every file should be there");
		String caption = context.computeOnClient(client -> ConfigScreenAccess.buttons((VersionConfigScreen) client.currentScreen)
				.get(SettingKeys.NEWER_ASSETS).displayString);
		int total = context.computeOnClient(client -> ClientProxy.newerAssets().total());
		check(caption.contains(total + "/" + total), "the settings should show that all files are there, was " + caption);
		context.setScreen(GuiMainMenu::new);
	}

	/** Songs and names come when they are needed, so the mod still has to ask about them when it has everything else. */
	private static void checkLaterQuestion(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.forgetAnswer());
		context.runOnClient(client -> NewerAssetsAccess.askAgain());
		openAndCloseSettings(context);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiMainMenu), "nothing should ask without a reason");
		for (Feature feature : new Feature[] {Features.MUSIC, Features.NAMES}) {
			Settings.choose(context, feature, GameVersion.V26_4_1);
			openAndCloseSettings(context);
			check(context.computeOnClient(client -> client.currentScreen instanceof NewerAssetsScreen), "the mod should ask before it downloads for " + feature);
			context.takeScreenshot("version-newer-assets-" + feature.id());
			List<String> lines = context.computeOnClient(client -> NewerAssetsAccess.lines(screen()));
			LOGGER.info("The question for {} is {}", feature, lines);
			check(String.join(" ", lines).contains("Background music"), "the question should be about music and names, was " + lines);
			if (feature == Features.MUSIC) {
				context.runOnClient(client -> escape());
				context.waitTick();
				Settings.choose(context, feature, GameVersion.VANILLA);
				context.runOnClient(client -> NewerAssetsAccess.askAgain());
			}
		}
		press(context, "download");
		// There is nothing to download now.
		context.waitFor("the title screen", client -> client.currentScreen instanceof GuiMainMenu);
		check(context.computeOnClient(client -> NewerAssetsAccess.areDownloadsAllowed()), "the answer should be saved");
		Settings.choose(context, Features.NAMES, GameVersion.VANILLA);
		context.runOnClient(client -> NewerAssetsAccess.askAgain());
	}

	private static void checkNewerFiles(final ClientGameTestContext context) {
		for (String event : new String[] {NewerSounds.ATTACK_STRONG, NewerSounds.ATTACK_SWEEP, NewerSounds.ARMOR_IRON,
				NewerSounds.BUBBLE_POP}) {
			TreeSet<String> expected = new TreeSet<>();
			for (String path : context.computeOnClient(client -> NewerAssetsAccess.filesOf(event))) {
				expected.add(VersionMod.MOD_ID + ":" + path);
			}
			String actual = sounds(context, event);
			LOGGER.info("{} plays {}", event, actual);
			check(!expected.isEmpty() && actual.equals(expected.toString()), event + " should play " + expected + ", was " + actual);
		}
		int color = texturePixel(context, NEWER_EDGE);
		LOGGER.info("The empty bubble's pixel has the color {}", Integer.toHexString(color));
		check(color == 0xFF000000, "the newer texture should be used, was " + Integer.toHexString(color));
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
	}

	private static void openAndCloseSettings(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(new GuiMainMenu()));
		context.runOnClient(client -> ConfigScreenAccess.escape((VersionConfigScreen) client.currentScreen));
		context.waitTick();
	}

	private static void press(final ClientGameTestContext context, final String button) {
		context.runOnClient(client -> NewerAssetsAccess.press(screen(), I18n.format(TEXTS + button)));
		context.waitTick();
	}

	private static void escape() {
		try {
			NewerAssetsAccess.escape(screen());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static NewerAssetsScreen screen() {
		Object screen = Minecraft.getMinecraft().currentScreen;
		check(screen instanceof NewerAssetsScreen, "the screen about the files should be open, but it was " + screen);
		return (NewerAssetsScreen) screen;
	}

	/** The files {@code event} chooses from at random. */
	private static String sounds(final ClientGameTestContext context, final String event) {
		return context.computeOnClient(client -> {
			SoundEventAccessorComposite sound = client.getSoundHandler().getSound(new ResourceLocation(VersionMod.MOD_ID, event));
			TreeSet<String> files = new TreeSet<>();
			for (int i = 0; i < PICKS; i++) {
				files.add(sound.cloneEntry().getSoundPoolEntryLocation().toString());
			}
			return files.toString();
		});
	}

	/** A pixel in the middle of the empty bubble's edge; the newer drawing is smaller than the mod's own. */
	private static int texturePixel(final ClientGameTestContext context, final int y) {
		return context.computeOnClient(client -> {
			try {
				BufferedImage image = ImageIO.read(client.getResourceManager().getResource(AirBubbles.EMPTY_TEXTURE).getInputStream());
				return image.getRGB(4, y);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}
}
