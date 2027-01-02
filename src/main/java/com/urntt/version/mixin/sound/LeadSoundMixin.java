package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: leads that players put on a mob and take off again ({@code Entity.interact}). */
@Mixin(EntityLiving.class)
public abstract class LeadSoundMixin {
	@Inject(method = "interactFirst", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLiving;clearLeashed(ZZ)V"))
	private void version$soundUntying(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, MoreSounds.LEAD_UNTIED);
	}

	@Inject(method = "interactFirst", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLiving;setLeashedToEntity(Lnet/minecraft/entity/Entity;Z)V"))
	private void version$soundTying(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, MoreSounds.LEAD_TIED);
	}
}
