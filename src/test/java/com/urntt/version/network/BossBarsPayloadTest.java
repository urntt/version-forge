package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.command.show.BossBar;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class BossBarsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(BossBarsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		BossBarsPayload.Bar one = new BossBarsPayload.Bar("a:b", "\"One\"", BossBar.Color.WHITE, BossBar.Style.NOTCHED_20, 0.25F);
		BossBarsPayload.Bar two = new BossBarsPayload.Bar("c:d", "{}", BossBar.Color.PINK, BossBar.Style.PROGRESS, 1.0F);
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new BossBarsPayload(Arrays.asList(one, two)).write(buffer);
		assertEquals(1 + (4 + 6 + 2 + 4) + (4 + 3 + 2 + 4), buffer.readableBytes());
		BossBarsPayload read = BossBarsPayload.read(buffer);
		assertEquals(0, buffer.readableBytes());
		assertEquals(2, read.bars.size());
		BossBarsPayload.Bar first = read.bars.get(0);
		assertEquals("a:b \"One\" WHITE NOTCHED_20 0.25", first.id + " " + first.name + " " + first.color + " " + first.style + " " + first.progress);
		assertEquals("c:d", read.bars.get(1).id);
		assertThrows(RuntimeException.class, () -> BossBarsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
