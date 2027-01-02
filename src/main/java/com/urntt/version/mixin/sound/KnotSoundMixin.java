package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: the knot of leads at a fence ({@code LeashFenceKnotEntity}). */
@Mixin(EntityLeashKnot.class)
public abstract class KnotSoundMixin {
	@Unique
	private boolean version$isTied;

	@Inject(method = "interactFirst", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLiving;setLeashedToEntity(Lnet/minecraft/entity/Entity;Z)V"))
	private void version$noteTying(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		this.version$isTied = true;
	}

	/** Several mobs make one sound. */
	@Inject(method = "interactFirst", at = @At("RETURN"))
	private void version$soundTying(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$isTied) {
			this.version$isTied = false;
			MoreSounds.play((Entity) (Object) this, MoreSounds.LEAD_TIED);
		}
	}

	@Inject(method = "interactFirst", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLeashKnot;setDead()V"))
	private void version$soundUntying(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, MoreSounds.LEAD_UNTIED);
	}
}
