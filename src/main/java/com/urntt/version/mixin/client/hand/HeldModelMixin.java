package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.ArmPoses;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Which arms of a player's model hold something, see {@link ArmPoses}. */
@Mixin(RenderPlayer.class)
public abstract class HeldModelMixin {
	@Shadow
	public abstract ModelPlayer getMainModel();

	@Inject(method = "setModelVisibilities", at = @At("RETURN"))
	private void version$hold(final AbstractClientPlayer player, final CallbackInfo info) {
		ArmPoses.hold(this.getMainModel(), player);
	}
}
