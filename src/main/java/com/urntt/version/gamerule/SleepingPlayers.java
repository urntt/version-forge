package com.urntt.version.gamerule;

import com.urntt.version.text.ServerTexts;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;

/**
 * How many of a world's players sleep, for {@link NewerGameRule#PLAYERS_SLEEPING_PERCENTAGE}. Spectators do not count.
 */
public final class SleepingPlayers {
	public static final SleepingPlayers NONE = new SleepingPlayers(0, 0);
	private static final float PERCENT = 100.0F;

	private final int active;
	private final int sleeping;

	private SleepingPlayers(final int active, final int sleeping) {
		this.active = active;
		this.sleeping = sleeping;
	}

	/** Counts the players who are in bed. */
	public static SleepingPlayers count(final List<EntityPlayer> players) {
		return count(players, EntityPlayer::isPlayerSleeping);
	}

	/** Counts the players who have been in bed for long enough to skip the night. */
	public static SleepingPlayers countFullyAsleep(final List<EntityPlayer> players) {
		return count(players, EntityPlayer::isPlayerFullyAsleep);
	}

	private static SleepingPlayers count(final List<EntityPlayer> players, final Predicate<EntityPlayer> sleeps) {
		int active = 0;
		int sleeping = 0;
		for (EntityPlayer player : players) {
			if (!player.isSpectator()) {
				active++;
				if (sleeps.test(player)) {
					sleeping++;
				}
			}
		}
		return new SleepingPlayers(active, sleeping);
	}

	public boolean areEnough(final int percentage) {
		return this.sleeping >= this.needed(percentage);
	}

	private int needed(final int percentage) {
		return Math.max(1, MathHelper.ceiling_float_int(this.active * percentage / PERCENT));
	}

	/**
	 * Tells {@code players} how many of them sleep, if that has changed since {@code before} and the night can be skipped
	 * at all. The host of a world has nobody to tell while they are alone in it.
	 */
	public void announce(final SleepingPlayers before, final int percentage, final List<EntityPlayer> players,
			final MinecraftServer server) {
		boolean changed = this.active != before.active || this.sleeping != before.sleeping;
		if (!changed || this.sleeping == 0 && before.sleeping == 0 || percentage > NewerGameRule.EVERYONE
				|| server.isSinglePlayer() && server.getCurrentPlayerCount() == 1) {
			return;
		}
		for (EntityPlayer player : players) {
			if (this.areEnough(percentage)) {
				ServerTexts.showOnActionBar(player, ServerTexts.SKIPPING_NIGHT);
			} else {
				ServerTexts.showOnActionBar(player, ServerTexts.PLAYERS_SLEEPING, this.sleeping, this.needed(percentage));
			}
		}
	}
}
