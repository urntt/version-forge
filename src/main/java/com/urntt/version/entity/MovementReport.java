package com.urntt.version.entity;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.MovePayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.util.Vec3;

/**
 * What the server tells clients with the mod about how one entity moves, beyond vanilla's packets, as 26.4.1 does
 * ({@code ServerEntity.sendChanges}): the exact position for {@link Features#ENTITY_PRECISION}, and for
 * {@link Features#ENTITY_LERP} how long the way took and where it bounced. See {@code docs/behavior.md}.
 */
public final class MovementReport {
	/** How often the server looks at a player's and at any other living entity's movement. */
	private static final int PLAYER_TICKS = 2;
	private static final int MOB_TICKS = 3;
	/** 26.4.1 does not tell of shorter movements, squared: 1/362 of a block. */
	private static final double SHORTEST_SQ = 7.6293945E-6;
	/** 26.4.1's smaller packets tell positions in parts of this many to a block. */
	private static final double PARTS = 4096.0;

	/** Where the entity bounced since the last look. */
	private final List<MovePayload.Step> steps = new ArrayList<>();
	/** Since the last look or bounce. */
	private int ticks = -1;
	/** The exact position the clients know, or {@code null}. */
	private Vec3 known;

	/** How many ticks lie between two looks at {@code entity}, if nothing special happens. */
	public static int usualTicks(final Entity entity) {
		return entity instanceof EntityPlayer ? PLAYER_TICKS : MOB_TICKS;
	}

	/** @param bounced whether {@code entity} has been thrown back up in this tick */
	public void startTick(final Entity entity, final boolean bounced) {
		this.ticks++;
		if (bounced && this.ticks > 0) {
			this.steps.add(new MovePayload.Step(entity.getPositionVector(), this.ticks));
			this.ticks = 0;
		}
	}

	/** What to tell before {@code packet}, or instead of one if it is {@code null}. */
	public Optional<MovePayload> next(final Entity entity, final Packet<?> packet) {
		Vec3 position = null;
		if (VersionRules.server(Features.ENTITY_PRECISION) != GameVersion.V26_4_1) {
			this.known = null;
		} else if (packet instanceof S18PacketEntityTeleport) {
			position = entity.getPositionVector();
		} else if (tellsPosition(packet) || this.known == null || this.known.squareDistanceTo(entity.getPositionVector()) >= SHORTEST_SQ) {
			position = new Vec3(Math.round(entity.posX * PARTS) / PARTS, Math.round(entity.posY * PARTS) / PARTS, Math.round(entity.posZ * PARTS) / PARTS);
		}
		if (position != null) {
			this.known = position;
		}
		List<MovePayload.Step> way = new ArrayList<>();
		int took = 0;
		boolean immediate = false;
		if (VersionRules.server(Features.ENTITY_LERP) == GameVersion.V26_4_1 && entity instanceof EntityLivingBase
				&& (packet != null || position != null)) {
			way.addAll(this.steps);
			// It has just bounced, so the last step ends here.
			took = this.ticks == 0 && !way.isEmpty() ? way.remove(way.size() - 1).ticks() : Math.max(this.ticks, 0);
			if (took == usualTicks(entity)) {
				took = 0;
			}
			immediate = entity.isAirBorne;
		}
		if (position == null && took == 0 && way.isEmpty() && !immediate) {
			return Optional.empty();
		}
		return Optional.of(new MovePayload(entity.getEntityId(), way, took, immediate, position,
				packet == null ? MovePayload.Follows.NOTHING : MovePayload.Follows.PACKET));
	}

	/** The server has looked at the movement, and told of it if need be. */
	public void endLook() {
		this.steps.clear();
		this.ticks = 0;
	}

	/** The entity is moved by what it rides. */
	public void ride() {
		this.endLook();
		this.known = null;
	}

	/** What to tell a client that has just been sent {@code entity}, whose place vanilla rounds. */
	public Optional<MovePayload> forNewClient(final Entity entity) {
		return this.known == null ? Optional.empty()
				: Optional.of(new MovePayload(entity.getEntityId(), Collections.emptyList(), 0, false, this.known, MovePayload.Follows.NOTHING_AND_PLACE));
	}

	private static boolean tellsPosition(final Packet<?> packet) {
		return packet instanceof S14PacketEntity.S15PacketEntityRelMove || packet instanceof S14PacketEntity.S17PacketEntityLookMove;
	}
}
