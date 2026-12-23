package com.urntt.version.network;

import com.urntt.version.combat.Attack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;

/**
 * What a server with the mod tells the clients with the mod nearby when a player hits something: what the hit was, so
 * that they can play 26.4.1's sounds and show the sweep's particle, neither of which 1.8.9 has. The server also sends
 * one without a hit to a client that joins, so that the client leaves its own hits to the server.
 */
public final class AttackPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:attack";
	/** Tells that the server sends hits. */
	static final AttackPayload HELLO = new AttackPayload(0, 0.0, 0.0, 0.0, 0.0F);

	private final int attack;
	private final double x;
	private final double y;
	private final double z;
	private final float yaw;

	private AttackPayload(final int attack, final double x, final double y, final double z, final float yaw) {
		this.attack = attack;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
	}

	/** @param attack what the hit of {@code player} was, see {@link Attack} */
	public AttackPayload(final int attack, final EntityPlayer player) {
		this(attack, player.posX, player.posY, player.posZ, player.rotationYaw);
	}

	/** What the hit was, see {@link Attack}; 0 for no hit. */
	public int attack() {
		return this.attack;
	}

	/** Where the feet of the player who hit are. */
	public double x() {
		return this.x;
	}

	public double y() {
		return this.y;
	}

	public double z() {
		return this.z;
	}

	/** Where the player who hit looks. */
	public float yaw() {
		return this.yaw;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeByte(this.attack);
		buffer.writeDouble(this.x);
		buffer.writeDouble(this.y);
		buffer.writeDouble(this.z);
		buffer.writeFloat(this.yaw);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static AttackPayload read(final PacketBuffer buffer) {
		return new AttackPayload(buffer.readByte() & Attack.ALL, buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
				buffer.readFloat());
	}
}
