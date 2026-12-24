package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Where a newer boat is: the player who rows it tells the server, and the server tells them where it is if it does not believe that. */
public final class BoatPayload {
	/** The channel to the server; 1.8.9 allows 20 characters. */
	public static final String ROWED_CHANNEL = "version:rowed";
	/** The channel to the client. */
	public static final String CORRECTED_CHANNEL = "version:boat";
	private static final int LEFT_OAR = 1;
	private static final int RIGHT_OAR = 2;
	/** Newer versions let nothing be farther from the middle of the world. */
	private static final double FARTHEST = 3.0E7;
	private static final double HIGHEST = 2.0E7;

	private final double x;
	private final double y;
	private final double z;
	private final float yaw;
	private final boolean leftOar;
	private final boolean rightOar;

	public BoatPayload(final double x, final double y, final double z, final float yaw, final boolean leftOar, final boolean rightOar) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.leftOar = leftOar;
		this.rightOar = rightOar;
	}

	public double x() {
		return this.x;
	}

	public double y() {
		return this.y;
	}

	public double z() {
		return this.z;
	}

	/** The boat's own yaw, as 1.8.9 counts it. */
	public float yaw() {
		return this.yaw;
	}

	public boolean movesLeftOar() {
		return this.leftOar;
	}

	public boolean movesRightOar() {
		return this.rightOar;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeDouble(this.x);
		buffer.writeDouble(this.y);
		buffer.writeDouble(this.z);
		buffer.writeFloat(this.yaw);
		buffer.writeByte((this.leftOar ? LEFT_OAR : 0) | (this.rightOar ? RIGHT_OAR : 0));
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static BoatPayload read(final PacketBuffer buffer) {
		double x = within(buffer.readDouble(), FARTHEST);
		double y = within(buffer.readDouble(), HIGHEST);
		double z = within(buffer.readDouble(), FARTHEST);
		float yaw = (float) within(buffer.readFloat(), Float.MAX_VALUE);
		byte oars = buffer.readByte();
		return new BoatPayload(x, y, z, yaw, (oars & LEFT_OAR) != 0, (oars & RIGHT_OAR) != 0);
	}

	private static double within(final double value, final double most) {
		if (!(Math.abs(value) <= most)) {
			throw new IllegalArgumentException("No place in a world: " + value);
		}
		return value;
	}
}
