package com.urntt.version.gametest;

import com.urntt.version.network.MovePayload;
import java.util.ArrayList;
import java.util.List;

/** Records what a server with the mod tells the client about how entities move; only used on the client's thread. */
public final class ToldMovements {
	private static final List<MovePayload> TOLD = new ArrayList<>();

	private ToldMovements() {
	}

	public static void record(final MovePayload move) {
		TOLD.add(move);
	}

	/** What was told since the last call. */
	static List<MovePayload> take() {
		List<MovePayload> told = new ArrayList<>(TOLD);
		TOLD.clear();
		return told;
	}
}
