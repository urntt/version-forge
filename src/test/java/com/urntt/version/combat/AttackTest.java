package com.urntt.version.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks which sounds belong together, as in 26.4.1's {@code Player.attack}. */
class AttackTest {
	@Test
	void aHitThatHurtsIsStrongUnlessItIsSomethingElse() {
		assertEquals(Attack.STRONG, Attack.of(false, false, false, true, true));
		assertEquals(Attack.CRITICAL, Attack.of(false, true, false, true, true));
		assertEquals(Attack.SWEEP, Attack.of(false, false, true, true, true));
	}

	@Test
	void aSprintingHitKnocksBackInAddition() {
		assertEquals(Attack.KNOCKBACK | Attack.STRONG, Attack.of(true, false, false, true, true));
		assertEquals(Attack.KNOCKBACK | Attack.CRITICAL, Attack.of(true, true, false, true, true));
		assertEquals(Attack.KNOCKBACK | Attack.NO_DAMAGE, Attack.of(true, true, false, false, true));
	}

	@Test
	void aHitWithoutDamageIsNothingElse() {
		assertEquals(Attack.NO_DAMAGE, Attack.of(false, true, true, false, true));
	}

	@Test
	void aHitBeforeTheAttackHasChargedIsWeak() {
		assertEquals(Attack.WEAK, Attack.of(false, false, false, true, false));
		// Sprinting only knocks back further with a charged attack.
		assertEquals(Attack.WEAK, Attack.of(true, false, false, true, false));
		assertEquals(Attack.NO_DAMAGE, Attack.of(true, false, false, false, false));
	}
}
