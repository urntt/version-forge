package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

/**
 * How far a player's attack has charged since the last one, which 26.4.1 counts for {@link Features#ATTACK_COOLDOWN} and
 * {@link Features#HAND_DIP} ({@code Player.attackStrengthTicker} and {@code itemSwapTicker}). Each player has one on
 * either side.
 */
public final class AttackStrength {
	/** Above this, an attack counts as one of full strength. */
	private static final float FULL = 0.9F;
	/** An attack counts the tick it happens in by half. */
	private static final float ATTACK_PART = 0.5F;
	private static final float LEAST_DAMAGE = 0.2F;

	/** What the mod keeps for each player. */
	public interface Holder {
		AttackStrength version$attackStrength();
	}

	private int attackTicks;
	/** The strength of the last attack. */
	private float lastAttack = 1.0F;
	private int swapTicks;
	/** The player swung their arm and has not done anything else since, so that it may be the swing of an attack. */
	private boolean swung;
	private Item heldItem;
	private int heldMetadata;

	/** The one of {@code player}. */
	public static AttackStrength of(final EntityPlayer player) {
		return ((Holder) player).version$attackStrength();
	}

	/** Whether {@code player}'s attacks need to charge. A mod's machines, which use a player who does nothing else, need not. */
	public static boolean counts(final EntityPlayer player) {
		return VersionRules.version(Features.ATTACK_COOLDOWN, player) == GameVersion.V26_4_1 && !(player instanceof FakePlayer)
				&& !(player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler == null);
	}

	/** Whether an attack with {@code strength} may be critical, sweep, or knock back further. */
	public static boolean isFull(final float strength) {
		return strength > FULL;
	}

	/** By how much {@code strength} multiplies the damage of the player and their weapon, but not of its enchantments. */
	public static float damageScale(final float strength) {
		return LEAST_DAMAGE + strength * strength * (1.0F - LEAST_DAMAGE);
	}

	/** The attack charges again from here on. Answers with the strength that {@code player}'s attack has, from 0 to 1. */
	public float attack(final EntityPlayer player) {
		this.lastAttack = counts(player) ? this.scale(player, ATTACK_PART) : 1.0F;
		this.attackTicks = 0;
		this.swung = false;
		return this.lastAttack;
	}

	/** The strength of the last attack, or of the one that is happening. */
	public float lastAttack() {
		return this.lastAttack;
	}

	/** At the end of each of the player's ticks, after their attacks. */
	public void tick(final EntityPlayer player) {
		this.endAction();
		this.attackTicks++;
		this.swapTicks++;
		ItemStack held = player.getHeldItem();
		Item item = held == null ? null : held.getItem();
		int metadata = held != null && held.getHasSubtypes() ? held.getMetadata() : 0;
		if (item != this.heldItem || metadata != this.heldMetadata) {
			this.heldItem = item;
			this.heldMetadata = metadata;
			this.reset();
		}
	}

	/** After an attack, a miss, dropping an item, and when mining stops. */
	public void reset() {
		this.attackTicks = 0;
		this.swapTicks = 0;
		this.swung = false;
	}

	/**
	 * On the server, when the player's client tells of a swing. It starts over, too, but 1.8.9's clients tell of an
	 * attack's swing before the attack, which still has to count what came before.
	 */
	public void swing() {
		this.endAction();
		this.swung = true;
	}

	/** On the server, when a swing turns out not to belong to an attack. */
	public void endAction() {
		if (this.swung) {
			this.reset();
		}
	}

	/** The strength with {@code part} of a tick more, from 0 to 1. */
	public float scale(final EntityPlayer player, final float part) {
		return scale(player, this.attackTicks, part);
	}

	/** As {@link #scale}, but only for {@link Features#HAND_DIP}. */
	public float swapScale(final EntityPlayer player, final float part) {
		return scale(player, this.swapTicks, part);
	}

	private static float scale(final EntityPlayer player, final int ticks, final float part) {
		return (float) Math.min((ticks + part) / AttackSpeeds.fullStrengthTicks(player), 1.0);
	}
}
