package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MobSounds;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: what mobs sound like from time to time that are silent in 1.8.9. */
@Mixin(EntityLiving.class)
public abstract class LivingSoundMixin extends EntityLivingBase {
	private LivingSoundMixin(final World world) {
		super(world);
	}

	@Inject(method = "playLivingSound", at = @At("HEAD"))
	private void version$soundLiving(final CallbackInfo ci) {
		String sound = MobSounds.ambient(this);
		if (sound != null) {
			MoreSounds.play(this, sound, this.getSoundVolume(), this.getSoundPitch());
		}
	}
}
