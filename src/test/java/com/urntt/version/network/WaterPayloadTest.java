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

class WaterPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(WaterPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		Map<BlockPos, Boolean> places = new LinkedHashMap<>();
		places.put(new BlockPos(-3, 70, 1200), true);
		places.put(new BlockPos(5, 6, -7), false);
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new WaterPayload(places).write(buffer);
		assertEquals(1 + 2 * (8 + 1), buffer.readableBytes());
		assertEquals(places, WaterPayload.read(buffer).places());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> WaterPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
