package com.urntt.version.gametest;

import com.urntt.version.client.compat.ViaForgeBridge;
import com.viaversion.viaforge.common.ViaForgeCommon;
import com.viaversion.viaforge.common.extended.ExtendedNetworkManager;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.OptionalInt;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;

/** Uses ViaForge's own classes; only loaded while ViaForge is installed. */
final class ViaForgeConnections {
	private ViaForgeConnections() {
	}

	/** Chooses the version of the servers the player joins, by the name ViaForge lists it with, as on its screen. */
	static void chooseVersion(final String name) {
		ViaForgeCommon.getManager().setTargetVersion(version(name));
	}

	/**
	 * What the mod takes a server for that the player joins with ViaForge set to {@code name}.
	 *
	 * @param name the version's name, or {@code null} for a connection that ViaForge has nothing to do with
	 */
	static OptionalInt protocolTakenFor(final String name) {
		NetworkManager connection = new NetworkManager(EnumPacketDirection.CLIENTBOUND);
		if (name != null) {
			((ExtendedNetworkManager) connection).viaForge$setTrackedVersion(version(name));
		}
		return ViaForgeBridge.translatedProtocol(connection);
	}

	private static ProtocolVersion version(final String name) {
		ProtocolVersion version = ProtocolVersion.getClosest(name);
		ClientGameTestContext.check(version != null, "ViaForge should know the version " + name);
		return version;
	}
}
