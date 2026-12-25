package com.urntt.version.network;

import com.urntt.version.command.show.BossBar;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.IChatComponent;

/** All bars that a player sees because of commands. */
public final class BossBarsPayload {
	public static final String CHANNEL = "version:boss_bars";
	private static final int LONGEST_NAME = 32767;

	public final List<Bar> bars;

	public BossBarsPayload(final List<Bar> bars) {
		this.bars = bars;
	}

	static BossBarsPayload of(final List<BossBar> bars) {
		List<Bar> told = new ArrayList<>();
		bars.forEach(bar -> told.add(new Bar(bar.id.toString(), IChatComponent.Serializer.componentToJson(bar.name()), bar.color(), bar.style(),
				bar.progress())));
		return new BossBarsPayload(told);
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.bars.size());
		for (Bar bar : this.bars) {
			buffer.writeString(bar.id);
			buffer.writeString(bar.name);
			buffer.writeByte(bar.color.ordinal());
			buffer.writeByte(bar.style.ordinal());
			buffer.writeFloat(bar.progress);
		}
	}

	/** @throws RuntimeException if the packet is not one that {@link #write} makes */
	public static BossBarsPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		List<Bar> bars = new ArrayList<>();
		for (int index = 0; index < count; index++) {
			bars.add(new Bar(buffer.readStringFromBuffer(LONGEST_NAME), buffer.readStringFromBuffer(LONGEST_NAME),
					BossBar.Color.values()[buffer.readByte()], BossBar.Style.values()[buffer.readByte()], buffer.readFloat()));
		}
		return new BossBarsPayload(bars);
	}

	/** What a client needs to know to draw one. */
	public static final class Bar {
		public final String id;
		/** As JSON, which is only a text again where someone sees it. */
		public final String name;
		public final BossBar.Color color;
		public final BossBar.Style style;
		public final float progress;

		public Bar(final String id, final String name, final BossBar.Color color, final BossBar.Style style, final float progress) {
			this.id = id;
			this.name = name;
			this.color = color;
			this.style = style;
			this.progress = progress;
		}
	}
}
