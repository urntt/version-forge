package com.urntt.version.client.option;

/** {@link NewerOption#CHAT_DRAFTS}: the message that was not sent, which stays until it is sent, emptied, or the game ends. */
public final class ChatDrafts {
	private static final String COMMAND = "/";

	/** Empty for none. */
	private static String draft = "";

	private ChatDrafts() {
	}

	/** The draft for a chat that would start with {@code start}, or an empty text. The key for commands only finds commands. */
	public static String find(final String start) {
		return NewerOption.CHAT_DRAFTS.isOn() && draft.startsWith(start) ? draft : "";
	}

	/** Called when the chat closes with {@code text} in it. */
	public static void onClosed(final String text, final boolean wasSent) {
		draft = wasSent || text.trim().isEmpty() || !NewerOption.CHAT_DRAFTS.isOn() ? "" : text;
	}

	/** Whether the chat opens with the start of a command, or empty. Anything else is a suggestion that a draft must not replace. */
	public static boolean isPlain(final String start) {
		return start.isEmpty() || start.equals(COMMAND);
	}
}
