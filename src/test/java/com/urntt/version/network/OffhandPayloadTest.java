package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.BlockPos;
import org.junit.jupiter.api.Test;

class OffhandPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(OffhandPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		assertArrayEquals(new byte[] {0}, bytes(OffhandPayload.SWAP));
		assertArrayEquals(new byte[] {1}, bytes(OffhandPayload.mainHand(true)));
		assertArrayEquals(new byte[] {2}, bytes(OffhandPayload.mainHand(false)));
		assertArrayEquals(new byte[] {5}, bytes(OffhandPayload.with(new C0APacketAnimation())));
		C08PacketPlayerBlockPlacement click = new C08PacketPlayerBlockPlacement(BlockPos.ORIGIN, 3, null, 0.5F, 0.25F, 1.0F);
		assertArrayEquals(new byte[] {3, 0, 0, 0, 0, 0, 0, 0, 0, 3, -1, -1, 8, 4, 16}, bytes(OffhandPayload.with(click)));
	}

	@Test
	void everythingCanBeReadAgain() {
		for (OffhandPayload payload : new OffhandPayload[] {OffhandPayload.SWAP, OffhandPayload.mainHand(true),
				OffhandPayload.with(new C0APacketAnimation()), OffhandPayload.with(book("MC|BEdit")), OffhandPayload.with(book("MC|BSign"))}) {
			byte[] written = bytes(payload);
			assertArrayEquals(written, bytes(OffhandPayload.read(new PacketBuffer(Unpooled.wrappedBuffer(written)))));
		}
	}

	@Test
	void onlyWhatHandsDoIsSentThisWay() {
		assertNull(OffhandPayload.with(new C03PacketPlayer(true)));
		assertNull(OffhandPayload.with(book("MC|Brand")));
		assertNotNull(OffhandPayload.with(book("MC|BEdit")));
	}

	@Test
	void anythingElseIsAnError() {
		assertThrows(RuntimeException.class, () -> OffhandPayload.read(new PacketBuffer(Unpooled.buffer())));
		assertThrows(RuntimeException.class, () -> OffhandPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(99))));
		PacketBuffer other = new PacketBuffer(Unpooled.buffer());
		other.writeByte(6);
		other.writeString("MC|ItemName");
		assertThrows(RuntimeException.class, () -> OffhandPayload.read(other));
	}

	private static Packet<?> book(final String channel) {
		return new C17PacketCustomPayload(channel, new PacketBuffer(Unpooled.buffer().writeByte(7)));
	}

	private static byte[] bytes(final OffhandPayload payload) {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		payload.write(buffer);
		byte[] bytes = new byte[buffer.readableBytes()];
		buffer.readBytes(bytes);
		return bytes;
	}
}
