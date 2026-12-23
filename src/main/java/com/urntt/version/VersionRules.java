package com.urntt.version;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;

/**
 * The one question every mixin asks: which version does a feature follow right now, on this side?
 *
 * <p>On the server, {@link ServerRules} answers. On the client, the client part of the mod installs its controller
 * with {@link #setClient}; until then, and on a dedicated server, every feature behaves like vanilla. Code that runs on
 * both sides, such as mining that the server checks again, asks with the entity.
 */
public final class VersionRules {
	private static volatile Function<Feature, GameVersion> client = feature -> GameVersion.VANILLA;

	private VersionRules() {
	}

	/** Installs the client's answer. Only the client part of the mod calls this. */
	public static void setClient(final Function<Feature, GameVersion> answer) {
		client = Objects.requireNonNull(answer);
	}

	/** The version {@code feature} follows on the client. */
	public static GameVersion client(final Feature feature) {
		return client.apply(feature);
	}

	/** The version {@code feature} follows on the server. */
	public static GameVersion server(final Feature feature) {
		return ServerRules.version(feature);
	}

	/** The version {@code feature} follows on the side that the current thread belongs to, for code that knows no entity. */
	public static GameVersion here(final Feature feature) {
		return FMLCommonHandler.instance().getEffectiveSide().isClient() ? client(feature) : server(feature);
	}

	/** The version {@code feature} follows for {@code entity}, on the side the entity lives on. */
	public static GameVersion version(final Feature feature, final Entity entity) {
		return version(feature, entity.worldObj);
	}

	/** The version {@code feature} follows in {@code world}. */
	public static GameVersion version(final Feature feature, final World world) {
		return world.isRemote ? client(feature) : server(feature);
	}
}
