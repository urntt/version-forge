package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.combat.Attack;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

/** Checks the payload that tells about hits. */
class AttackPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(AttackPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theGreetingIsNoHit() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		AttackPayload.HELLO.write(buffer);
		assertEquals(0, AttackPayload.read(buffer).attack());
		assertEquals(0, buffer.readableBytes());
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeByte(0xE0 | Attack.SWEEP | Attack.KNOCKBACK);
		buffer.writeDouble(1.5);
		buffer.writeDouble(64.0);
		buffer.writeDouble(-3.25);
		buffer.writeFloat(90.0F);
		AttackPayload payload = AttackPayload.read(buffer);
		assertEquals(Attack.SWEEP | Attack.KNOCKBACK, payload.attack(), "unknown bits of a later version should not matter");
		assertEquals("1.5 64.0 -3.25 90.0", payload.x() + " " + payload.y() + " " + payload.z() + " " + payload.yaw());
		assertThrows(RuntimeException.class, () -> AttackPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
