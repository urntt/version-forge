package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.sound.NewerMusic;
import com.urntt.version.client.sound.NewerMusicAccess;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import net.minecraft.client.gui.GuiWinGame;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import org.apache.commons.io.IOUtils;
import paulscode.sound.Source;

/** {@link Features#MUSIC}: which song plays, when, and from which file. */
final class VersionMusicGameTest implements ClientGameTest {
	private static final int NETHER = -1;
	private static final int END = 1;
	private static final String GAME_BREAKS = " 12000 24000";
	/** 1.8.9's biomes with music of their own, by their ids, of which those with 128 more have the same unless they are listed, too. */
	private static final Map<Integer, String> BIOMES = new HashMap<>();
	private static final List<Integer> WITH_WATER_MUSIC = Arrays.asList(0, 7, 10, 11, 24);

	static {
		biomes("desert", 2, 17, 130);
		biomes("forest", 4, 18, 27, 28, 29, 155, 156, 157);
		biomes("flower_forest", 132);
		biomes("swamp", 6, 134);
		biomes("jungle", 21, 22, 149);
		biomes("sparse_jungle", 23, 151);
		biomes("old_growth_taiga", 32, 33, 160, 161);
		biomes("badlands", 37, 38, 39, 165, 166, 167);
	}

	private static void biomes(final String music, final int... ids) {
		for (int id : ids) {
			BIOMES.put(id, "music.overworld." + music);
		}
	}

	@Override
	public void run(final ClientGameTestContext context) {
		context.waitFor("the sound engine", client -> (boolean) Internals.get(HeardSounds.engine(), SoundManager.class, "loaded"));
		context.runOnClient(client -> client.gameSettings.setSoundLevel(SoundCategory.MUSIC, 0.5F));
		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(false));
		Settings.choose(context, Features.MUSIC, GameVersion.V26_4_1);
		checkWithoutPermission(context);
		checkSilence(context);
		checkSong(context, "music.menu", 20, 600);
		checkOwnPack(context);

