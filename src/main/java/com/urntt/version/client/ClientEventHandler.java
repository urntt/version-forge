package com.urntt.version.client;

import com.urntt.version.VersionMod;
import com.urntt.version.block.ChestPairs;
import com.urntt.version.client.boat.OwnBoat;
import com.urntt.version.client.combat.AttackEffects;
import com.urntt.version.client.compat.ViaForgeBridge;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.effect.Outlines;
import com.urntt.version.client.enchantment.SoulSpeedEffects;
import com.urntt.version.client.entity.RemoteMovement;
import com.urntt.version.client.entity.TeamCollisions;
import com.urntt.version.client.hand.Hands;
import com.urntt.version.client.potion.CarriedPotions;
import com.urntt.version.client.potion.EffectParticles;
import com.urntt.version.client.sound.AddedSounds;
import com.urntt.version.client.sound.StoppedSounds;
import com.urntt.version.client.water.ClientRelighting;
import com.urntt.version.client.water.ColumnAmbience;
import com.urntt.version.client.water.WaterView;
import com.urntt.version.client.world.ChangedBiomes;
import com.urntt.version.feature.Choices;
import com.urntt.version.network.AdvancementsPayload;
import com.urntt.version.network.ArmsPayload;
import com.urntt.version.network.AttackPayload;
import com.urntt.version.network.BiomesPayload;
import com.urntt.version.network.BoatPayload;
import com.urntt.version.network.BossBarsPayload;
import com.urntt.version.network.ChestsPayload;
import com.urntt.version.network.CloudPayload;
import com.urntt.version.network.CollisionsPayload;
import com.urntt.version.network.EffectsPayload;
import com.urntt.version.network.GlowPayload;
import com.urntt.version.network.HandsPayload;
import com.urntt.version.network.HeartsPayload;
import com.urntt.version.network.HurtPayload;
import com.urntt.version.network.LocatorPayload;
import com.urntt.version.network.MovePayload;
import com.urntt.version.network.PotionPayload;
import com.urntt.version.network.RecipesPayload;
import com.urntt.version.network.SoundPayload;
import com.urntt.version.network.StopSoundPayload;
import com.urntt.version.network.SuggestionsPayload;
import com.urntt.version.network.TickPayload;
import com.urntt.version.network.WaterPayload;
import com.urntt.version.tick.TickRate;
import com.urntt.version.tick.Ticks;
import java.util.OptionalInt;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Connects the {@link VersionController} to the game: handles the key bindings, and reports joining and leaving worlds
 * and what the server sends.
 */
public final class ClientEventHandler {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	/**
	 * Added to the toggle message on a server the multiplayer mode rules out, where only the display features change.
	 */
	public static final String LIMITED_MESSAGE_KEY = "message.version.limited";
	/** Action bar message shown when the toggle key is pressed while disabled mode is selected. */
	public static final String UNAVAILABLE_MESSAGE_KEY = "message.version.unavailable";

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final VersionController controller;
	private final KeyBinding toggleKey;
	private final KeyBinding openSettingsKey;
	private final ClientRelighting relighting = new ClientRelighting();
	private final ColumnAmbience columnAmbience = new ColumnAmbience();
	/**
	 * Joins, disconnects, and what the server sends, reported on network threads, applied in their order on the client thread at
	 * the start of the next tick. {@link Minecraft#addScheduledTask} is not used because it locks the task queue, which
	 * the client thread holds while it runs tasks, so it could block a network thread.
	 */
	private final Queue<Runnable> connectionChanges = new ConcurrentLinkedQueue<>();
	/** The connection the controller's scene belongs to, or {@code null} outside a world. */
	private NetworkManager connection;

