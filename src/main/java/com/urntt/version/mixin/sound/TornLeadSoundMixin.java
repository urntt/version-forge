package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: a lead that tears because the mob is too far away ({@code Leashable.tickLeash}). */
@Mixin(EntityCreature.class)
public abstract class TornLeadSoundMixin {
	@Inject(method = "updateLeashedState", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityCreature;clearLeashed(ZZ)V"))
	private void version$soundTearing(final CallbackInfo ci) {
		Entity holder = ((EntityLiving) (Object) this).getLeashedToEntity();
		MoreSounds.play(holder.worldObj, holder.posX, holder.posY, holder.posZ, "item.lead.break", 1.0F, 1.0F);
	}
}
