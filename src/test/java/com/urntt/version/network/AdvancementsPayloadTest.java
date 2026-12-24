package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.advancement.Frame;
import com.urntt.version.advancement.Samples;
import com.urntt.version.advancement.Shown;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

class AdvancementsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(AdvancementsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void everythingArrives() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new AdvancementsPayload(true, false, Arrays.asList(Samples.shown("a:root", null, Frame.TASK, 2), Samples.shown("a:next", "a:root", Frame.CHALLENGE, 1)),
				Collections.singletonList(new ResourceLocation("b:gone")), true).write(buffer);
		AdvancementsPayload read = AdvancementsPayload.read(buffer);
		assertEquals(0, buffer.readableBytes());
		assertTrue(read.isOn() && !read.isWhole() && read.isNews());
		assertEquals(Collections.singletonList(new ResourceLocation("b:gone")), read.gone());
		Shown root = read.shown().get(0);
		assertNull(root.parentId);
		assertTrue(root.isDone());
		Shown next = read.shown().get(1);
		assertEquals(new ResourceLocation("a:next"), next.id);
		assertEquals(new ResourceLocation("a:root"), next.parentId);
		assertFalse(next.isDone());
		assertEquals("1/2 at 1.0, 2.5", next.metCount + "/" + next.requirementCount + " at " + next.x + ", " + next.y);
		assertEquals("title description background CHALLENGE true false", next.display.title.getUnformattedText() + " "
				+ next.display.description.getUnformattedText() + " " + next.display.background + " " + next.display.frame + " " + next.display.hasToast + " "
				+ next.display.isHidden);
	}

	@Test
	void theEndIsShort() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		AdvancementsPayload.NONE.write(buffer);
		assertEquals(new PacketBuffer(Unpooled.buffer().writeBytes(new byte[] {0, 1, 0, 0, 0})), buffer);
	}

	@Test
	void whatIsMissingIsAnError() {
		assertThrows(RuntimeException.class, () -> AdvancementsPayload.read(new PacketBuffer(Unpooled.buffer().writeBytes(new byte[] {1, 1, 0, 1}))));
	}
}
