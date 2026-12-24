package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class BoatPayloadTest {
	@Test
	void theChannelsFitIntoThePacket() {
		assertTrue(BoatPayload.ROWED_CHANNEL.length() <= 20 && BoatPayload.CORRECTED_CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		assertArrayEquals(new byte[] {0x3F, (byte) 0xF0, 0, 0, 0, 0, 0, 0, 0x40, 0x50, 0, 0, 0, 0, 0, 0, (byte) 0xC0, 0, 0, 0, 0, 0, 0, 0,
				0x42, (byte) 0xB4, 0, 0, 1}, bytes(new BoatPayload(1.0, 64.0, -2.0, 90.0F, true, false)));
	}

	@Test
	void everythingCanBeReadAgain() {
		BoatPayload read = BoatPayload.read(new PacketBuffer(Unpooled.wrappedBuffer(bytes(new BoatPayload(0.1, 5.25, 3.0E6, -1.5F, false, true)))));
		assertEquals(0.1, read.x());
		assertEquals(5.25, read.y());
		assertEquals(3.0E6, read.z());
		assertEquals(-1.5F, read.yaw());
		assertTrue(read.movesRightOar() && !read.movesLeftOar());
	}

	@Test
	void anythingElseIsAnError() {
		assertThrows(RuntimeException.class, () -> BoatPayload.read(new PacketBuffer(Unpooled.buffer())));
		for (double wrong : new double[] {Double.NaN, Double.POSITIVE_INFINITY, -4.0E7}) {
			assertThrows(RuntimeException.class, () -> read(wrong, 0.0, 0.0F));
			assertThrows(RuntimeException.class, () -> read(0.0, wrong, 0.0F));
		}
		assertThrows(RuntimeException.class, () -> read(0.0, 0.0, Float.NaN));
	}

	private static BoatPayload read(final double x, final double y, final float yaw) {
		return BoatPayload.read(new PacketBuffer(Unpooled.wrappedBuffer(bytes(new BoatPayload(x, y, 0.0, yaw, false, false)))));
	}

	private static byte[] bytes(final BoatPayload payload) {
		ByteBuf buffer = Unpooled.buffer();
		payload.write(new PacketBuffer(buffer));
		byte[] bytes = new byte[buffer.readableBytes()];
		buffer.readBytes(bytes);
		return bytes;
	}
}
