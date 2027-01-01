package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With {@link NewerGameRule#UNIVERSAL_ANGER}, no mob goes for the player who hurt it because of that alone ({@code HurtByTargetGoal}). */
@Mixin(EntityAIHurtByTarget.class)
public abstract class RevengeMixin extends EntityAITarget {
	private RevengeMixin(final EntityCreature mob) {
		super(mob, false);
	}

	@Inject(method = "shouldExecute", at = @At("HEAD"), cancellable = true)
	private void version$leaveToAnger(final CallbackInfoReturnable<Boolean> info) {
		if (this.taskOwner.getAITarget() instanceof EntityPlayer && NewerGameRule.UNIVERSAL_ANGER.isOn(this.taskOwner.worldObj)) {
			info.setReturnValue(false);
		}
	}
}