	ClientEventHandler(final VersionController controller, final KeyBinding toggleKey, final KeyBinding openSettingsKey) {
		this.controller = controller;
		this.toggleKey = toggleKey;
		this.openSettingsKey = openSettingsKey;
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			// Before the world ticks, so the local player's first tick in a new world already sees its scene.
			Runnable change;
			while ((change = this.connectionChanges.poll()) != null) {
				change.run();
			}
			ClientTicks.onTickStart(this.minecraft);
			return;
		}
		ClientProxy.sneakCamera().afterTick(this.minecraft);
		ClientProxy.waterFog().tick(this.minecraft);
		ClientProxy.worldFog().tick(this.minecraft);
		ClientProxy.ownHands().tick(this.minecraft);
		ClientProxy.locatorBar().tick();
		OwnBoat.tick(this.minecraft);
		WaterView.tick(this.minecraft.theWorld);
		this.relighting.tick(this.minecraft.theWorld);
		if (this.minecraft.theWorld != null && !this.minecraft.isGamePaused()) {
			SoulSpeedEffects.tick(this.minecraft.theWorld);
			if (Ticks.client().runs()) {
				ClientProxy.clouds().tick(this.minecraft.theWorld);
				this.columnAmbience.tick(this.minecraft);
			}
		}
		while (this.toggleKey.isPressed()) {
			this.toggle();
		}
		while (this.openSettingsKey.isPressed()) {
			this.minecraft.displayGuiScreen(new VersionConfigScreen(this.minecraft.currentScreen));
		}
	}

	/** Fired on a network thread once the connection to a server, including the integrated one, is established. */
	@SubscribeEvent
	public void onConnected(final FMLNetworkEvent.ClientConnectedToServerEvent event) {
		final NetworkManager joined = event.manager;
		final boolean local = event.isLocal;
		this.connectionChanges.add(() -> {
			this.connection = joined;
			forgetServer();
			this.controller.onJoin(local ? Scene.SINGLEPLAYER : this.serverScene(joined));
		});
	}

	/**
	 * Fired on a network thread, possibly more than once per connection. A late event of an earlier connection must not
	 * reset the one that has started since.
	 */
	@SubscribeEvent
	public void onDisconnected(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
		final NetworkManager left = event.manager;
		this.connectionChanges.add(() -> {
			if (this.connection == left) {
				this.connection = null;
				forgetServer();
				this.controller.onDisconnect();
			}
		});
	}

	/** Called on a network thread when a server names itself, which every server does while a player joins it. */
	public void onServerNamed() {
		this.connectionChanges.add(() -> {
			forgetServer();
			this.controller.onServerNamed();
		});
	}

	/** Forgets what the last server told about hits and about the speed of its worlds, and what it was told. */
	private static void forgetServer() {
		ClientProxy.attackEffects().reset();
		ClientProxy.hurtTilt().reset();
		ClientProxy.ownHands().reset();
		ClientProxy.locatorBar().reset();
		ClientProxy.ownRecipes().reset();
		ClientProxy.advancements().reset();
		ClientProxy.toasts().reset();
		ClientProxy.clouds().reset();
		ClientProxy.bossBars().reset();
		TeamCollisions.reset();
		Ticks.client().set(TickRate.NORMAL, false, 0);
	}

	/** Fired on a network thread when a server with the mod sends its versions, or tells of a hit. */
	@SubscribeEvent
	public void onPayload(final FMLNetworkEvent.ClientCustomPacketEvent event) {
		PacketBuffer payload = new PacketBuffer(event.packet.payload());
		try {
			switch (event.packet.channel()) {
				case AttackPayload.CHANNEL:
					final AttackPayload attack = AttackPayload.read(payload);
					this.connectionChanges.add(() -> ClientProxy.attackEffects().onReported(attack));
					break;
				case HeartsPayload.CHANNEL:
					final HeartsPayload hearts = HeartsPayload.read(payload);
					this.connectionChanges.add(() -> AttackEffects.onHearts(hearts));
					break;
				case HurtPayload.CHANNEL:
					// At once, because the client may draw the hit before its next tick.
					ClientProxy.hurtTilt().onHurt(HurtPayload.read(payload));
					break;
				case MovePayload.CHANNEL:
					// In turn with the packets it belongs to.
					final MovePayload move = MovePayload.read(payload);
					this.minecraft.addScheduledTask(() -> RemoteMovement.onTold(move));
					break;
				case GlowPayload.CHANNEL:
					final GlowPayload glow = GlowPayload.read(payload);
					this.minecraft.addScheduledTask(() -> Outlines.onTold(glow));
					break;
				case PotionPayload.CHANNEL:
					final PotionPayload potion = PotionPayload.read(payload);
					this.minecraft.addScheduledTask(() -> CarriedPotions.onTold(potion));
					break;
				case EffectsPayload.CHANNEL:
					final EffectsPayload effects = EffectsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> EffectParticles.onTold(effects));
					break;
				case CloudPayload.CHANNEL:
					final CloudPayload cloud = CloudPayload.read(payload);
					this.minecraft.addScheduledTask(() -> ClientProxy.clouds().onTold(cloud));
					break;
				case ChestsPayload.CHANNEL:
					final ChestsPayload chests = ChestsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> {
						if (this.minecraft.theWorld != null) {
							chests.partners().forEach((pos, partner) -> ChestPairs.note(this.minecraft.theWorld, pos, partner));
						}
					});
					break;
				case WaterPayload.CHANNEL:
					final WaterPayload water = WaterPayload.read(payload);
					this.minecraft.addScheduledTask(() -> WaterView.onTold(water));
					break;
				case BossBarsPayload.CHANNEL:
					final BossBarsPayload bossBars = BossBarsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> ClientProxy.bossBars().onTold(bossBars.bars));
					break;
				case StopSoundPayload.CHANNEL:
					final StopSoundPayload sound = StopSoundPayload.read(payload);
					this.minecraft.addScheduledTask(() -> StoppedSounds.stop(sound));
					break;
				case SoundPayload.CHANNEL:
					final SoundPayload added = SoundPayload.read(payload);
					this.minecraft.addScheduledTask(() -> AddedSounds.onTold(added));
					break;
				case CollisionsPayload.CHANNEL:
					final CollisionsPayload collisions = CollisionsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> TeamCollisions.onTold(collisions.rules));
					break;
				case BiomesPayload.CHANNEL:
					final BiomesPayload biomes = BiomesPayload.read(payload);
					this.minecraft.addScheduledTask(() -> ChangedBiomes.onTold(biomes));
					break;
				case HandsPayload.CHANNEL:
					final HandsPayload hands = HandsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> Hands.onTold(hands));
					break;
				case ArmsPayload.CHANNEL:
					final ArmsPayload arms = ArmsPayload.read(payload);
					this.minecraft.addScheduledTask(() -> Hands.onTold(arms));
					break;
				case LocatorPayload.CHANNEL:
					final LocatorPayload waypoints = LocatorPayload.read(payload);
					this.connectionChanges.add(() -> ClientProxy.locatorBar().onTold(waypoints));
					break;
				case RecipesPayload.CHANNEL:
					final RecipesPayload recipes = RecipesPayload.read(payload);
					this.connectionChanges.add(() -> ClientProxy.ownRecipes().onTold(recipes));
					break;
				case AdvancementsPayload.CHANNEL:
					final AdvancementsPayload advancements = AdvancementsPayload.read(payload);
					this.connectionChanges.add(() -> this.onAdvancements(advancements));
					break;
				case BoatPayload.CORRECTED_CHANNEL:
					final BoatPayload boat = BoatPayload.read(payload);
					this.minecraft.addScheduledTask(() -> OwnBoat.onCorrected(boat));
					break;
				case TickPayload.CHANNEL:
					final TickPayload ticks = TickPayload.read(payload);
					this.connectionChanges.add(() -> ticks.applyTo(Ticks.client()));
					break;
				case SuggestionsPayload.CHANNEL:
					final Choices suggestions = Choices.fromIds(SuggestionsPayload.read(payload));
					this.connectionChanges.add(() -> this.controller.setSuggestions(suggestions));
					break;
				default:
					break;
			}
		} catch (RuntimeException e) {
			LOGGER.warn("Ignored a malformed payload from the server on {}", event.packet.channel(), e);
		}
	}

	private Scene serverScene(final NetworkManager joined) {
		ServerData server = this.minecraft.getCurrentServerData();
		String address = server != null ? server.serverIP : null;
		OptionalInt translated = ViaForgeBridge.translatedProtocol(joined);
		return translated.isPresent() ? Scene.translated(address, translated.getAsInt()) : Scene.multiplayer(address);
	}

	private void onAdvancements(final AdvancementsPayload told) {
		ClientProxy.advancements().onTold(told);
		if (told.isWhole() && told.isOn()) {
			// The hint to open the inventory waits for an achievement that nobody gets any more.
			this.minecraft.guiAchievement.clearAchievements();
		}
	}

	/** Flips the main toggle in the settings of the configuration mode and shows the outcome on the action bar. */
	private void toggle() {
		VersionController.ToggleResult result = this.controller.toggle();
		if (this.minecraft.thePlayer == null) {
			return;
		}

		String message;
		switch (result) {
			case ENABLED:
				message = Texts.optionStatus(SettingKeys.ENABLED, true);
				if (this.controller.isLimited()) {
					message = I18n.format(LIMITED_MESSAGE_KEY, message);
				}
				break;
			case DISABLED:
				message = Texts.optionStatus(SettingKeys.ENABLED, false);
				break;
			case UNAVAILABLE:
			default:
				message = I18n.format(UNAVAILABLE_MESSAGE_KEY);
				break;
		}
		// Vanilla 1.8.9 shows action bar messages (chat type 2) through the record overlay.
		this.minecraft.ingameGUI.setRecordPlaying(message, false);
	}
}
