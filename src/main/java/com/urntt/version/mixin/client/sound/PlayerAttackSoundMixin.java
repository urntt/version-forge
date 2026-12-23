package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#ATTACK_SOUNDS} on servers without the mod: the client runs the player's own hits too. */
@Mixin(EntityPlayer.class)
public abstract class PlayerAttackSoundMixin {
	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
	private void version$ownAttack(final Entity target, final CallbackInfo ci) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (player instanceof EntityPlayerSP) {
			ClientProxy.attackEffects().onOwnAttack(player, target);
		}
	}
}
