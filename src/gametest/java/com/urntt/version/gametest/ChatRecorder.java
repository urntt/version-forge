package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Records the chat messages the client receives until it is closed. Only used on the client thread. */
public final class ChatRecorder implements AutoCloseable {
	private final List<IChatComponent> messages = new ArrayList<>();

	ChatRecorder() {
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void onChat(final ClientChatReceivedEvent event) {
		this.messages.add(event.message);
	}

	/** Whether a message contains {@code text}, as the player reads it. */
	boolean contains(final String text) {
		for (IChatComponent message : this.messages) {
			if (message.getUnformattedText().contains(text)) {
				return true;
			}
		}
		return false;
	}

	void clear() {
		this.messages.clear();
	}

	@Override
	public String toString() {
		List<String> texts = new ArrayList<>();
		for (IChatComponent message : this.messages) {
			texts.add(message.getUnformattedText());
		}
		return texts.toString();
	}

	@Override
	public void close() {
		MinecraftForge.EVENT_BUS.unregister(this);
	}
}
