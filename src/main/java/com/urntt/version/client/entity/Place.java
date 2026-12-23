package com.urntt.version.client.entity;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** Where an entity is and where it looks. */
public final class Place {
	private final double x;
	private final double y;
	private final double z;
	private final float yaw;
	private final float pitch;

	public Place(final double x, final double y, final double z, final float yaw, final float pitch) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.pitch = pitch;
	}

	public static Place of(final Entity entity) {
		return new Place(entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch);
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

	public float yaw() {
		return this.yaw;
	}

	public float pitch() {
		return this.pitch;
	}

	/** Another position, but looking the same way. */
	Place at(final Vec3 position) {
		return new Place(position.xCoord, position.yCoord, position.zCoord, this.yaw, this.pitch);
	}

	/** The same position, but turned {@code part} of the way towards where {@code to} looks. */
	Place turnedTowards(final Place to, final float part) {
		return new Place(this.x, this.y, this.z, this.yaw + MathHelper.wrapAngleTo180_float(to.yaw - this.yaw) * part,
				this.pitch + (to.pitch - this.pitch) * part);
	}

	/** The same position, but looking where {@code other} looks. */
	Place lookingLike(final Place other) {
		return new Place(this.x, this.y, this.z, other.yaw, other.pitch);
	}

	boolean looksLike(final Place other) {
		return this.yaw == other.yaw && this.pitch == other.pitch;
	}

	double distanceSq(final Place other) {
		double dx = this.x - other.x;
		double dy = this.y - other.y;
		double dz = this.z - other.z;
		return dx * dx + dy * dy + dz * dz;
	}

	/** The place after {@code part} of the way to {@code to}. */
	Place towards(final Place to, final float part) {
		return this.turnedTowards(to, part)
				.at(new Vec3(this.x + (to.x - this.x) * part, this.y + (to.y - this.y) * part, this.z + (to.z - this.z) * part));
	}

	@Override
	public boolean equals(final Object object) {
		if (!(object instanceof Place)) {
			return false;
		}
		Place other = (Place) object;
		return this.x == other.x && this.y == other.y && this.z == other.z && this.looksLike(other);
	}

	@Override
	public int hashCode() {
		return Double.hashCode(this.x) * 31 * 31 + Double.hashCode(this.y) * 31 + Double.hashCode(this.z);
	}

	@Override
	public String toString() {
		return this.x + ", " + this.y + ", " + this.z + " looking to " + this.yaw + ", " + this.pitch;
	}
}