		context.createWorld();
		checkPlaces(context);
		checkSong(context, "music.game", 12000, 24000);
		checkOthersWait(context);
		checkPause(context, true);
		checkDimensions(context);
		checkOff(context);
		checkPause(context, false);
		context.leaveWorld();
	}

	/** The song that plays now, or null. */
	private static ISound playing() {
		return (ISound) Internals.get(ClientProxy.newerMusic(), NewerMusic.class, "playing");
	}

	private static int delay(final ClientGameTestContext context) {
		return context.computeOnClient(client -> (int) Internals.get(ClientProxy.newerMusic(), NewerMusic.class, "delay"));
	}

	/** Ends the break between two songs. */
	private static void endBreak(final ClientGameTestContext context) {
		context.runOnClient(client -> Internals.set(ClientProxy.newerMusic(), NewerMusic.class, "delay", 1));
	}

	private static ISound waitForSong(final ClientGameTestContext context) {
		endBreak(context);
		context.waitFor("the music", client -> playing() != null);
		ISound song = context.computeOnClient(client -> playing());
		context.waitFor("the engine to play " + song.getSoundLocation(), client -> HeardSounds.source(song) != null);
		checkOlderIsQuiet(context);
		return song;
	}

	private static SoundPoolEntry entry(final ISound song) {
		return (SoundPoolEntry) ((Map<?, ?>) Internals.get(HeardSounds.engine(), SoundManager.class, "playingSoundPoolEntries")).get(song);
	}

	private static String file(final ClientGameTestContext context, final ISound song) {
		return context.computeOnClient(client -> entry(song).getSoundPoolEntryLocation().toString());
	}

	/** 1.8.9 must not play music at the same time. */
	private static void checkOlderIsQuiet(final ClientGameTestContext context) {
		check(context.computeOnClient(client -> Internals.get(client.getMusicTicker(), MusicTicker.class, "currentMusic")) == null,
				"1.8.9 should not play music, too");
	}

	private static void checkWithoutPermission(final ClientGameTestContext context) {
		String file = file(context, waitForSong(context));
		LOGGER.info("Without the permission to download songs, the game plays {}", file);
		check(file.startsWith("minecraft:sounds/music/menu/"), "without the newer songs, one of 1.8.9's should play, was " + file);
	}

	/** While nobody hears it, no song is downloaded. */
	private static void checkSilence(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(true));
		for (SoundCategory category : new SoundCategory[] {SoundCategory.MUSIC, SoundCategory.MASTER}) {
			context.runOnClient(client -> client.gameSettings.setSoundLevel(category, 0.0F));
			context.runOnClient(client -> client.getSoundHandler().stopSounds());
			context.waitFor("the end of the song", client -> playing() == null);
			endBreak(context);
			context.waitTicks(20);
			check(context.computeOnClient(client -> playing() == null && Internals.get(ClientProxy.newerMusic(), NewerMusic.class, "search") == null),
					"nothing should play or be downloaded without " + category);
			context.runOnClient(client -> client.gameSettings.setSoundLevel(category, category == SoundCategory.MUSIC ? 0.5F : 1.0F));
		}
		check(context.computeOnClient(client -> NewerAssetsAccess.songsThere()) == 0, "no song should be there yet");
	}

	/** Plays a song of {@code event} from its file, and looks at the break after it. */
	private static void checkSong(final ClientGameTestContext context, final String event, final int shortest, final int longest) {
		ISound song = waitForSong(context);
		String file = file(context, song);
		List<String> songs = context.computeOnClient(client -> NewerAssetsAccess.songs(event));
		float volume = context.computeOnClient(client -> HeardSounds.source(song).sourceVolume);
		LOGGER.info("The music for {} is {} of {} songs, with the volume {}", event, file, songs.size(), volume);
		check(songs.contains(file + " " + context.computeOnClient(client -> entry(song).getVolume())), file + " should be one of " + songs);
		check(Math.abs(volume - 0.5F * context.computeOnClient(client -> entry(song).getVolume())) < 0.01, "the song's volume should follow the slider, was " + volume);
		check(context.computeOnClient(client -> NewerAssetsAccess.songsThere()) <= 2, "only the songs that played should be there");
		context.waitTicks(10);
		check(context.computeOnClient(client -> playing()) == song, "the song should go on");

		context.runOnClient(client -> client.getSoundHandler().stopSound(song));
		context.waitFor("the end of the song", client -> playing() == null);
		int delay = delay(context);
		LOGGER.info("The break after the music for {} takes {} ticks", event, delay);
		check(delay >= shortest - 5 && delay <= longest, "the break should take " + shortest + " to " + longest + " ticks, but takes " + delay);
	}

	/** The songs of the player's own resource pack go over the newer ones. */
	private static void checkOwnPack(final ClientGameTestContext context) {
		byte[] own = context.computeOnClient(client -> {
			try {
				return IOUtils.toByteArray(client.getResourceManager().getResource(new ResourceLocation("sounds/music/menu/menu1.ogg")).getInputStream());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
		TestPack.choose(context, Collections.singletonMap("assets/minecraft/sounds/music/menu/menu1.ogg", own));
		context.waitFor("the sound engine", client -> (boolean) Internals.get(HeardSounds.engine(), SoundManager.class, "loaded"));
		context.waitFor("the end of the music", client -> playing() == null);
		ISound song = waitForSong(context);
		String file = file(context, song);
		check(file.startsWith("minecraft:sounds/music/menu/"), "the songs of the resource pack should play, was " + file);
		// The engine opens the file a moment after it starts the song. Without the pack, it would look for it forever.
		context.waitFor("the song to be heard", client -> !HeardSounds.source(song).preLoad && HeardSounds.source(song).playing());
		TestPack.removeAll(context);
	}

	/** Which music belongs to each place. */
	private static void checkPlaces(final ClientGameTestContext context) {
		checkKind(context, "a new world", "music.game" + GAME_BREAKS);
		for (boolean isUnderWater : new boolean[] {false, true}) {
			setEyes(context, isUnderWater ? Blocks.water : Blocks.air);
			for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
				// The other dimensions' biomes come below.
				if (biome != null && biome != BiomeGenBase.hell && biome != BiomeGenBase.sky) {
					setBiome(context, biome.biomeID);
					String expected = BIOMES.getOrDefault(biome.biomeID, isUnderWater && WITH_WATER_MUSIC.contains(biome.biomeID) ? "music.under_water" : "music.game");
					checkKind(context, biome.biomeName + (isUnderWater ? " under water" : ""), expected + GAME_BREAKS);
				}
			}
		}
		setBiome(context, BiomeGenBase.river.biomeID);
		context.runCommand("gamemode creative @a");
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.isCreativeMode);
		checkKind(context, "creative mode under water", "music.under_water" + GAME_BREAKS);
		setEyes(context, Blocks.air);
		checkKind(context, "creative mode", "music.creative" + GAME_BREAKS);
		setBiome(context, BiomeGenBase.desert.biomeID);
		checkKind(context, "creative mode in a desert", "music.overworld.desert" + GAME_BREAKS);
		context.runCommand("gamemode survival @a");
		context.waitFor("survival mode", client -> !client.thePlayer.capabilities.isCreativeMode);
		setBiome(context, BiomeGenBase.plains.biomeID);
	}

	private static void checkKind(final ClientGameTestContext context, final String where, final String expected) {
		String actual = context.computeOnClient(client -> NewerMusicAccess.current());
		check(actual.equals(expected), "the music in " + where + " should be " + expected + ", was " + actual);
	}

	private static void setBiome(final ClientGameTestContext context, final int id) {
		context.runOnClient(client -> {
			Chunk chunk = client.theWorld.getChunkFromBlockCoords(new BlockPos(client.thePlayer));
			byte[] biomes = chunk.getBiomeArray();
			Arrays.fill(biomes, (byte) id);
		});
	}

	private static void setEyes(final ClientGameTestContext context, final Block block) {
		context.runOnClient(client -> client.theWorld.setBlockState(new BlockPos(client.thePlayer.getPositionEyes(1.0F)), block.getDefaultState()));
	}

	/** Music of another biome waits for the end of the song. */
	private static void checkOthersWait(final ClientGameTestContext context) {
		ISound song = waitForSong(context);
		setBiome(context, BiomeGenBase.desert.biomeID);
		context.waitTicks(10);
		check(context.computeOnClient(client -> playing() == song && HeardSounds.source(song) != null), "a new biome should not end the song");
		setBiome(context, BiomeGenBase.plains.biomeID);
	}

	/** The newer release's music goes on in the pause menu, but other sounds do not. */
	private static void checkPause(final ClientGameTestContext context, final boolean goesOn) {
		ISound song = goesOn ? context.computeOnClient(client -> playing()) : PositionedSoundRecord.create(new ResourceLocation("music.game"));
		ISound record = PositionedSoundRecord.create(new ResourceLocation("records.13"), 0.0F, 0.0F, 0.0F);
		context.runOnClient(client -> {
			if (!goesOn) {
				client.getSoundHandler().playSound(song);
			}
			client.getSoundHandler().playSound(record);
		});
		context.waitFor("both sounds", client -> HeardSounds.source(record) != null && HeardSounds.source(song) != null);
		// As with the escape key.
		context.runOnClient(Minecraft::displayInGameMenu);
		context.waitFor("the pause", Minecraft::isGamePaused);
		context.waitFor("the pause of the record", client -> HeardSounds.source(record).paused());
		context.waitTicks(5);
		boolean isPaused = context.computeOnClient(client -> {
			Source source = HeardSounds.source(song);
			return source.paused();
		});
		LOGGER.info("With {} music, the pause menu {} it", goesOn ? "the newer" : "1.8.9's", isPaused ? "pauses" : "does not pause");
		check(isPaused != goesOn, "the music should " + (goesOn ? "go on" : "stop") + " while the game is paused");
		context.setScreen(() -> null);
		context.waitFor("the end of the pause", client -> !client.isGamePaused());
		context.runOnClient(client -> client.getSoundHandler().stopSound(record));
	}

	private static void travel(final ClientGameTestContext context, final int dimension) {
		context.runOnServer(server -> {
			// What standing in a portal would do.
			Internals.set(player(server), Entity.class, "lastPortalVec", new Vec3(0.5, 0.0, 0.0));
			Internals.set(player(server), Entity.class, "teleportDirection", EnumFacing.NORTH);
			server.getConfigurationManager().transferPlayerToDimension(player(server), dimension);
			if (dimension != END) {
				// Out of the portal, which would take a creative player back.
				player(server).setPositionAndUpdate(player(server).posX, player(server).posY + 8.0, player(server).posZ);
			}
		});
		context.waitFor("the player in dimension " + dimension, client -> client.theWorld != null && client.theWorld.provider.getDimensionId() == dimension
				&& client.currentScreen == null);
	}

	private static void checkDimensions(final ClientGameTestContext context) {
		travel(context, NETHER);
		checkKind(context, "the Nether", "music.nether.nether_wastes" + GAME_BREAKS);
		context.runCommand("gamemode creative @a");
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.isCreativeMode);
		checkKind(context, "the Nether in creative mode", "music.nether.nether_wastes" + GAME_BREAKS);

		travel(context, END);
		checkKind(context, "the End", "music.end 6000 24000");
		ISound song = waitForSong(context);
		context.runOnClient(client -> {
			BossStatus.bossName = "Ender Dragon";
			BossStatus.statusBarTime = 100_000;
		});
		checkKind(context, "the End with a dragon", "music.dragon 0 0");
		context.waitFor("the music of the dragon", client -> playing() != null && playing() != song);
		check(isFrom(context, "music.dragon"), "the dragon should end the music of the End for its own");
		ISound dragon = context.computeOnClient(client -> playing());
		context.setScreen(GuiWinGame::new);
		checkKind(context, "the credits", "music.credits 0 0");
		context.waitFor("the music of the credits", client -> playing() != null && playing() != dragon);
		check(isFrom(context, "music.credits"), "the credits should have their music");
		checkOlderIsQuiet(context);
		context.setScreen(() -> null);
		context.runOnClient(client -> BossStatus.bossName = null);
		travel(context, 0);
	}

	private static boolean isFrom(final ClientGameTestContext context, final String event) {
		String file = context.computeOnClient(client -> entry(playing()).getSoundPoolEntryLocation() + " " + entry(playing()).getVolume());
		LOGGER.info("The music for {} is {}", event, file);
		return context.computeOnClient(client -> NewerAssetsAccess.songs(event)).contains(file);
	}

	/** Without the feature, the song ends, and 1.8.9 plays its music again. */
	private static void checkOff(final ClientGameTestContext context) {
		ISound song = waitForSong(context);
		Settings.choose(context, Features.MUSIC, GameVersion.V1_8_9);
		// The game only forgets a sound that has ended some ticks later.
		context.waitFor("the end of the newer song", client -> playing() == null && HeardSounds.source(song) == null);
		context.runOnClient(client -> Internals.set(client.getMusicTicker(), MusicTicker.class, "timeUntilNextMusic", 1));
		context.waitFor("1.8.9's music", client -> Internals.get(client.getMusicTicker(), MusicTicker.class, "currentMusic") != null);
		context.runOnClient(client -> client.getMusicTicker().func_181557_a());
	}
}
