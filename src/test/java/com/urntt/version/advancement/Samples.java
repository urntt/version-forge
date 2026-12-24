package com.urntt.version.advancement;

import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;

/** Advancements without what only a running game knows, such as items. */
public final class Samples {
	static final String CRITERION = "done";

	private Samples() {
	}

	/** One whose only criterion is {@link #CRITERION}. */
	static Advancement advancement(final String name, final String parent, final Display display) {
		return advancement(name, parent, display, Arrays.asList(Collections.singleton(CRITERION)));
	}

	static Advancement advancement(final String name, final String parent, final Display display, final List<Set<String>> requirements) {
		Map<String, Criterion<?>> criteria = new LinkedHashMap<>();
		for (String criterion : requirements.stream().flatMap(Set::stream).collect(Collectors.toList())) {
			criteria.put(criterion, Trigger.parse(new JsonParser().parse("{'trigger': 'impossible'}")));
		}
		return new Advancement(new ResourceLocation(name), parent == null ? null : new ResourceLocation(parent), display, criteria, requirements, 0);
	}

	/** Without an icon. */
	public static Display display(final Frame frame, final boolean isHidden) {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeShort(-1);
		try {
			buffer.writeChatComponent(new ChatComponentText("title"));
			buffer.writeChatComponent(new ChatComponentText("description"));
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		buffer.writeString("background");
		buffer.writeEnumValue(frame);
		buffer.writeBoolean(true);
		buffer.writeBoolean(isHidden);
		return Display.read(buffer);
	}

	/** One that is done if {@code met} is 2. */
	public static Shown shown(final String name, final String parent, final Frame frame, final int met) {
		return new Shown(new ResourceLocation(name), parent == null ? null : new ResourceLocation(parent), display(frame, false), 1.0F, 2.5F, 2, met);
	}
}
