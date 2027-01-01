package com.urntt.version.gametest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

/** Makes the client draw its world as if something were there that is not. */
final class Scenery {
	private Scenery() {
	}

	/**
	 * Lets the client take its world for that of another dimension.
	 *
	 * @return the real one, to be given to {@link #setProvider} later
	 */
	static WorldProvider enter(final World world, final int dimension) {
		WorldProvider real = world.provider;
		WorldProvider provider = WorldProvider.getProviderForDimension(dimension);
		provider.registerWorld(world);
		setProvider(world, provider);
		return real;
	}

	static void setProvider(final World world, final WorldProvider provider) {
		Internals.set(world, World.class, "provider", provider);
	}

	/** Lets a boss darken the world, from 0 to 1. */
	static void setBoss(final Minecraft client, final float darkening) {
		for (String field : new String[] {"bossColorModifier", "bossColorModifierPrev"}) {
			Internals.set(client.entityRenderer, EntityRenderer.class, field, darkening);
		}
	}
}
