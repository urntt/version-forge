package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class HurtPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(HurtPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		HurtPayload.write(buffer, -135.5F);
		assertEquals(Float.floatToIntBits(-135.5F), buffer.getInt(0));
		assertEquals(-135.5F, HurtPayload.read(buffer));
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> HurtPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
