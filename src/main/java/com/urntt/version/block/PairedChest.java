package com.urntt.version.block;

/** What {@link ChestPairs} notes in a chest. */
public interface PairedChest {
	/** The number of the horizontal direction of the other half, or one of the numbers in {@link ChestPairs}. */
	int version$partner();

	void version$setPartner(int partner);
}
