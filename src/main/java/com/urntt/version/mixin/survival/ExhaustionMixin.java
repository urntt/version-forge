package com.urntt.version.mixin.survival;

import com.urntt.version.feature.Features;
import com.urntt.version.survival.Exhaustion;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#EXHAUSTION} of moving and of being hurt. Sprinting costs the same in both versions. */
@Mixin(EntityPlayer.class)
public abstract class ExhaustionMixin {
	private static final String EXHAUST = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V";

	@ModifyArg(method = "jump", at = @At(value = "INVOKE", target = EXHAUST))
	private float version$jump(final float vanilla) {
		return Exhaustion.of((EntityPlayer) (Object) this, vanilla, Exhaustion.JUMP);
	}

	@ModifyArg(method = "addMovementStat", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 0))
	private float version$dive(final float vanilla) {
		return Exhaustion.of((EntityPlayer) (Object) this, vanilla, Exhaustion.SWIM);
	}

	@ModifyArg(method = "addMovementStat", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 1))
	private float version$swim(final float vanilla) {
		return Exhaustion.of((EntityPlayer) (Object) this, vanilla, Exhaustion.SWIM);
	}

	@ModifyArg(method = "addMovementStat", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 3))
	private float version$walk(final float vanilla) {
		return Exhaustion.of((EntityPlayer) (Object) this, vanilla, Exhaustion.WALK);
	}

	@ModifyArg(method = "damageEntity", at = @At(value = "INVOKE", target = EXHAUST))
	private float version$beHurt(final float vanilla) {
		return Exhaustion.of((EntityPlayer) (Object) this, vanilla, Exhaustion.DAMAGE);
	}
}
