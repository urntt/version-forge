package com.urntt.version.client.compat;

import java.util.OptionalInt;
import java.util.function.Function;
import net.minecraft.network.NetworkManager;

/**
 * What the rest of the mod knows of ViaForge, which lets this client join servers of other versions. The servers then take
 * it for a client of their own version. Without ViaForge, no connection is translated.
 */
public final class ViaForgeBridge {
	/** ViaForge's mod id. */
	public static final String MOD_ID = "viaforge";

	private static Function<NetworkManager, OptionalInt> translatedProtocol = connection -> OptionalInt.empty();

	private ViaForgeBridge() {
	}

	/** Called by the ViaForge integration, if ViaForge is installed, with a function for {@link #translatedProtocol}. */
	public static void register(final Function<NetworkManager, OptionalInt> translatedProtocol) {
		ViaForgeBridge.translatedProtocol = translatedProtocol;
	}

	/** The protocol version of the server at the other end of {@code connection}, if ViaForge translates it. */
	public static OptionalInt translatedProtocol(final NetworkManager connection) {
		return translatedProtocol.apply(connection);
	}
}
