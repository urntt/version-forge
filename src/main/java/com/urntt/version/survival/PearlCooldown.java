package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;

/**
 * How long a player has to wait until the next ender pearl for {@link Features#PEARL_COOLDOWN}, which 26.4.1 counts for
 * every item with a cooldown ({@code ItemCooldowns}). Each player has one on either side.
 */
public final class PearlCooldown {
	/** One second. */
	public static final int TICKS = 20;
	/**
	 * How much earlier than that the server takes a throw. A client counts its own ticks, and two of its packets can arrive
	 * closer together than it sent them.
	 */
	private static final int TOLERANCE = 2;

	/** What the mod keeps for each player. */
	public interface Holder {
		PearlCooldown version$pearlCooldown();
	}

	/** In the ticks of the player's existence. */
	private int end;

	public static PearlCooldown of(final EntityPlayer player) {
		return ((Holder) player).version$pearlCooldown();
	}

	public static boolean applies(final EntityPlayer player) {
		return VersionRules.version(Features.PEARL_COOLDOWN, player) == GameVersion.V26_4_1;
	}

	/** Whether {@code player} still has to wait. */
	public boolean blocks(final EntityPlayer player) {
		return this.end - player.ticksExisted > (player.worldObj.isRemote ? 0 : TOLERANCE);
	}

	public void start(final EntityPlayer player) {
		this.end = player.ticksExisted + TICKS;
	}

	/** How much of the time is left, from 1 to 0, {@code part} of a tick from the last one. */
	public float left(final EntityPlayer player, final float part) {
		return Math.min(Math.max((this.end - (player.ticksExisted + part)) / TICKS, 0.0F), 1.0F);
	}
}
