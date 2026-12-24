package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.locator.Waypoint;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class LocatorPayloadTest {
	private static final UUID ID = new UUID(1L, 2L);

	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(LocatorPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		LocatorPayload read = LocatorPayload.read(buffer());
		assertEquals(4, read.waypoints().size());
		assertWaypoint(read.waypoints().get(0), Waypoint.Kind.NONE, Waypoint.NO_COLOR, 0, 0, 0, 0.0F);
		assertWaypoint(read.waypoints().get(1), Waypoint.Kind.BLOCK, 0xFF, -5, 64, 7, 0.0F);
		assertWaypoint(read.waypoints().get(2), Waypoint.Kind.CHUNK, 0xFF, -5, 0, 7, 0.0F);
		assertWaypoint(read.waypoints().get(3), Waypoint.Kind.DIRECTION, 0xFF, 0, 0, 0, 1.5F);
	}

	@Test
	void theFormatIsWritten() {
		List<Waypoint> waypoints = Arrays.asList(Waypoint.none(ID), Waypoint.block(ID, 0xFF, -5, 64, 7), Waypoint.chunk(ID, 0xFF, -5, 7),
				Waypoint.direction(ID, 0xFF, 1.5F));
		PacketBuffer written = new PacketBuffer(Unpooled.buffer());
		new LocatorPayload(waypoints).write(written);
		assertEquals(buffer(), written);
	}

	@Test
	void onlyWhatHasChangedIsNews() {
		Waypoint told = Waypoint.block(ID, 0xFF, 1, 2, 3);
		assertTrue(Waypoint.block(ID, 0xFF, 1, 2, 3).isOldNewsAfter(told));
		assertFalse(told.isOldNewsAfter(null));
		assertFalse(Waypoint.block(ID, 0xFF, 1, 2, 4).isOldNewsAfter(told));
		assertFalse(Waypoint.block(ID, 0xFE, 1, 2, 3).isOldNewsAfter(told));
		assertFalse(Waypoint.chunk(ID, 0xFF, 1, 3).isOldNewsAfter(told));
		Waypoint direction = Waypoint.direction(ID, 0xFF, 1.0F);
		assertTrue(Waypoint.direction(ID, 0xFF, 1.008F).isOldNewsAfter(direction));
		assertFalse(Waypoint.direction(ID, 0xFF, 1.009F).isOldNewsAfter(direction));
	}

	@Test
	void whatIsMissingIsAnError() {
		assertThrows(RuntimeException.class, () -> LocatorPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
		assertThrows(RuntimeException.class,
				() -> LocatorPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1).writeLong(1L).writeLong(2L).writeByte(9))));
	}

	private static void assertWaypoint(final Waypoint waypoint, final Waypoint.Kind kind, final int color, final int x, final int y, final int z,
			final float direction) {
		assertEquals(ID, waypoint.id());
		assertEquals(kind, waypoint.kind());
		assertEquals(color, waypoint.color());
		assertEquals(x, waypoint.x());
		assertEquals(y, waypoint.y());
		assertEquals(z, waypoint.z());
		assertEquals(direction, waypoint.direction());
	}

	private static PacketBuffer buffer() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeByte(4);
		start(buffer, 0);
		start(buffer, 1).writeInt(0xFF).writeInt(-5).writeInt(64).writeInt(7);
		start(buffer, 2).writeInt(0xFF).writeInt(-5).writeInt(7);
		start(buffer, 3).writeInt(0xFF).writeFloat(1.5F);
		return buffer;
	}

	private static PacketBuffer start(final PacketBuffer buffer, final int kind) {
		buffer.writeLong(1L).writeLong(2L).writeByte(kind);
		return buffer;
	}
}
