package com.urntt.version.advancement;

import com.google.gson.JsonParseException;
import com.urntt.version.data.Fields;
import com.urntt.version.data.ItemTests;
import java.io.IOException;
import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.IChatComponent;

/** How an advancement looks. */
public final class Display {
	public final ItemStack icon;
	public final IChatComponent title;
	public final IChatComponent description;
	/** The picture behind a whole tree, which its root has; may be empty. */
	public final String background;
	public final Frame frame;
	/** Whether players see a message in the corner of the screen when they get it. */
	public final boolean hasToast;
	final boolean isAnnounced;
	/** Whether nobody sees it before they have it. */
	public final boolean isHidden;

	private Display(final ItemStack icon, final IChatComponent title, final IChatComponent description, final String background,
			final Frame frame, final boolean hasToast, final boolean isAnnounced, final boolean isHidden) {
		this.icon = icon;
		this.title = title;
		this.description = description;
		this.background = background;
		this.frame = frame;
		this.hasToast = hasToast;
		this.isAnnounced = isAnnounced;
		this.isHidden = isHidden;
	}

	static Display parse(final Fields fields) {
		Display display = new Display(ItemTests.stack(fields.need("icon")), text(fields, "title"), text(fields, "description"),
				fields.text("background", ""), frame(fields.text("frame", Frame.TASK.id())), fields.flag("show_toast", true),
				fields.flag("announce_to_chat", true), fields.flag("hidden", false));
		fields.end();
		return display;
	}

	private static IChatComponent text(final Fields fields, final String name) {
		IChatComponent text = IChatComponent.Serializer.jsonToComponent(fields.need(name).toString());
		if (text == null) {
			throw new JsonParseException("Not a text: " + name);
		}
		return text;
	}

	private static Frame frame(final String name) {
		for (Frame frame : Frame.values()) {
			if (frame.id().equals(name.toLowerCase(Locale.ROOT))) {
				return frame;
			}
		}
		throw new JsonParseException("There is no frame " + name);
	}

	void write(final PacketBuffer buffer) {
		buffer.writeItemStackToBuffer(this.icon);
		writeText(buffer, this.title);
		writeText(buffer, this.description);
		buffer.writeString(this.background);
		buffer.writeEnumValue(this.frame);
		buffer.writeBoolean(this.hasToast);
		buffer.writeBoolean(this.isHidden);
	}

	private static void writeText(final PacketBuffer buffer, final IChatComponent text) {
		try {
			buffer.writeChatComponent(text);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	static Display read(final PacketBuffer buffer) {
		try {
			return new Display(buffer.readItemStackFromBuffer(), buffer.readChatComponent(), buffer.readChatComponent(),
					buffer.readStringFromBuffer(Short.MAX_VALUE), buffer.readEnumValue(Frame.class), buffer.readBoolean(), false, buffer.readBoolean());
		} catch (IOException e) {
			throw new IllegalArgumentException(e);
		}
	}
}
