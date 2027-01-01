package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

final class RecipesPayloadTest {
	@Test
	void readsWhatItWrote() {
		for (RecipesPayload written : new RecipesPayload[] {new RecipesPayload(false, Collections.emptySet()),
				new RecipesPayload(true, Arrays.asList("chest", "planks@4", "dye@7#2"))}) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			written.write(buffer);
			RecipesPayload read = RecipesPayload.read(buffer);
			assertEquals(written.isLimited(), read.isLimited());
			assertEquals(new LinkedHashSet<>(written.names()), read.names());
			assertEquals(0, buffer.readableBytes());
		}
	}

	@Test
	void refusesLessThanItAnnounces() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeBoolean(true);
		buffer.writeVarIntToBuffer(2);
		buffer.writeString("chest");
		assertThrows(RuntimeException.class, () -> RecipesPayload.read(buffer));
	}
}
