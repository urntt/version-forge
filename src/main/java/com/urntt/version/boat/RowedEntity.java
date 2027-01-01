package com.urntt.version.boat;

/** What the mod adds to every boat. */
public interface RowedEntity {
	RowedBoat version$rowed();

	ColumnBoat version$column();

	/** Makes the boat as large as in the newer game or in 1.8.9. */
	void version$resize(boolean isNewer);
}
