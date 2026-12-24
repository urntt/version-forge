package com.urntt.version.hand;

/** Every player. A client only knows of other players what {@link com.urntt.version.network.HandsPayload} tells it. */
public interface TwoHandedPlayer {
	/** The answer of {@link #version$offhandSlot} for a player who does not act with their offhand. */
	int NO_SLOT = -1;

	/** Whether the main hand is the left one. The player's own client asks its option instead. */
	boolean version$isLeftHanded();

	void version$setLeftHanded(boolean isLeftHanded);

	/** Whether the arm that swings, or swung last, is that of the offhand. */
	boolean version$swingsOffhand();

	void version$setSwingsOffhand(boolean swings);

	/** Whether the item in use is that of the offhand. */
	boolean version$usesOffhand();

	void version$setUsesOffhand(boolean uses);

	/** The hotbar slot whose item has changed places with that of the offhand, while the player acts with it. */
	int version$offhandSlot();

	void version$setOffhandSlot(int slot);
}
