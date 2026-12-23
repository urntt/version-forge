package com.urntt.version.client.compat.viaforge;

import com.urntt.version.client.compat.ViaForgeBridge;
import com.urntt.version.feature.Protocol;
import com.viaversion.viaforge.common.extended.ExtendedNetworkManager;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.util.OptionalInt;
import net.minecraft.network.NetworkManager;

/**
 * Asks ViaForge for the versions of servers. The mod only calls this when ViaForge is installed, so this package is the
 * only place that may reference its classes and those of ViaVersion.
 */
public final class ViaForgeIntegration {
	private ViaForgeIntegration() {
	}

	public static void register() {
		ViaForgeBridge.register(ViaForgeIntegration::translatedProtocol);
	}

	private static OptionalInt translatedProtocol(final NetworkManager connection) {
		// The version chosen for this server, or for all, when the player joined it; the integrated server has none.
		ProtocolVersion version = ((ExtendedNetworkManager) connection).viaForge$getTrackedVersion();
		if (version == null) {
			return OptionalInt.empty();
		}
		int protocol = releaseUpTo(version);
		return protocol == Protocol.V1_8 ? OptionalInt.empty() : OptionalInt.of(protocol);
	}

	/**
	 * The protocol version of the newest release that is not newer than {@code version}. The numbers of versions before 1.7
	 * and of special ones do not follow the order of the releases.
	 */
	private static int releaseUpTo(final ProtocolVersion version) {
		int protocol = ProtocolVersion.v1_7_2.getVersion();
		// In their order, the oldest first.
		for (ProtocolVersion release : ProtocolVersion.getProtocols()) {
			if (release.getVersionType() == VersionType.RELEASE && release.olderThanOrEqualTo(version)) {
				protocol = release.getVersion();
			}
		}
		return protocol;
	}
}
