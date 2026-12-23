package com.urntt.version.mixin.combat;

import com.urntt.version.combat.AttackStrength;
import com.urntt.version.combat.KeptSpeed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts the ticks of each player's {@link AttackStrength} on the server, and remembers the {@link KeptSpeed} of a hit. */
@Mixin(EntityPlayerMP.class)
public abstract class ServerAttackStrengthMixin implements KeptSpeed.Holder {
	@Unique
	private Vec3 version$speedToSend;

	@Override
	public Vec3 version$speedToSend() {
		return this.version$speedToSend;
	}

	@Override
	public void version$setSpeedToSend(final Vec3 speed) {
		this.version$speedToSend = speed;
	}

	/** Once in each of the server's ticks. */
	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void version$charge(final CallbackInfo info) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		AttackStrength.of(player).tick(player);
	}

	/** The client tells of its movement at the end of each of its ticks, after everything else it did. */
	@Inject(method = "onUpdateEntity", at = @At("HEAD"))
	private void version$endClientTick(final CallbackInfo info) {
		AttackStrength.of((EntityPlayer) (Object) this).endAction();
	}
}
