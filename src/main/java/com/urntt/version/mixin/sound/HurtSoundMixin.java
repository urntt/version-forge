package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MobSounds;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: mobs that are hurt or die silently in 1.8.9. */
@Mixin(EntityLivingBase.class)
public abstract class HurtSoundMixin {
	@Shadow
	protected abstract float getSoundVolume();

	@Shadow
	protected abstract float getSoundPitch();

	@Shadow
	public abstract float getHealth();

	/** Hits that only add to the last one have neither this nor a sound. */
	@Inject(method = "attackEntityFrom", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/World;setEntityState(Lnet/minecraft/entity/Entity;B)V"))
	private void version$soundHurt(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		String sound = MobSounds.hurt((Entity) (Object) this, this.getHealth() <= 0.0F);
		if (sound != null) {
			MoreSounds.play((Entity) (Object) this, sound, this.getSoundVolume(), this.getSoundPitch());
		}
	}
}
