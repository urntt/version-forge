package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.BlockPos;
import org.junit.jupiter.api.Test;

class ChestsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(ChestsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		Map<BlockPos, Integer> partners = new LinkedHashMap<>();
		partners.put(new BlockPos(-3, 70, 1200), -1);
		partners.put(new BlockPos(5, 6, -7), 3);
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new ChestsPayload(partners).write(buffer);
		assertEquals(1 + 2 * (8 + 1), buffer.readableBytes());
		assertEquals(partners, ChestsPayload.read(buffer).partners());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> ChestsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
