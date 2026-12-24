package com.urntt.version.advancement;

import com.urntt.version.data.Condition;
import com.urntt.version.data.Situation;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * One of the things that a player has to do for an advancement.
 *
 * @param <T> what its trigger tells
 */
final class Criterion<T> {
	final Trigger<T> trigger;
	private final Condition player;
	private final Trigger.Test<T> test;

	Criterion(final Trigger<T> trigger, final Condition player, final Trigger.Test<T> test) {
		this.trigger = trigger;
		this.player = player;
		this.test = test;
	}

	/** Whether {@code what} has happened to the player as the advancement asks. */
	boolean isMet(final EntityPlayerMP who, final T what) {
		return this.test.test(who, what) && this.player.test(Situation.about(who, who));
	}
}
