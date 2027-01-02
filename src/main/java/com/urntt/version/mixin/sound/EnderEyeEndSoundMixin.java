package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderEye;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: a thrown eye of ender that falls or breaks. */
@Mixin(EntityEnderEye.class)
public abstract class EnderEyeEndSoundMixin {
	@Inject(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityEnderEye;setDead()V"))
	private void version$soundEnd(final CallbackInfo ci) {
		MoreSounds.play((Entity) (Object) this, "entity.ender_eye.death");
	}
}
