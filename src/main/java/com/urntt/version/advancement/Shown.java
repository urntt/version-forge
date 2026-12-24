package com.urntt.version.advancement;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

/** An advancement as a client knows it, with how much of it the player has done. */
public final class Shown {
	public final ResourceLocation id;
	/** The nearest one before it that can be seen, or null. */
	public final ResourceLocation parentId;
	public final Display display;
	public final float x;
	public final float y;
	public final int requirementCount;
	public final int metCount;

	Shown(final ResourceLocation id, final ResourceLocation parentId, final Display display, final float x, final float y,
			final int requirementCount, final int metCount) {
		this.id = id;
		this.parentId = parentId;
		this.display = display;
		this.x = x;
		this.y = y;
		this.requirementCount = requirementCount;
		this.metCount = metCount;
	}

	static Shown of(final Advancement advancement, final Progress progress) {
		Advancement parent = advancement.parent();
		while (parent != null && parent.display() == null) {
			parent = parent.parent();
		}
		return new Shown(advancement.id(), parent == null ? null : parent.id(), advancement.display(), advancement.x(), advancement.y(),
				advancement.requirementCount(), progress.metCount(advancement));
	}

	public boolean isDone() {
		return this.metCount == this.requirementCount;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeString(this.id.toString());
		buffer.writeString(this.parentId == null ? "" : this.parentId.toString());
		this.display.write(buffer);
		buffer.writeFloat(this.x);
		buffer.writeFloat(this.y);
		buffer.writeVarIntToBuffer(this.requirementCount);
		buffer.writeVarIntToBuffer(this.metCount);
	}

	/** Reads what {@link #write} wrote. */
	public static Shown read(final PacketBuffer buffer) {
		ResourceLocation id = new ResourceLocation(buffer.readStringFromBuffer(Short.MAX_VALUE));
		String parent = buffer.readStringFromBuffer(Short.MAX_VALUE);
		return new Shown(id, parent.isEmpty() ? null : new ResourceLocation(parent), Display.read(buffer), buffer.readFloat(), buffer.readFloat(),
				buffer.readVarIntFromBuffer(), buffer.readVarIntFromBuffer());
	}
}
