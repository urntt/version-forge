package com.urntt.version.client.entity;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.MovementReport;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.MovePayload;
import java.util.Collections;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

/**
 * What the client knows about how one entity moves on the server: the way it still has to go for
 * {@link Features#ENTITY_LERP}, and what a server with the mod tells beyond vanilla's packets ({@link MovePayload}). Only the
 * client's thread uses it.
 */
public final class RemoteMovement {
	/** Vanilla's packets tell positions in 32nds of a block. */
	private static final double PARTS = 32.0;
	/** 26.4.1 rounds what it tells more finely, which may lead a little out of the 32nd. */
	private static final double ROUNDING = 0.01;
	/** An entity farther than this from where it should be is put there at once, squared. */
	private static final double FARTHEST_SQ = 64.0 * 64.0;
	/** How vanilla calls {@code Entity.setPositionAndRotation2} for a packet. */
	private static final int VANILLA_TICKS = 3;

	private final StepQueue way = new StepQueue();
	/** What the server told about the packet that comes next, or {@code null}. */
	private MovePayload next;
	/** The exact position the server told last, or {@code null}. */
	private Vec3 exact;

	public static RemoteMovement of(final Entity entity) {
		return ((RemoteEntity) entity).version$movement();
	}

	/** A server with the mod told how an entity moves. */
	public static void onTold(final MovePayload move) {
		Entity entity = Minecraft.getMinecraft().theWorld == null ? null : Minecraft.getMinecraft().theWorld.getEntityByID(move.entityId());
		if (entity != null) {
			of(entity).told(entity, move);
		}
	}

	private void told(final Entity entity, final MovePayload move) {
		move.position().ifPresent(position -> this.exact = position);
		switch (move.follows()) {
			case NOTHING_AND_PLACE:
				move.position().ifPresent(position -> entity.setPosition(position.xCoord, position.yCoord, position.zCoord));
				break;
			case NOTHING:
				this.next = move;
				this.follow(entity, entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch, VANILLA_TICKS, false);
				break;
			case PACKET:
			default:
				this.next = move;
				break;
		}
	}

	/**
	 * A packet told where the entity is; its position is already in {@code serverPosX}.
	 *
	 * @param x where vanilla would send the entity
	 */
	public void follow(final Entity entity, final double x, final double y, final double z, final float yaw, final float pitch, final int ticks,
			final boolean teleport) {
		if (this.exact != null && isIn(this.exact.xCoord, entity.serverPosX) && isIn(this.exact.yCoord, entity.serverPosY)
				&& isIn(this.exact.zCoord, entity.serverPosZ)) {
			entity.setPositionAndRotation2(this.exact.xCoord, this.exact.yCoord, this.exact.zCoord, yaw, pitch, ticks, teleport);
		} else if (entity instanceof EntityLivingBase && isStepped()) {
			// Vanilla leaves an entity where it is if a teleport moves it by less than a 32nd of a block.
			entity.setPositionAndRotation2(entity.serverPosX / PARTS, entity.serverPosY / PARTS, entity.serverPosZ / PARTS, yaw, pitch, ticks,
					teleport);
		} else {
			entity.setPositionAndRotation2(x, y, z, yaw, pitch, ticks, teleport);
		}
		this.next = null;
	}

	private static boolean isIn(final double exact, final int told) {
		double part = exact * PARTS - told;
		return part >= -ROUNDING && part <= 1.0 + ROUNDING;
	}

	/**
	 * The entity is to go to a place. Returns whether it does so step by step; otherwise vanilla moves it.
	 *
	 * @param yaw where it is to look; where it looks already if the server did not say
	 */
	public boolean goTo(final Entity entity, final double x, final double y, final double z, final float yaw, final float pitch) {
		if (!isStepped() || !entity.worldObj.isRemote) {
			this.way.clear();
			return false;
		}
		Place from = Place.of(entity);
		Place to = new Place(x, y, z, yaw, pitch);
		if (this.way.isActive() && to.looksLike(from)) {
			to = to.lookingLike(this.way.target());
		}
		if (from.distanceSq(to) > FARTHEST_SQ) {
			this.way.clear();
			entity.setPositionAndRotation(x, y, z, yaw, pitch);
			return true;
		}
		if (this.next != null && this.next.isImmediate() && !(this.way.isActive() && to.equals(this.way.target()))) {
			this.way.clear();
		}
		// 26.4.1 follows an entity in as many ticks as lie between two looks at it, so without delay.
		int usual = MovementReport.usualTicks(entity);
		this.way.add(from, this.next == null ? Collections.emptyList() : this.next.steps(), to,
				this.next != null && this.next.ticks() > 0 ? this.next.ticks() : usual, usual);
		return true;
	}

	/** Where the entity gets in this tick, or empty if vanilla moves it. */
	public Optional<Place> advance() {
		if (!this.way.isActive()) {
			return Optional.empty();
		}
		if (!isStepped()) {
			this.way.clear();
			return Optional.empty();
		}
		return Optional.of(this.way.advance());
	}

	private static boolean isStepped() {
		return VersionRules.client(Features.ENTITY_LERP) == GameVersion.V26_4_1;
	}
}
