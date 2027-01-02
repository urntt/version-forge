package com.urntt.version.mixin.client.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MobSounds;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: what {@code HurtSoundMixin} does, for a client whose server does not tell. */
@Mixin(EntityLivingBase.class)
public abstract class UntoldMobSoundMixin {
	@Unique
	private static final int version$HURT = 2;
	@Unique
	private static final int version$DEAD = 3;
	@Unique
	private boolean version$isHit;

	@Shadow
	protected abstract float getSoundVolume();

	@Shadow
	protected abstract float getSoundPitch();

	@Shadow
	public abstract float getHealth();

	@Inject(method = "handleStatusUpdate", at = @At("HEAD"))
	private void version$noteHit(final byte state, final CallbackInfo ci) {
		this.version$isHit |= state == version$HURT || state == version$DEAD;
	}

	/** The server first tells of the hit, then of the death. */
	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void version$soundHit(final CallbackInfo ci) {
		if (this.version$isHit) {
			this.version$isHit = false;
			String sound = MobSounds.hurt((Entity) (Object) this, this.getHealth() <= 0.0F);
			if (sound != null) {
				MoreSounds.play((Entity) (Object) this, sound, this.getSoundVolume(), this.getSoundPitch());
			}
		}
	}
}
