package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.ai.EntityAIBeg;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wolves also beg for what is in the {@link Offhand}. */
@Mixin(EntityAIBeg.class)
public abstract class BeggingHandMixin {
	@Shadow
	private boolean hasPlayerGotBoneInHand(final EntityPlayer player) {
		throw new AssertionError();
	}

	@Inject(method = "hasPlayerGotBoneInHand", at = @At("RETURN"), cancellable = true)
	private void version$lookAtOffhand(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && Offhand.get(player) != null && !Offhand.isActing(player)) {
			Offhand.act(player, () -> cir.setReturnValue(this.hasPlayerGotBoneInHand(player)));
		}
	}
}
