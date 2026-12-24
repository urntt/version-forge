package com.urntt.version.network;

import com.urntt.version.locator.Waypoint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.PacketBuffer;

/** Tells a client what is new about where other players are. */
public final class LocatorPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:locator";

	private final List<Waypoint> waypoints;

	public LocatorPayload(final List<Waypoint> waypoints) {
		this.waypoints = Collections.unmodifiableList(new ArrayList<>(waypoints));
	}

	public List<Waypoint> waypoints() {
		return this.waypoints;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.waypoints.size());
		this.waypoints.forEach(waypoint -> waypoint.write(buffer));
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static LocatorPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		List<Waypoint> waypoints = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			waypoints.add(Waypoint.read(buffer));
		}
		return new LocatorPayload(waypoints);
	}
}
