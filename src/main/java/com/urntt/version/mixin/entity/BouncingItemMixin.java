package com.urntt.version.mixin.entity;

import com.urntt.version.entity.Bouncing;
import net.minecraft.entity.item.EntityItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dropped items turn their vertical speed around on the ground, even one that a block has just given them. 26.4.1's do not then. */
@Mixin(EntityItem.class)
public abstract class BouncingItemMixin {
	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void version$forgetBounce(final CallbackInfo ci) {
		((Bouncing) this).version$takeKeptBounce();
	}

	@ModifyConstant(method = "onUpdate", constant = @Constant(doubleValue = -0.5))
	private double version$keepBounce(final double vanilla) {
		return ((Bouncing) this).version$takeKeptBounce() ? 1.0 : vanilla;
	}
}
