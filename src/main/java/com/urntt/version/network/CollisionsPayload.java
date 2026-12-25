package com.urntt.version.network;

import com.urntt.version.command.team.CollisionRule;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;

/** Whom the members of teams push, for all teams that do not push everyone. */
public final class CollisionsPayload {
	public static final String CHANNEL = "version:collisions";
	private static final int LONGEST_NAME = 16;

	public final Map<String, CollisionRule> rules;

	public CollisionsPayload(final Map<String, CollisionRule> rules) {
		this.rules = rules;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.rules.size());
		this.rules.forEach((team, rule) -> {
			buffer.writeString(team);
			buffer.writeByte(rule.ordinal());
		});
	}

	/** @throws RuntimeException if the packet is not one that {@link #write} makes */
	public static CollisionsPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		Map<String, CollisionRule> rules = new LinkedHashMap<>();
		for (int index = 0; index < count; index++) {
			rules.put(buffer.readStringFromBuffer(LONGEST_NAME), CollisionRule.values()[buffer.readByte()]);
		}
		return new CollisionsPayload(rules);
	}
}
