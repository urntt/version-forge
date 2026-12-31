package com.urntt.version.mob;

/** What moves a mob, which can also let it circle around someone while it looks at them. */
public interface Strafing {
	/** Moves the mob for one tick, forwards or backwards and to a side, at a quarter of its speed. */
	void version$strafe(float forward, float sideways);
}
