package com.urntt.version.hand;

import com.urntt.version.network.HandsPayload;

/** The server's connection to a player. */
public interface HandConnection {
	/** The window's changes are only sent when the player no longer acts with the offhand, and the items are where they belong. */
	void version$holdBackChanges();

	/** Sends what waited for the player to be done acting with the offhand. */
	void version$sendHeldBack();

	/** What those who see the player know of their hands, or {@code null} if nobody has been told yet. */
	HandsPayload version$toldHands();

	void version$setToldHands(HandsPayload hands);
}
