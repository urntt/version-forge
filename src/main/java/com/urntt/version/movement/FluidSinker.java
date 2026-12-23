package com.urntt.version.movement;

/** An entity that may sink in fluids in its own way, which only the client's own player does. */
public interface FluidSinker {
	/** What pulls it down in water in this tick, without any effect. {@code vanilla} is what does so in 1.8.9. */
	double version$sinkInWater(double vanilla);

	double version$sinkInLava(double vanilla);
}
