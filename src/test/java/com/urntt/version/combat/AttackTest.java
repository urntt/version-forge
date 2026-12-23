package com.urntt.version.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks which sounds belong together, as in 26.4.1's {@code Player.attack}. */
class AttackTest {
	@Test
	void aHitThatHurtsIsStrongUnlessItIsSomethingElse() {
		assertEquals(Attack.STRONG, Attack.of(false, false, false, true));
		assertEquals(Attack.CRITICAL, Attack.of(false, true, false, true));
		assertEquals(Attack.SWEEP, Attack.of(false, false, true, true));
	}

	@Test
	void aSprintingHitKnocksBackInAddition() {
		assertEquals(Attack.KNOCKBACK | Attack.STRONG, Attack.of(true, false, false, true));
		assertEquals(Attack.KNOCKBACK | Attack.CRITICAL, Attack.of(true, true, false, true));
		assertEquals(Attack.KNOCKBACK | Attack.NO_DAMAGE, Attack.of(true, true, false, false));
	}

	@Test
	void aHitWithoutDamageIsNothingElse() {
		assertEquals(Attack.NO_DAMAGE, Attack.of(false, true, true, false));
	}
}
