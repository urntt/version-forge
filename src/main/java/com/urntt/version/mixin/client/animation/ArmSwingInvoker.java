package com.urntt.version.mixin.client.animation;

import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How many ticks an arm swing takes, which effects change. */
@Mixin(EntityLivingBase.class)
public interface ArmSwingInvoker {
	@Invoker("getArmSwingAnimationEnd")
	int version$getSwingDuration();
}
