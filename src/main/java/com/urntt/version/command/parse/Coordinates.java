package com.urntt.version.command.parse;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.world.WorldHeights;
import net.minecraft.command.CommandException;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Three coordinates of a newer command: {@code 1 2 3}, {@code ~ ~1 ~}, or {@code ^left ^up ^forward}. */
public final class Coordinates {
	private static final char RELATIVE = '~';
	private static final char LOCAL = '^';
	private static final double CENTER = 0.5;
	private static final float RADIANS = (float) (Math.PI / 180.0);
	private static final float QUARTER_TURN = 90.0F;
	private static final int FARTHEST = 30000000;

	private final Axis x;
	private final Axis y;
	private final Axis z;

	private Coordinates(final Axis x, final Axis y, final Axis z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public static Coordinates read(final CommandReader reader) throws CommandException {
		boolean isLocal = reader.peek() == LOCAL;
		BlockPos looked = reader.lookedAt();
		Axis x = Axis.read(reader, isLocal, looked == null ? null : looked.getX());
		reader.nextPart();
		Axis y = Axis.read(reader, isLocal, looked == null ? null : looked.getY());
		reader.nextPart();
		return new Coordinates(x, y, Axis.read(reader, isLocal, looked == null ? null : looked.getZ()));
	}

	/** Only x and z, such as for a chunk or a biome. */
	public static Coordinates readColumn(final CommandReader reader) throws CommandException {
		BlockPos looked = reader.lookedAt();
		Axis x = Axis.read(reader, false, looked == null ? null : looked.getX());
		reader.nextPart();
		return new Coordinates(x, Axis.ZERO, Axis.read(reader, false, looked == null ? null : looked.getZ()));
	}

	/** Whether these are distances to the left, up, and forward. */
	public static boolean isLocal(final String text) {
		return !text.isEmpty() && text.charAt(0) == LOCAL;
	}

	/** The place; whole numbers for x and z mean the middle of a block. */
	public Vec3 at(final CommandSource source) {
		return this.at(source, true);
	}

	private Vec3 at(final CommandSource source, final boolean isCentered) {
		if (this.x.kind == LOCAL) {
			return local(source, this.x.value, this.y.value, this.z.value);
		}
		Vec3 base = source.getPositionVector();
		return new Vec3(this.x.from(base.xCoord, isCentered), this.y.from(base.yCoord, false), this.z.from(base.zCoord, isCentered));
	}

	public BlockPos blockAt(final CommandSource source) {
		return new BlockPos(this.at(source, false));
	}

	/** A block that is in the world and loaded. */
	public BlockPos loadedAt(final CommandSource source) throws CommandException {
		BlockPos pos = this.blockAt(source);
		World world = source.getEntityWorld();
		if (pos.getY() < WorldHeights.bottom(world) || pos.getY() >= WorldHeights.top(world) || Math.abs(pos.getX()) > FARTHEST || Math.abs(pos.getZ()) > FARTHEST) {
			throw Replies.failure(source, "commands.version.out_of_world");
		}
		if (!world.isBlockLoaded(pos)) {
			throw Replies.failure(source, "commands.version.not_loaded");
		}
		return pos;
	}

	/** Turns distances to the left, up, and forward into a place ({@code Vec3.applyLocalCoordinatesToRotation}). */
	public static Vec3 local(final CommandSource source, final double left, final double up, final double forward) {
		Vec3 start = source.anchor();
		float yawCos = MathHelper.cos((source.yaw() + QUARTER_TURN) * RADIANS);
		float yawSin = MathHelper.sin((source.yaw() + QUARTER_TURN) * RADIANS);
		float pitchCos = MathHelper.cos(-source.pitch() * RADIANS);
		float pitchSin = MathHelper.sin(-source.pitch() * RADIANS);
		float upCos = MathHelper.cos((-source.pitch() + QUARTER_TURN) * RADIANS);
		float upSin = MathHelper.sin((-source.pitch() + QUARTER_TURN) * RADIANS);
		Vec3 forwards = new Vec3(yawCos * pitchCos, pitchSin, yawSin * pitchCos);
		Vec3 upwards = new Vec3(yawCos * upCos, upSin, yawSin * upCos);
		Vec3 cross = forwards.crossProduct(upwards);
		return start.addVector(forwards.xCoord * forward + upwards.xCoord * up - cross.xCoord * left,
				forwards.yCoord * forward + upwards.yCoord * up - cross.yCoord * left,
				forwards.zCoord * forward + upwards.zCoord * up - cross.zCoord * left);
	}

	/** Yaw and pitch, each of which may be relative. */
	public static final class Rotation {
		private final Axis yaw;
		private final Axis pitch;

		private Rotation(final Axis yaw, final Axis pitch) {
			this.yaw = yaw;
			this.pitch = pitch;
		}

		public static Rotation read(final CommandReader reader) throws CommandException {
			Axis yaw = Axis.read(reader, false, null);
			reader.nextPart();
			return new Rotation(yaw, Axis.read(reader, false, null));
		}

		public float yaw(final CommandSource source) {
			return (float) this.yaw.from(source.yaw(), false);
		}

		public float pitch(final CommandSource source) {
			return (float) this.pitch.from(source.pitch(), false);
		}
	}

	private static final class Axis {
		private static final Axis ZERO = new Axis((char) 0, 0.0, false);

		private final char kind;
		private final double value;
		private final boolean isWhole;

		private Axis(final char kind, final double value, final boolean isWhole) {
			this.kind = kind;
			this.value = value;
			this.isWhole = isWhole;
		}

		private static Axis read(final CommandReader reader, final boolean isLocal, final Integer looked) throws CommandException {
			reader.suggest(isLocal ? "^" : "~", looked == null ? "" : looked.toString());
			if (!reader.hasNext()) {
				throw reader.error("commands.version.parse.incomplete");
			}
			if ((reader.peek() == LOCAL) != isLocal) {
				throw reader.error("commands.version.parse.mixed");
			}
			char kind = isLocal ? LOCAL : reader.peek() == RELATIVE ? RELATIVE : 0;
			if (kind != 0) {
				reader.next();
				return new Axis(kind, !reader.hasNext() || reader.peek() == ' ' ? 0.0 : reader.decimal(), false);
			}
			return new Axis(kind, reader.decimal(), reader.isWholeBefore());
		}

		private double from(final double base, final boolean isCentered) {
			return this.kind == RELATIVE ? base + this.value : this.value + (this.isWhole && isCentered ? CENTER : 0.0);
		}
	}
}
