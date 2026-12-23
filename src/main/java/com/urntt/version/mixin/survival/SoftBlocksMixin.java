package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.MoveStart;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.survival.BedBounce;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockHay;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SOFT_LANDING} and {@link BedBounce}. Beds and hay do in 1.8.9 what every block does. */
@Mixin(Block.class)
public abstract class SoftBlocksMixin {
	/** 26.4.1: {@code BedBlock}'s {@code fallDistanceReduction}. */
	@ModifyArg(method = "onFallenUpon", index = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;fall(FF)V"))
	private float version$fallOntoBed(final float distance) {
		return (Object) this instanceof BlockBed && VersionRules.here(Features.SOFT_LANDING) == GameVersion.V26_4_1 ? distance * 0.5F : distance;
	}

	/** 26.4.1: {@code HayBlock.fallOn}. */
	@ModifyArg(method = "onFallenUpon", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;fall(FF)V"))
	private float version$fallOntoHay(final float multiplier) {
		return (Object) this instanceof BlockHay && VersionRules.here(Features.SOFT_LANDING) == GameVersion.V26_4_1 ? 0.2F : multiplier;
	}

	@Inject(method = "onLanded", cancellable = true, at = @At("HEAD"))
	private void version$bounce(final World world, final Entity entity, final CallbackInfo info) {
		if ((Object) this instanceof BlockBed && BedBounce.bounce(entity, entity.posY - ((MoveStart) entity).version$startOfMoveY())) {
			info.cancel();
		}
	}
}
