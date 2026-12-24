package com.urntt.version.locator;

import java.util.UUID;
import net.minecraft.network.PacketBuffer;

/** What a player is told about where another one is: the farther away they are, the less. */
public final class Waypoint {
	/** For whoever has no team with a color, so that the client chooses one. */
	public static final int NO_COLOR = -1;
	/** How much a direction has to change to be worth telling, in radians: half a degree. */
	private static final float LEAST_TURN = 0.008726646F;

	private final UUID id;
	private final Kind kind;
	private final int color;
	private final int x;
	private final int y;
	private final int z;
	private final float direction;

	private Waypoint(final UUID id, final Kind kind, final int color, final int x, final int y, final int z, final float direction) {
		this.id = id;
		this.kind = kind;
		this.color = color;
		this.x = x;
		this.y = y;
		this.z = z;
		this.direction = direction;
	}

	/** Someone who is no longer to be seen. */
	public static Waypoint none(final UUID id) {
		return new Waypoint(id, Kind.NONE, NO_COLOR, 0, 0, 0, 0.0F);
	}

	public static Waypoint block(final UUID id, final int color, final int x, final int y, final int z) {
		return new Waypoint(id, Kind.BLOCK, color, x, y, z, 0.0F);
	}

	public static Waypoint chunk(final UUID id, final int color, final int x, final int z) {
		return new Waypoint(id, Kind.CHUNK, color, x, 0, z, 0.0F);
	}

	/** @param direction as a yaw, in radians */
	public static Waypoint direction(final UUID id, final int color, final float direction) {
		return new Waypoint(id, Kind.DIRECTION, color, 0, 0, 0, direction);
	}

	public UUID id() {
		return this.id;
	}

	public Kind kind() {
		return this.kind;
	}

	/** Red, green, and blue, or {@link #NO_COLOR}. */
	public int color() {
		return this.color;
	}

	/** Of the block or the chunk. */
	public int x() {
		return this.x;
	}

	/** Of the block. */
	public int y() {
		return this.y;
	}

	/** Of the block or the chunk. */
	public int z() {
		return this.z;
	}

	/** As a yaw, in radians. */
	public float direction() {
		return this.direction;
	}

	/** Whether someone who knows {@code told} need not hear of this one. */
	public boolean isOldNewsAfter(final Waypoint told) {
		return told != null && this.kind == told.kind && this.color == told.color && this.x == told.x && this.y == told.y && this.z == told.z
				&& Math.abs(this.direction - told.direction) <= LEAST_TURN;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeUuid(this.id);
		buffer.writeByte(this.kind.ordinal());
		if (this.kind == Kind.NONE) {
			return;
		}
		buffer.writeInt(this.color);
		if (this.kind == Kind.DIRECTION) {
			buffer.writeFloat(this.direction);
			return;
		}
		buffer.writeInt(this.x);
		if (this.kind == Kind.BLOCK) {
			buffer.writeInt(this.y);
		}
		buffer.writeInt(this.z);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if it is malformed
	 */
	public static Waypoint read(final PacketBuffer buffer) {
		UUID id = buffer.readUuid();
		Kind kind = Kind.values()[buffer.readByte()];
		if (kind == Kind.NONE) {
			return none(id);
		}
		int color = buffer.readInt();
		if (kind == Kind.DIRECTION) {
			return direction(id, color, buffer.readFloat());
		}
		return new Waypoint(id, kind, color, buffer.readInt(), kind == Kind.BLOCK ? buffer.readInt() : 0, buffer.readInt(), 0.0F);
	}

	public enum Kind {
		NONE,
		/** The block someone is in, whom the client may see. */
		BLOCK,
		/** The chunk someone is in, which the client does not know. */
		CHUNK,
		/** Only where to look for someone far away. */
		DIRECTION
	}
}
