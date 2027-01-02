package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: an ender pearl that takes its thrower along. */
@Mixin(EntityEnderPearl.class)
public abstract class EnderPearlSoundMixin {
	@Inject(method = "onImpact", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;setPositionAndUpdate(DDD)V"))
	private void version$soundTeleport(final MovingObjectPosition hit, final CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		MoreSounds.play(self.worldObj, self.posX, self.posY, self.posZ, "entity.player.teleport", 1.0F, 1.0F);
	}
}
