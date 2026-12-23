package com.urntt.version.mixin.combat;

import com.urntt.version.combat.Attack;
import com.urntt.version.combat.SweepAttack;
import com.urntt.version.feature.Features;
import com.urntt.version.network.AttackPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What the server does at a player's hit: {@link Features#SWEEP}, and telling the clients with the mod what the hit was,
 * for {@link Features#ATTACK_SOUNDS} and the sweep's particle.
 */
@Mixin(EntityPlayer.class)
public abstract class PlayerAttackMixin {
	private static final String HURT = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z";
	/** Only called once the target took damage, and before anything else about the target changes. */
	private static final String AFTER_HURT = "Lnet/minecraft/entity/player/EntityPlayer;setLastAttacker(Lnet/minecraft/entity/Entity;)V";

	/** What the player's hit is, from before it hurts the target until the end of the attack; otherwise 0. */
	@Unique
	private int version$attack;

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE", target = HURT))
	private void version$beforeHurt(final Entity target, final CallbackInfo ci) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (player instanceof EntityPlayerMP) {
			this.version$attack = Attack.of(player.isSprinting(), Attack.isCritical(player, target),
					SweepAttack.applies((EntityPlayerMP) player), true);
		}
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE", target = AFTER_HURT))
	private void version$afterHurt(final Entity target, final CallbackInfo ci) {
		if (this.version$attack == 0) {
			return;
		}
		EntityPlayer player = (EntityPlayer) (Object) this;
		int attack = this.version$attack;
		this.version$attack = 0;
		if ((attack & Attack.SWEEP) != 0) {
			SweepAttack.sweep(player, target);
		}
		VersionNetworking.sendAttack((EntityPlayerMP) player, new AttackPayload(attack, player));
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
	private void version$noDamage(final Entity target, final CallbackInfo ci) {
		if (this.version$attack != 0) {
			int attack = this.version$attack & Attack.KNOCKBACK | Attack.NO_DAMAGE;
			this.version$attack = 0;
			EntityPlayerMP player = (EntityPlayerMP) (Object) this;
			VersionNetworking.sendAttack(player, new AttackPayload(attack, player));
		}
	}
}
