package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.command.team.CollisionRule;
import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class CollisionsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(CollisionsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		Map<String, CollisionRule> rules = new LinkedHashMap<>();
		rules.put("red", CollisionRule.NEVER);
		rules.put("sixteen letters!", CollisionRule.PUSH_OWN_TEAM);
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new CollisionsPayload(rules).write(buffer);
		assertEquals(1 + 5 + 18, buffer.readableBytes());
		assertEquals(rules, CollisionsPayload.read(buffer).rules);
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> CollisionsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
