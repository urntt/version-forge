package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: a wolf's collar that is dyed. */
@Mixin(EntityWolf.class)
public abstract class CollarSoundMixin {
	@Inject(method = "interact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/passive/EntityWolf;setCollarColor(Lnet/minecraft/item/EnumDyeColor;)V"))
	private void version$soundDyeing(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		Entity self = (Entity) (Object) this;
		MoreSounds.playBy(player, self.posX, self.posY, self.posZ, MoreSounds.DYE_USE, 1.0F, 1.0F);
	}
}
