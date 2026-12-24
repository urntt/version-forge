package com.urntt.version.advancement;

import java.util.Locale;
import net.minecraft.util.EnumChatFormatting;

/** The kinds of advancements, which differ in their frames and in how they are announced. */
public enum Frame {
	TASK(EnumChatFormatting.GREEN),
	CHALLENGE(EnumChatFormatting.DARK_PURPLE),
	GOAL(EnumChatFormatting.GREEN);

	private final EnumChatFormatting color;

	Frame(final EnumChatFormatting color) {
		this.color = color;
	}

	/** The color of its title in chat. */
	public EnumChatFormatting color() {
		return this.color;
	}

	/** The name in data packs and in what the frame's pictures and texts are called. */
	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}
}
