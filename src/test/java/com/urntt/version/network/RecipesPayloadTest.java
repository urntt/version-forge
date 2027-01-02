package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

final class RecipesPayloadTest {
	@Test
	void readsWhatItWrote() {
		List<String> names = Arrays.asList("chest", "planks@4", "dye@7#2");
		for (RecipesPayload written : new RecipesPayload[] {
				new RecipesPayload(false, true, Collections.emptySet(), Collections.emptySet(), Collections.emptySet()),
				new RecipesPayload(true, false, names, Arrays.asList("chest", "dye@7#2"), Collections.singleton("chest")),
				new RecipesPayload(true, true, names, Collections.emptySet(), Collections.singleton("planks@4"))}) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			written.write(buffer);
			RecipesPayload read = RecipesPayload.read(buffer);
			assertEquals(written.isLimited(), read.isLimited());
			assertEquals(written.isWhole(), read.isWhole());
			assertEquals(written.names(), read.names());
			assertEquals(written.unseen(), read.unseen());
			assertEquals(written.news(), read.news());
			assertEquals(0, buffer.readableBytes());
		}
	}

	@Test
	void onlyTellsOfTheRecipesItNames() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new RecipesPayload(false, false, Collections.singleton("chest"), Arrays.asList("chest", "boat"), Collections.singleton("boat")).write(buffer);
		RecipesPayload read = RecipesPayload.read(buffer);
		assertEquals(Collections.singleton("chest"), read.unseen());
		assertEquals(Collections.emptySet(), read.news());
	}

	@Test
	void refusesLessThanItAnnounces() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeBoolean(true);
		buffer.writeBoolean(true);
		buffer.writeVarIntToBuffer(2);
		buffer.writeString("chest");
		buffer.writeByte(0);
		assertThrows(RuntimeException.class, () -> RecipesPayload.read(buffer));
	}
}
