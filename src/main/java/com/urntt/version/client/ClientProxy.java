package com.urntt.version.client;

import com.urntt.version.CommonProxy;
import com.urntt.version.VersionRules;
import com.urntt.version.block.BlockBoxes;
import com.urntt.version.client.advancement.AdvancementsMenu;
import com.urntt.version.client.advancement.ClientAdvancements;
import com.urntt.version.client.advancement.Toasts;
import com.urntt.version.client.assets.NewerAssetEvents;
import com.urntt.version.client.boat.OwnBoat;
import com.urntt.version.client.camera.CinematicCamera;
import com.urntt.version.client.camera.HurtTilt;
import com.urntt.version.client.camera.RawMouse;
import com.urntt.version.client.camera.SneakCamera;
import com.urntt.version.client.camera.WaterFog;
import com.urntt.version.client.combat.AttackEffects;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.compat.ViaForgeBridge;
import com.urntt.version.client.compat.oneconfig.OneConfigIntegration;
import com.urntt.version.client.compat.viaforge.ViaForgeIntegration;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.creative.CreativeItems;
import com.urntt.version.client.debug.DebugKeys;
import com.urntt.version.client.entity.TeamCollisions;
import com.urntt.version.client.hand.OwnHands;
import com.urntt.version.client.fog.WorldFog;
import com.urntt.version.client.hud.BossBars;
import com.urntt.version.client.hud.GuiScales;
import com.urntt.version.client.hud.LocatorBar;
import com.urntt.version.client.hud.SavedHotbars;
import com.urntt.version.client.hud.SavingIndicator;
import com.urntt.version.client.option.BiomeBlend;
import com.urntt.version.client.potion.Clouds;
import com.urntt.version.client.potion.PotionModels;
import com.urntt.version.client.screen.ScreenParts;
import com.urntt.version.client.sound.ArmorSounds;
import com.urntt.version.client.sound.NewerMusic;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.client.sound.SoundReplacements;
import com.urntt.version.client.sound.Subtitles;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.ArmsPayload;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.server.ServerRules;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.lwjgl.input.Keyboard;

/** Sets up the client part of the mod: the settings, the controller, the key bindings, the newer sounds and textures, and the channels. */
public final class ClientProxy extends CommonProxy {
	public static final String KEY_CATEGORY = "key.category.version.general";
	public static final String TOGGLE_KEY_NAME = "key.version.toggle";
	public static final String OPEN_SETTINGS_KEY_NAME = "key.version.open_settings";

	private static VersionConfig config;
	private static VersionController controller;
	/** The host's versions, which an integrated server reads on its own thread. */
	private static volatile Choices hostChoices = Choices.VANILLA;

	private static NewerAssetEvents newerAssets;
	private static final AttackEffects ATTACK_EFFECTS = new AttackEffects();
	private static final ArmorSounds ARMOR_SOUNDS = new ArmorSounds();
	private static final SneakCamera SNEAK_CAMERA = new SneakCamera();
	private static final HurtTilt HURT_TILT = new HurtTilt();
	private static final WaterFog WATER_FOG = new WaterFog();
	private static final WorldFog WORLD_FOG = new WorldFog();
	private static final CinematicCamera CINEMATIC_CAMERA = new CinematicCamera();
	private static final RawMouse RAW_MOUSE = RawMouse.create();
	private static final BossBars BOSS_BARS = new BossBars();
	private static final Subtitles SUBTITLES = new Subtitles();
	private static final SoundReplacements SOUND_REPLACEMENTS = new SoundReplacements();
	private static final SavingIndicator SAVING_INDICATOR = new SavingIndicator();
	private static final LocatorBar LOCATOR_BAR = new LocatorBar();
	private static final Toasts TOASTS = new Toasts(Minecraft::getSystemTime, NewerSounds::play);
	private static final Clouds CLOUDS = new Clouds();
	private static final ClientAdvancements ADVANCEMENTS = new ClientAdvancements(TOASTS::add);

	private static KeyBinding advancementsKey;
	private static KeyBinding repeatKey;
	private static SavedHotbars savedHotbars;
	private static OwnHands ownHands;
	private static NewerMusic newerMusic;

	private static ClientEventHandler events;

