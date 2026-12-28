package com.urntt.version.network;

import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import java.io.IOException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

/** Tells clients about the hands of another player what 1.8.9 has no way to tell. */
public final class HandsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:hands";
	private static final int LEFT_HANDED = 1;
	private static final int SWINGS_OFFHAND = 2;
	private static final int USES_OFFHAND = 4;

	private final int entityId;
	private final int flags;
	private final ItemStack offhand;

	private HandsPayload(final int entityId, final int flags, final ItemStack offhand) {
		this.entityId = entityId;
		this.flags = flags;
		this.offhand = offhand;
	}

	public static HandsPayload of(final EntityPlayer player) {
		return new HandsPayload(player.getEntityId(), flags(player), ItemStack.copyItemStack(offhand(player)));
	}

	private static int flags(final EntityPlayer player) {
		TwoHandedPlayer hands = (TwoHandedPlayer) player;
		return (hands.version$isLeftHanded() ? LEFT_HANDED : 0) | (hands.version$swingsOffhand() ? SWINGS_OFFHAND : 0)
				| (hands.version$usesOffhand() ? USES_OFFHAND : 0);
	}

	/** While the player acts with the offhand, its item is in the main hand. */
	private static ItemStack offhand(final EntityPlayer player) {
		int slot = ((TwoHandedPlayer) player).version$offhandSlot();
		return slot == TwoHandedPlayer.NO_SLOT ? Offhand.get(player) : player.inventory.mainInventory[slot];
	}

	public int entityId() {
		return this.entityId;
	}

	/** Whether this is still true of {@code player}. */
	public boolean describes(final EntityPlayer player) {
		return this.entityId == player.getEntityId() && this.flags == flags(player)
				&& ItemStack.areItemStacksEqual(this.offhand, offhand(player));
	}

	/** Whether this is what clients take for granted. */
	public boolean isUsual() {
		return this.flags == 0 && this.offhand == null;
	}

	public void applyTo(final EntityPlayer player) {
		apply(this.flags, (TwoHandedPlayer) player);
		// An item in use has to stay the same object.
		if (!ItemStack.areItemStacksEqual(Offhand.get(player), this.offhand)) {
			Offhand.set(player, this.offhand);
		}
	}

	static void apply(final int flags, final TwoHandedPlayer player) {
		player.version$setLeftHanded((flags & LEFT_HANDED) != 0);
		player.version$setSwingsOffhand((flags & SWINGS_OFFHAND) != 0);
		player.version$setUsesOffhand((flags & USES_OFFHAND) != 0);
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.entityId);
		buffer.writeByte(this.flags);
		buffer.writeItemStackToBuffer(this.offhand);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static HandsPayload read(final PacketBuffer buffer) {
		try {
			return new HandsPayload(buffer.readVarIntFromBuffer(), buffer.readByte(), buffer.readItemStackFromBuffer());
		} catch (IOException e) {
			throw new IllegalArgumentException("The item is malformed", e);
		}
	}
}
