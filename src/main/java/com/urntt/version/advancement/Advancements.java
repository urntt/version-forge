package com.urntt.version.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.data.DataPacks;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.AdvancementsPayload;
import com.urntt.version.network.VersionNetworking;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#ADVANCEMENTS}: the advancements of the running server. Players whose client has the mod work on them
 * instead of 1.8.9's achievements; the others could not see any and keep their achievements.
 */
public final class Advancements {
	/** Those of the game that 1.8.9 has something for, in the format of a data pack. */
	private static final String BUILT_IN = "/assets/" + VersionMod.MOD_ID + "/advancements.json";
	private static final String KIND = "advancement";
	private static final String FILE = ".json";
	/** In the folder of the world, as in newer versions. */
	private static final String FOLDER = "advancements";

	private static final Map<UUID, PlayerAdvancements> PLAYERS = new HashMap<>();
	private static AdvancementTree tree;

	private Advancements() {
	}

	/** Whether the server has advancements. */
	public static boolean exist() {
		return VersionRules.server(Features.ADVANCEMENTS) == GameVersion.V26_4_1;
	}

	/** Forgets those of an earlier server. */
	public static void clear() {
		PLAYERS.clear();
		tree = null;
	}

	/** Those of the game, which data packs may replace, and those of the world's data packs. */
	public static AdvancementTree tree() {
		if (tree == null) {
			tree = AdvancementTree.of(builtIn(), DataPacks.read(MinecraftServer.getServer(), KIND, FILE));
		}
		return tree;
	}

	static Map<ResourceLocation, JsonElement> builtIn() {
		Map<ResourceLocation, JsonElement> all = new LinkedHashMap<>();
		try (Reader reader = new InputStreamReader(Advancements.class.getResourceAsStream(BUILT_IN), StandardCharsets.UTF_8)) {
			new JsonParser().parse(reader).getAsJsonObject().entrySet()
					.forEach(entry -> all.put(new ResourceLocation(entry.getKey()), entry.getValue()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return all;
	}

	/** Reads the data packs again. Players keep what they have done. */
	public static void reload() {
		tree = null;
		if (!PLAYERS.isEmpty()) {
			PLAYERS.values().forEach(player -> player.reload(tree()));
		}
	}

	/** Those of a player, or nothing if they do not have any. */
	public static Optional<PlayerAdvancements> of(final EntityPlayerMP player) {
		if (!exist() || !VersionNetworking.hasMod(player)) {
			return Optional.empty();
		}
		return Optional.of(PLAYERS.computeIfAbsent(player.getUniqueID(), id -> new PlayerAdvancements(file(player), tree())));
	}

	private static Path file(final EntityPlayerMP player) {
		File world = player.mcServer.getEntityWorld().getSaveHandler().getWorldDirectory();
		return new File(new File(world, FOLDER), player.getUniqueID() + FILE).toPath();
	}

	static <T> void fire(final EntityPlayerMP player, final Trigger<T> trigger, final T what) {
		of(player).ifPresent(own -> own.count(player, trigger, what));
	}

	/** Tells the client of a player what is new, also that there are no advancements any more. */
	static void update(final EntityPlayerMP player) {
		Optional<PlayerAdvancements> own = of(player);
		if (own.isPresent()) {
			own.get().send(player);
		} else if (PLAYERS.containsKey(player.getUniqueID())) {
			save(player);
			PLAYERS.remove(player.getUniqueID());
			VersionNetworking.sendAdvancements(player, AdvancementsPayload.NONE);
		}
	}

	static void save(final EntityPlayerMP player) {
		PlayerAdvancements own = PLAYERS.get(player.getUniqueID());
		if (own != null) {
			own.save();
		}
	}

	/** The player has left. Their data has been saved. */
	static void forget(final EntityPlayerMP player) {
		save(player);
		PLAYERS.remove(player.getUniqueID());
	}
}
