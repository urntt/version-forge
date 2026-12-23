package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Vec3;
import org.junit.jupiter.api.Test;

class MovePayloadTest {
	private static final Vec3 PLACE = new Vec3(1.5, -2.25, 3.0E6);

	@Test
	void keepsWhatItTells() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new MovePayload(300, Arrays.asList(new MovePayload.Step(new Vec3(1.0, 2.0, 3.0), 1), new MovePayload.Step(new Vec3(4.0, 5.0, 6.0), 200)), 400, true,
				PLACE, MovePayload.Follows.NOTHING_AND_PLACE).write(buffer);
		MovePayload read = MovePayload.read(buffer);
		assertEquals(300, read.entityId());
		assertEquals(2, read.steps().size());
		assertEquals(4.0, read.steps().get(1).position().xCoord);
		assertEquals(1, read.steps().get(0).ticks());
		assertEquals(200, read.steps().get(1).ticks());
		assertEquals(400, read.ticks());
		assertTrue(read.isImmediate());
		assertEquals(0.0, PLACE.distanceTo(read.position().get()));
		assertEquals(MovePayload.Follows.NOTHING_AND_PLACE, read.follows());
		assertFalse(buffer.isReadable());
	}

	@Test
	void tellsOnlyWhatThereIs() {
		for (MovePayload.Follows follows : MovePayload.Follows.values()) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			new MovePayload(1, Collections.emptyList(), 0, false, null, follows).write(buffer);
			MovePayload read = MovePayload.read(buffer);
			assertFalse(read.position().isPresent());
			assertFalse(read.isImmediate());
			assertTrue(read.steps().isEmpty());
			assertEquals(follows, read.follows());
			assertFalse(buffer.isReadable());
		}
	}

	@Test
	void doesNotTakeTooManySteps() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new MovePayload(1, Collections.nCopies(100, new MovePayload.Step(PLACE, 1)), 0, false, null, MovePayload.Follows.PACKET).write(buffer);
		assertEquals(16, MovePayload.read(buffer).steps().size());
		PacketBuffer broken = new PacketBuffer(Unpooled.buffer());
		broken.writeVarIntToBuffer(1);
		broken.writeByte(0);
		broken.writeVarIntToBuffer(0);
		broken.writeByte(17);
		assertThrows(IllegalArgumentException.class, () -> MovePayload.read(broken));
	}
}
