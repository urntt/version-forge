package com.urntt.version.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.combat.Attack;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.AttackPayload;
import com.urntt.version.network.HeartsPayload;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/**
 * What players' hits sound and look like in 26.4.1: {@link Features#ATTACK_SOUNDS}, and the particle of {@link
 * Features#SWEEP}. A server with the mod tells what every hit nearby was. On a server without it, the client works out
 * the player's own hits, and those of others stay silent.
 */
public final class AttackEffects {
	/** Half of a player's height, where the sweep's particle is. */
	private static final double MIDDLE = 0.9;
	private static final double HEARTS_SPREAD = 0.1;
	private static final double HEARTS_SPEED = 0.2;
	private static final int MOST_HEARTS = 512;

	/** Whether the server tells what hits are, so that the client does not play the player's own twice. */
	private boolean reported;

	/** Forgets the server. */
	public void reset() {
		this.reported = false;
	}

	/** The server told about a hit, or with a payload without a hit that it will tell. */
	public void onReported(final AttackPayload payload) {
		this.reported = true;
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld == null) {
			return;
		}
		play(payload.attack(), payload.x(), payload.y(), payload.z());
		if ((payload.attack() & Attack.SWEEP) != 0) {
			double sin = MathHelper.sin(payload.yaw() * (float) Math.PI / 180.0F);
			double cos = MathHelper.cos(payload.yaw() * (float) Math.PI / 180.0F);
			minecraft.effectRenderer.addEffect(new SweepParticle(minecraft.theWorld, payload.x() - sin, payload.y() + MIDDLE,
					payload.z() + cos));
		}
	}

	/** The server told that a player's hit hurt someone. */
	public static void onHearts(final HeartsPayload hearts) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld == null || VersionRules.client(Features.DAMAGE_HEARTS) != GameVersion.V26_4_1) {
			return;
		}
		Random random = minecraft.theWorld.rand;
		// Nobody has more health than this, whatever a server tells.
		for (int i = 0; i < Math.min(hearts.count, MOST_HEARTS); i++) {
			minecraft.effectRenderer.addEffect(new HeartParticle(minecraft.theWorld, hearts.x + random.nextGaussian() * HEARTS_SPREAD, hearts.y,
					hearts.z + random.nextGaussian() * HEARTS_SPREAD, random.nextGaussian() * HEARTS_SPEED, random.nextGaussian() * HEARTS_SPEED));
		}
	}

	/** {@code player}, who plays this game, hits {@code target}. */
	public void onOwnAttack(final EntityPlayer player, final Entity target) {
		if (!this.reported) {
			float strength = AttackStrength.of(player).lastAttack();
			play(Attack.of(player.isSprinting(), Attack.isCritical(player, target, strength), false, canBeHurt(target),
					AttackStrength.isFull(strength)), player.posX, player.posY, player.posZ);
		}
	}

	/**
	 * Whether the server probably lets {@code target} take damage: not when it is dying or was hurt within the last 10
	 * ticks. The server lets a hit through then that is harder than the last one, which the client does not know.
	 */
	private static boolean canBeHurt(final Entity target) {
		return !(target instanceof EntityLivingBase) || target.isEntityAlive()
				&& target.hurtResistantTime <= ((EntityLivingBase) target).maxHurtResistantTime / 2;
	}

	private static void play(final int attack, final double x, final double y, final double z) {
		if (VersionRules.client(Features.ATTACK_SOUNDS) != GameVersion.V26_4_1) {
			return;
		}
		playIf(attack, Attack.KNOCKBACK, NewerSounds.ATTACK_KNOCKBACK, x, y, z);
		playIf(attack, Attack.SWEEP, NewerSounds.ATTACK_SWEEP, x, y, z);
		playIf(attack, Attack.CRITICAL, NewerSounds.ATTACK_CRITICAL, x, y, z);
		playIf(attack, Attack.STRONG, NewerSounds.ATTACK_STRONG, x, y, z);
		playIf(attack, Attack.WEAK, NewerSounds.ATTACK_WEAK, x, y, z);
		playIf(attack, Attack.NO_DAMAGE, NewerSounds.ATTACK_NO_DAMAGE, x, y, z);
	}

	private static void playIf(final int attack, final int kind, final String sound, final double x, final double y,
			final double z) {
		if ((attack & kind) != 0) {
			NewerSounds.play(sound, x, y, z, 1.0F, 1.0F);
		}
	}
}
