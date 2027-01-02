package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityHanging;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: what {@link BrokenHangingSoundMixin} does, for a client whose server does not tell. */
@Mixin(EntityHanging.class)
public abstract class HitHangingSoundMixin {
	/** The second way out is the one on which it breaks. */
	@Inject(method = "attackEntityFrom", at = @At(value = "RETURN", ordinal = 1))
	private void version$soundEnd(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		EntityHanging self = (EntityHanging) (Object) this;
		if (self.worldObj.isRemote && !self.isDead) {
			MoreSounds.play(self, MoreSounds.hanging(self, false));
		}
	}
}
