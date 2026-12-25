package com.urntt.version.command.parse;

import com.google.gson.JsonParseException;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import net.minecraft.command.CommandException;
import net.minecraft.util.ChatComponentProcessor;
import net.minecraft.util.IChatComponent;

/** Texts with colors and more, which commands take as JSON, or just as a word or a text in quotes. */
public final class TextReader {
	private TextReader() {
	}

	/** Reads the rest of the command as one. */
	public static IChatComponent read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String json = reader.rest();
		IChatComponent text = null;
		try {
			text = IChatComponent.Serializer.jsonToComponent(json);
		} catch (JsonParseException | IllegalStateException | NumberFormatException e) {
			// The error below says so.
		}
		if (text == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.text", json);
		}
		return text;
	}

	/** The text with the names and scores that it asks for. */
	public static IChatComponent resolve(final CommandSource source, final IChatComponent text) throws CommandException {
		try {
			return ChatComponentProcessor.processComponent(source, text, source.getCommandSenderEntity());
		} catch (IllegalStateException e) {
			throw Replies.failure(source, "commands.version.parse.text", text.getUnformattedText());
		}
	}
}
