package com.urntt.version.client;

import com.urntt.version.CommonProxy;
import com.urntt.version.VersionRules;
import com.urntt.version.client.assets.NewerAssetEvents;
import com.urntt.version.client.combat.AttackEffects;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.compat.ViaForgeBridge;
import com.urntt.version.client.compat.oneconfig.OneConfigIntegration;
import com.urntt.version.client.compat.viaforge.ViaForgeIntegration;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.sound.ArmorSounds;
import com.urntt.version.feature.Choices;
import com.urntt.version.network.AttackPayload;
import com.urntt.version.network.SuggestionsPayload;
import com.urntt.version.server.ServerRules;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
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

	private static ClientEventHandler events;

	@Override
	public void preInit(final File configDirectory) {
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
		newerAssets = NewerAssetEvents.create(Minecraft.getMinecraft(), controller);
		MinecraftForge.EVENT_BUS.register(newerAssets);
		// Forge tells every server the client's channels while it logs in.
		NetworkRegistry.INSTANCE.newEventDrivenChannel(SuggestionsPayload.CHANNEL).register(events);
		NetworkRegistry.INSTANCE.newEventDrivenChannel(AttackPayload.CHANNEL).register(events);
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

	/**
	 * Refreshes the host's versions after a settings change, and lets an integrated server send them to the players of
	 * a LAN world.
	 */
	private static void settingsChanged() {
		hostChoices = controller.hostChoices();
		ServerRules.hostChanged();
	}
}
