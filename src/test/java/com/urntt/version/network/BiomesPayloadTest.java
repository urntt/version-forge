package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class BiomesPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(BiomesPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		byte[] biomes = new byte[256];
		biomes[0] = 2;
		biomes[255] = -93;
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new BiomesPayload(-7, 500, biomes).write(buffer);
		assertEquals(4 + 4 + 256, buffer.readableBytes());
		BiomesPayload read = BiomesPayload.read(buffer);
		assertEquals(-7, read.x);
		assertEquals(500, read.z);
		assertArrayEquals(biomes, read.biomes);
		assertThrows(RuntimeException.class, () -> BiomesPayload.read(new PacketBuffer(Unpooled.buffer().writeLong(1L))));
	}
}
