package com.urntt.version.water;

/** What {@link Waterlogging} keeps in a chunk. */
public interface WateredChunk {
	/** Where blocks with water in them are, see {@link Waterlogging#index}, in ascending order. Never changed itself. */
	int[] version$water();

	void version$setWater(int[] places);
}
