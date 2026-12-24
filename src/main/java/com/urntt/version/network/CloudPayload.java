package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Tells clients about the cloud of a lingering potion, which 1.8.9 has no entity for. A radius of 0 means that it is gone. */
public final class CloudPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:cloud";

	private final int id;
	private final double x;
	private final double y;
	private final double z;
	private final float radius;
	private final float radiusPerTick;
	private final int color;
	private final boolean isWaiting;

	/**
	 * @param radiusPerTick what is added to the radius in each tick until the server tells more
	 * @param color red, green, and blue, as 1.8.9 mixes them
	 * @param isWaiting whether the cloud has not spread yet
	 */
	public CloudPayload(final int id, final double x, final double y, final double z, final float radius, final float radiusPerTick,
			final int color, final boolean isWaiting) {
		this.id = id;
		this.x = x;
		this.y = y;
		this.z = z;
		this.radius = radius;
		this.radiusPerTick = radiusPerTick;
		this.color = color;
		this.isWaiting = isWaiting;
	}

	public int id() {
		return this.id;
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

	public float radius() {
		return this.radius;
	}

	public float radiusPerTick() {
		return this.radiusPerTick;
	}

	public int color() {
		return this.color;
	}

	public boolean isWaiting() {
		return this.isWaiting;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.id);
		buffer.writeDouble(this.x);
		buffer.writeDouble(this.y);
		buffer.writeDouble(this.z);
		buffer.writeFloat(this.radius);
		buffer.writeFloat(this.radiusPerTick);
		buffer.writeInt(this.color);
		buffer.writeBoolean(this.isWaiting);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static CloudPayload read(final PacketBuffer buffer) {
		return new CloudPayload(buffer.readVarIntFromBuffer(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readFloat(),
				buffer.readFloat(), buffer.readInt(), buffer.readBoolean());
	}
}
