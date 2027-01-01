package com.urntt.version.client.assets;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.VersionController;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.mixin.client.assets.MinecraftAccessor;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.IResourcePack;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Connects {@link NewerAssets} to the game: its resource packs, its folders, and when the player is asked. */
public final class NewerAssetEvents {
	private final Minecraft minecraft;
	private final NewerAssets assets;
	private final NewerTextures newerTextures;
	private final NewerSongs songs;
	private final NewerNames names;
	private final SongNames songNames;
	/** Whether the title screen has been drawn since the game started. */
	private boolean titleDrawn;

	private NewerAssetEvents(final Minecraft minecraft, final NewerAssets assets, final NewerTextures newerTextures, final NewerNames names,
			final SongNames songNames) {
		this.minecraft = minecraft;
		this.assets = assets;
		this.newerTextures = newerTextures;
		this.songs = new NewerSongs(assets);
		this.names = names;
		this.songNames = songNames;
	}

	/** Looks for the files and adds them to the game's resources, before it loads them for the first time. */
	public static NewerAssetEvents create(final Minecraft minecraft, final VersionController controller) {
		NewerFiles files = NewerFiles.load();
		Path game = minecraft.mcDataDir.toPath();
		Path launcherAssets = ((MinecraftAccessor) minecraft).version$launcherAssets().toPath();
		LocalMinecraft local = new LocalMinecraft(files.minecraftVersion(), launcherAssets, LocalMinecraft.folders(game,
				launcherAssets, Paths.get(System.getProperty("user.home")), System.getProperty("os.name"), System.getenv("APPDATA")));
		NewerAssets assets = new NewerAssets(files, new NewerFileStore(game, files.minecraftVersion()), local,
				new MojangServer(files.clientUrl(), files.objectsUrl(), minecraft.getProxy()), user -> isUsed(controller, user));
		assets.findLocally();
		NewerNames names = new NewerNames(minecraft, assets, () -> isUsed(controller, Features.NAMES.id()));
		names.start();
		// After the mods' own packs, which it goes over, and before those the player chooses.
		List<IResourcePack> packs = ((MinecraftAccessor) minecraft).version$defaultResourcePacks();
		packs.add(new NewerAssetPack(assets, names));
		// The game's own pack does not have to be the first of them: other mods, such as Essential, put theirs before it.
		NewerTextures newerTextures = new NewerTextures(minecraft, assets, minecraft.mcDefaultResourcePack,
				feature -> isUsed(controller, feature.id()));
		packs.add(newerTextures.pack());
		MinecraftForge.EVENT_BUS.register(newerTextures);
		return new NewerAssetEvents(minecraft, assets, newerTextures, names,
				new SongNames(minecraft, assets, () -> isUsed(controller, NewerOption.MUSIC_TOAST.id())));
	}

	/**
	 * Whether the feature with the id {@code user} follows its newer version, the option with that id is not at 1.8.9's value,
	 * or a server had the game rule with that id turned on.
	 */
	private static boolean isUsed(final VersionController controller, final String user) {
		NewerOption option = NewerOption.byId(user);
		if (option != null) {
			return controller.option(option) != option.defaultValue();
		}
		if (user.equals(NewerGameRule.LOCATOR_BAR.id())) {
			// Only servers know the rule.
			return ClientProxy.locatorBar().wasUsed();
		}
		return Features.byId(user).map(feature -> controller.version(feature) == GameVersion.V26_4_1).orElse(false);
	}

	/** The screen to show when the player leaves the settings for {@code next}: first the question, if there is one. */
	public GuiScreen before(final GuiScreen next) {
		return this.assets.shouldAsk() ? new NewerAssetsScreen(next, this.assets).startIfAllowed() : next;
	}

	/** The screen about the files, which the settings open whether or not a feature needs them. */
	public GuiScreen screen(final GuiScreen next) {
		return new NewerAssetsScreen(next, this.assets);
	}

	/** The look of the blocks and items that 1.8.9 has itself. */
	public NewerTextures newerTextures() {
		return this.newerTextures;
	}

	/** The newer release's background music. */
	public NewerSongs songs() {
		return this.songs;
	}

	/** The newer release's names of blocks, items, and mobs. */
	public NewerNames names() {
		return this.names;
	}

	/** What the background music is called. */
	public SongNames songNames() {
		return this.songNames;
	}

	/** The files themselves, for the game test. */
	NewerAssets assets() {
		return this.assets;
	}

	/** How many blocks away the newer release's sound event {@code event} is heard if it is not louder than usual. */
	public int range(final String event) {
		return this.assets.files().range(event);
	}

	/** How many of the files are there. */
	public int present() {
		return this.total() - this.assets.missing().size();
	}

	/** How many files the features use. */
	public int total() {
		return this.assets.files().all().size();
	}

	@SubscribeEvent
	public void onScreenOpened(final GuiOpenEvent event) {
		if (this.titleDrawn && event.gui instanceof GuiMainMenu) {
			event.gui = this.before(event.gui);
		}
	}

	/**
	 * Asks at the start of the game, once the title screen has been drawn. Forge's loading screen ends right after the
	 * title screen opens and leaves the game with a different OpenGL context, in which textures are off although the game
	 * believes that they are on. Drawing the title screen happens to repair that; any other screen would stay white.
	 */
	@SubscribeEvent
	public void onFrameDrawn(final TickEvent.RenderTickEvent event) {
		GuiScreen title = this.minecraft.currentScreen;
		if (!this.titleDrawn && event.phase == TickEvent.Phase.END && title instanceof GuiMainMenu) {
			this.titleDrawn = true;
			GuiScreen first = this.before(title);
			if (first != title) {
				this.minecraft.displayGuiScreen(first);
			}
		}
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		if (this.minecraft.theWorld != null) {
			this.assets.tickInWorld();
		}
		this.names.tick();
		this.songNames.tick();
	}
}
