package com.urntt.version.tick;

import com.urntt.version.VersionRules;
import com.urntt.version.command.Replies;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.VersionNetworking;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

/**
 * The server's {@link TickRate}, which also decides how long its loop waits between two ticks ({@code
 * ServerTickRateManager}). A sprint lets a number of ticks follow each other without waiting.
 */
public final class ServerTicks extends TickRate {
	private static final long SECOND = TimeUnit.SECONDS.toNanos(1L);
	private static final long MILLISECOND = TimeUnit.MILLISECONDS.toNanos(1L);
	/** How long a sprint goes on before the loop looks at the clock again. */
	private static final long SPRINT_ROUND = TimeUnit.MILLISECONDS.toNanos(50L);

	private static final int NORMAL_WAIT = 50;

	/** The whole milliseconds until the next tick, which vanilla's loop counts in, and the rest of them in nanoseconds. */
	private long wait = NORMAL_WAIT;
	private long rest;

	private long sprint;
	private long sprintLeft;
	private long sprintNanos;
	private boolean wasFrozenBeforeSprint;
	private boolean isSprintTick;
	private long tickStart;

	public static boolean applies() {
		return VersionRules.server(Features.TICK_COMMAND) == GameVersion.V26_4_1;
	}

	public long nanosPerTick() {
		return (long) ((double) SECOND / this.rate());
	}

	// The commands

	public void setRate(final float rate) {
		this.set(rate, this.isFrozen(), this.steps());
		this.rest = 0L;
		this.planNextTick();
		VersionNetworking.broadcastTickRate(MinecraftServer.getServer());
	}

	public void setFrozen(final boolean freezes) {
		this.set(this.rate(), freezes, this.steps());
		VersionNetworking.broadcastTickRate(MinecraftServer.getServer());
	}

	/** Lets a frozen world move for some ticks, or stops that with 0. */
	public void step(final int ticks) {
		this.set(this.rate(), this.isFrozen(), ticks);
		VersionNetworking.broadcastTickRate(MinecraftServer.getServer());
	}

	public boolean isSprinting() {
		return this.sprint > 0L;
	}

	public void startSprint(final int ticks) {
		this.sprint = ticks;
		this.sprintLeft = ticks;
		this.sprintNanos = 0L;
		this.wasFrozenBeforeSprint = this.isFrozen();
		this.setFrozen(false);
	}

	/** Ends a sprint, finished or not, and tells {@code sender} and the operators how fast it was. */
	public void endSprint(final ICommandSender sender) {
		long ticks = this.sprint - this.sprintLeft;
		double millis = Math.max(1.0, this.sprintNanos) / MILLISECOND;
		String perTick = String.format(Locale.ROOT, "%.2f", ticks == 0L ? (double) this.nanosPerTick() / MILLISECOND : millis / ticks);
		this.sprint = 0L;
		this.sprintLeft = 0L;
		Replies.announce(sender, "commands.version.tick.sprint.report", (int) (TimeUnit.SECONDS.toMillis(1L) * ticks / millis), perTick);
		this.setFrozen(this.wasFrozenBeforeSprint);
	}

	// The loop

	/** At the start of each tick that is not paused. */
	public void onTickStart(final MinecraftServer server) {
		if (!applies() && (!this.isNormal() || this.isFrozen() || this.isSprinting())) {
			this.sprint = 0L;
			this.sprintLeft = 0L;
			this.set(NORMAL, false, 0);
			this.rest = 0L;
			this.planNextTick();
			VersionNetworking.broadcastTickRate(server);
		}
		if (this.isSprinting() && this.sprintLeft == 0L) {
			this.endSprint(server);
		}
		this.tick();
		this.isSprintTick = this.isSprinting();
		if (this.isSprintTick) {
			this.sprintLeft--;
			this.tickStart = System.nanoTime();
		}
	}

	public void onTickEnd() {
		if (this.isSprintTick) {
			this.sprintNanos += System.nanoTime() - this.tickStart;
		}
	}

	/** The time between two ticks for vanilla's loop, in milliseconds. */
	public long millisPerTick() {
		return this.wait;
	}

	/** Runs the ticks that are due after {@link #millisPerTick}: one, or several if there are more than 1000 per second. */
	public void run(final MinecraftServer server) {
		server.tick();
		this.planNextTick();
		while (this.wait == 0L && server.isServerRunning()) {
			server.tick();
			this.planNextTick();
		}
		this.wait = Math.max(this.wait, 1L);
	}

	private void planNextTick() {
		this.rest += this.nanosPerTick();
		this.wait = this.rest / MILLISECOND;
		this.rest -= this.wait * MILLISECOND;
	}

	/** What the loop does until the next tick is due: nothing, or as many ticks of a sprint as it can. */
	public void idle(final MinecraftServer server, final long millis) throws InterruptedException {
		long start = System.nanoTime();
		while (this.isSprinting() && server.isServerRunning() && System.nanoTime() - start < SPRINT_ROUND) {
			long left = this.sprintLeft;
			server.tick();
			if (this.isSprinting() && this.sprintLeft == left) {
				// The game is paused.
				Thread.sleep(millis);
				return;
			}
			if (!this.isSprinting()) {
				return;
			}
		}
		if (System.nanoTime() - start < MILLISECOND) {
			Thread.sleep(millis);
		}
	}
}