	@Override
	public void preInit(final File configDirectory) {
		BlockBoxes.startClient();
		config = VersionConfig.load(VersionConfig.pathIn(configDirectory));
		controller = new VersionController(config::effective, config::editable);
		VersionRules.setClient(controller::version);
		ServerRules.setHost(() -> hostChoices);
		config.setChangeListener(ClientProxy::settingsChanged);
		hostChoices = controller.hostChoices();

		KeyBinding toggleKey = new KeyBinding(TOGGLE_KEY_NAME, Keyboard.KEY_NONE, KEY_CATEGORY);
		KeyBinding openSettingsKey = new KeyBinding(OPEN_SETTINGS_KEY_NAME, Keyboard.KEY_NONE, KEY_CATEGORY);
		ClientRegistry.registerKeyBinding(toggleKey);
		ClientRegistry.registerKeyBinding(openSettingsKey);
		events = new ClientEventHandler(controller, toggleKey, openSettingsKey);
		MinecraftForge.EVENT_BUS.register(events);
		MinecraftForge.EVENT_BUS.register(ARMOR_SOUNDS);
		MinecraftForge.EVENT_BUS.register(new BiomeBlend());
		MinecraftForge.EVENT_BUS.register(new DebugKeys());
		MinecraftForge.EVENT_BUS.register(new ScreenParts());
		MinecraftForge.EVENT_BUS.register(SUBTITLES);
		MinecraftForge.EVENT_BUS.register(SOUND_REPLACEMENTS);
		MinecraftForge.EVENT_BUS.register(SAVING_INDICATOR);
		advancementsKey = SharedKeys.register("key.version.advancements", Keyboard.KEY_L, KEY_CATEGORY);
		repeatKey = SharedKeys.register("key.version.repeat_recipe", Keyboard.KEY_R, KEY_CATEGORY);
		MinecraftForge.EVENT_BUS.register(new AdvancementsMenu());
		savedHotbars = new SavedHotbars(configDirectory, KEY_CATEGORY);
		ownHands = new OwnHands(KEY_CATEGORY);
		MinecraftForge.EVENT_BUS.register(ownHands);
		PotionModels.register();
		CreativeItems.registerModels();
		newerAssets = NewerAssetEvents.create(Minecraft.getMinecraft(), controller);
		MinecraftForge.EVENT_BUS.register(newerAssets);
		newerMusic = new NewerMusic(newerAssets.songs());
		MinecraftForge.EVENT_BUS.register(newerMusic);
		// Forge tells every server the client's channels while it logs in.
		for (String channel : VersionNetworking.channels()) {
			NetworkRegistry.INSTANCE.newEventDrivenChannel(channel).register(events);
		}
		// Only a newer server with urntt/version uses it.
		NetworkRegistry.INSTANCE.newEventDrivenChannel(ArmsPayload.CHANNEL).register(events);
	}

	@Override
	public void init() {
		if (Loader.isModLoaded(ViaForgeBridge.MOD_ID)) {
			ViaForgeIntegration.register();
		}
		if (Loader.isModLoaded(OneConfigBridge.MOD_ID)) {
			OneConfigIntegration.register(ClientProxy::settingsChanged);
			// OneConfig's settings may apply from now on.
			settingsChanged();
		}
	}

	@Override
	public boolean isOwnPlayer(final Entity entity) {
		return entity == Minecraft.getMinecraft().thePlayer;
	}

	@Override
	public boolean isServers(final Feature feature, final GameVersion version) {
		return controller.hasServerMod() && controller.isServers(feature, version);
	}

	@Override
	public boolean allowsPush(final Entity pusher, final Entity other) {
		return TeamCollisions.allow(pusher, other);
	}

	@Override
	public void playOar(final boolean isInWater, final double x, final double y, final double z) {
		OwnBoat.playOar(isInWater, x, y, z);
	}

	public static VersionConfig config() {
		return config;
	}

	public static VersionController controller() {
		return controller;
	}

	/** What hears of the connection to a server. */
	public static ClientEventHandler events() {
		return events;
	}

	/** The newer release's sounds and textures. */
	public static NewerAssetEvents newerAssets() {
		return newerAssets;
	}

	public static AttackEffects attackEffects() {
		return ATTACK_EFFECTS;
	}

	public static ArmorSounds armorSounds() {
		return ARMOR_SOUNDS;
	}

	public static SneakCamera sneakCamera() {
		return SNEAK_CAMERA;
	}

	public static HurtTilt hurtTilt() {
		return HURT_TILT;
	}

	public static WaterFog waterFog() {
		return WATER_FOG;
	}

	public static SavingIndicator savingIndicator() {
		return SAVING_INDICATOR;
	}

	public static WorldFog worldFog() {
		return WORLD_FOG;
	}

	public static LocatorBar locatorBar() {
		return LOCATOR_BAR;
	}

	/** What the server has told about the player's advancements. */
	public static ClientAdvancements advancements() {
		return ADVANCEMENTS;
	}

	/** The clouds of lingering potions. */
	public static Clouds clouds() {
		return CLOUDS;
	}

	public static Toasts toasts() {
		return TOASTS;
	}

	public static KeyBinding advancementsKey() {
		return advancementsKey;
	}

	/** Chooses the last recipe of the recipe book or the last trade of the list again. */
	public static KeyBinding repeatKey() {
		return repeatKey;
	}

	public static CinematicCamera cinematicCamera() {
		return CINEMATIC_CAMERA;
	}

	public static RawMouse rawMouse() {
		return RAW_MOUSE;
	}

	public static BossBars bossBars() {
		return BOSS_BARS;
	}

	public static Subtitles subtitles() {
		return SUBTITLES;
	}

	/** Must not be needed before the game has its blocks. */
	public static SoundReplacements soundReplacements() {
		return SOUND_REPLACEMENTS;
	}

	public static NewerMusic newerMusic() {
		return newerMusic;
	}

	public static SavedHotbars savedHotbars() {
		return savedHotbars;
	}

	public static OwnHands ownHands() {
		return ownHands;
	}

	/**
	 * Refreshes the host's versions after a settings change, and lets an integrated server send them to the players of
	 * a LAN world.
	 */
	private static void settingsChanged() {
		hostChoices = controller.hostChoices();
		ServerRules.hostChanged();
		GuiScales.refresh();
	}
}
