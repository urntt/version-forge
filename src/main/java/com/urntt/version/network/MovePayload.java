package com.urntt.version.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Vec3;

/**
 * What 1.8.9's packets leave out about an entity's movement, sent right before the packet it belongs to: how long the way
 * took, where it bounced on the way, whether to start it at once, and the exact position.
 */
public final class MovePayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:move";
	private static final int IMMEDIATE = 1;
	private static final int EXACT = 1 << 1;
	private static final int ALONE = 1 << 2;
	private static final int PLACE = 1 << 3;
	/** More than an entity can bounce between two looks at it. */
	private static final int MOST_STEPS = 16;

	private final int entityId;
	private final List<Step> steps;
	private final int ticks;
	private final boolean immediate;
	private final Vec3 position;
	private final Follows follows;

	/**
	 * @param steps     where the entity was on the way, without its end
	 * @param ticks     how many ticks the last step took, or 0 for as many as usual
	 * @param immediate whether the way starts at once, without the rest of the ways before it
	 * @param position  the exact position, or {@code null}
	 */
	public MovePayload(final int entityId, final List<Step> steps, final int ticks, final boolean immediate, final Vec3 position,
			final Follows follows) {
		this.entityId = entityId;
		this.steps = Collections.unmodifiableList(new ArrayList<>(steps.subList(0, Math.min(steps.size(), MOST_STEPS))));
		this.ticks = ticks;
		this.immediate = immediate;
		this.position = position;
		this.follows = follows;
	}

	/** A place on the way of an entity, and how many ticks it took to get there from the one before. */
	public static final class Step {
		private final Vec3 position;
		private final int ticks;

		public Step(final Vec3 position, final int ticks) {
			this.position = position;
			this.ticks = ticks;
		}

		public Vec3 position() {
			return this.position;
		}

		public int ticks() {
			return this.ticks;
		}
	}

	/** What comes after the payload. */
	public enum Follows {
		/** The packet of 1.8.9 that tells of the same movement. */
		PACKET,
		/** Nothing, because the movement is too small for one. */
		NOTHING,
		/** Nothing: the entity has just been sent and stands there already. */
		NOTHING_AND_PLACE
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.entityId);
		buffer.writeByte((this.immediate ? IMMEDIATE : 0) | (this.position != null ? EXACT : 0) | (this.follows != Follows.PACKET ? ALONE : 0)
				| (this.follows == Follows.NOTHING_AND_PLACE ? PLACE : 0));
		buffer.writeVarIntToBuffer(this.ticks);
		if (this.position != null) {
			write(buffer, this.position);
		}
		buffer.writeByte(this.steps.size());
		for (Step step : this.steps) {
			write(buffer, step.position);
			buffer.writeVarIntToBuffer(step.ticks);
		}
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static MovePayload read(final PacketBuffer buffer) {
		int entityId = buffer.readVarIntFromBuffer();
		int flags = buffer.readByte();
		int ticks = buffer.readVarIntFromBuffer();
		Vec3 position = (flags & EXACT) == 0 ? null : readPosition(buffer);
		Follows follows = (flags & ALONE) == 0 ? Follows.PACKET : (flags & PLACE) == 0 ? Follows.NOTHING : Follows.NOTHING_AND_PLACE;
		int count = buffer.readByte();
		if (count < 0 || count > MOST_STEPS || ticks < 0) {
			throw new IllegalArgumentException("A movement of " + count + " steps, and " + ticks + " ticks for the last");
		}
		List<Step> steps = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			steps.add(new Step(readPosition(buffer), Math.max(buffer.readVarIntFromBuffer(), 1)));
		}
		return new MovePayload(entityId, steps, ticks, (flags & IMMEDIATE) != 0, position, follows);
	}

	private static void write(final PacketBuffer buffer, final Vec3 position) {
		buffer.writeDouble(position.xCoord);
		buffer.writeDouble(position.yCoord);
		buffer.writeDouble(position.zCoord);
	}

	private static Vec3 readPosition(final PacketBuffer buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	public int entityId() {
		return this.entityId;
	}

	/** Where the entity was on the way, without its end. */
	public List<Step> steps() {
		return this.steps;
	}

	/** How many ticks the last step took, or 0 for as many as usual. */
	public int ticks() {
		return this.ticks;
	}

	public boolean isImmediate() {
		return this.immediate;
	}

	public Optional<Vec3> position() {
		return Optional.ofNullable(this.position);
	}

	public Follows follows() {
		return this.follows;
	}
}
