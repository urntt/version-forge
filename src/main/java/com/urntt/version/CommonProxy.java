package com.urntt.version;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.world.SimulationDistance;
import java.io.File;
import net.minecraft.entity.Entity;
import net.minecraft.item.crafting.IRecipe;

/** What the mod does on one side only: nothing on a dedicated server. */
public class CommonProxy {
	/** @param configDirectory Forge's config directory */
	public void preInit(final File configDirectory) {
	}

	public void init() {
	}

	/** Whether {@code entity} is the player of this client. */
	public boolean isOwnPlayer(final Entity entity) {
		return false;
	}

	/** Whether this client is on a server with the mod that follows {@code version} of {@code feature}. */
	public boolean isServers(final Feature feature, final GameVersion version) {
		return false;
	}

	/** Whether the rules of teams that the server has told this client let {@code pusher} push {@code other}. */
	public boolean allowsPush(final Entity pusher, final Entity other) {
		return true;
	}

	/** How many times as far away as usual a client is told of entities. */
	public float entityDistance() {
		return 1.0F;
	}

	/** How many chunks around players entities move, or {@link SimulationDistance#UNLIMITED}. */
	public int simulationDistance() {
		return SimulationDistance.UNLIMITED;
	}

	/** Whether the server lets the player of this client make only what they know. */
	public boolean isCraftingLimited() {
		return false;
	}

	/** Whether the player of this client knows {@code recipe}, or does not have to. */
	public boolean knowsRecipe(final IRecipe recipe) {
		return true;
	}

	/** Whether this client is on a server with the mod. */
	public boolean hasServerMod() {
		return false;
	}

	/** Lets the client hear a sound of {@link Features#MORE_SOUNDS}, if the player wants to. */
	public void playSound(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
	}

	/** Lets the client hear an oar of a newer boat in water or on land. */
	public void playOar(final boolean isInWater, final double x, final double y, final double z) {
	}
}
