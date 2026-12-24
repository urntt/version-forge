package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIControlledByPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Steering a pig wears down the stick in the {@link Offhand} if there is none in the main hand. */
@Mixin(EntityAIControlledByPlayer.class)
public abstract class SteeringHandMixin {
	@Shadow
	@Final
	private EntityLiving thisEntity;
	@Unique
	private EntityPlayer version$rider;

	@Inject(method = "updateTask", at = @At("HEAD"))
	private void version$startWithOffhand(final CallbackInfo info) {
		EntityPlayer rider = (EntityPlayer) this.thisEntity.riddenByEntity;
		if (Offhand.held(rider, Items.carrot_on_a_stick) != rider.getHeldItem() && Offhand.start(rider)) {
			this.version$rider = rider;
		}
	}

	@Inject(method = "updateTask", at = @At("RETURN"))
	private void version$endWithOffhand(final CallbackInfo info) {
		if (this.version$rider != null) {
			Offhand.end(this.version$rider);
			this.version$rider = null;
		}
	}
}
