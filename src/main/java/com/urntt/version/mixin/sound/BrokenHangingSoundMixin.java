package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: paintings and item frames that come off, and leads that are taken off a fence. */
@Mixin({EntityItemFrame.class, EntityPainting.class, EntityLeashKnot.class})
public abstract class BrokenHangingSoundMixin {
	@Inject(method = "onBroken", at = @At("HEAD"))
	private void version$soundEnd(final Entity cause, final CallbackInfo ci) {
		EntityHanging self = (EntityHanging) (Object) this;
		if (!(self instanceof EntityPainting) || self.worldObj.getGameRules().getBoolean("doEntityDrops")) {
			MoreSounds.play(self, MoreSounds.hanging(self, false));
		}
	}
}
