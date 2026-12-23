package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.movement.ClosestSpace;
import com.urntt.version.client.movement.RenderedPlayer;
import com.urntt.version.feature.Features;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What else the local player does differently in the poses of {@link Features#SNEAK_BOX} and {@link Features#POSES}. */
@Mixin(EntityPlayerSP.class)
public abstract class PosedLocalPlayerMixin {
	private static final float STANDING_HEIGHT = 1.8F;

	@Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true)
	private void version$pushOutWithOwnHeight(final double x, final double y, final double z, final CallbackInfoReturnable<Boolean> cir) {
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		if (self.height < STANDING_HEIGHT && !self.noClip) {
			ClosestSpace.push(self, x, z);
			cir.setReturnValue(false);
		}
	}

	/** Pressing jump twice starts to fly, but not while swimming: each press then counts as the first one. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityPlayerSP;flyToggleTimer:I",
			opcode = Opcodes.GETFIELD, ordinal = 0))
	private int version$onlySwim(final EntityPlayerSP self) {
		return ((PosedPlayer) self).version$isSwimming() ? 0 : ((FlyToggleAccessor) self).version$getFlyToggleTimer();
	}

	@Inject(method = "isSneaking", at = @At("RETURN"), cancellable = true)
	private void version$lookSneaking(final CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(RenderedPlayer.looksSneaking((EntityPlayerSP) (Object) this, cir.getReturnValueZ()));
	}
}
