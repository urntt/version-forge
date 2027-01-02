package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityWitch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: witches that drink and throw potions. */
@Mixin(EntityWitch.class)
public abstract class WitchSoundMixin {
	@Inject(method = "onLivingUpdate", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/entity/monster/EntityWitch;setAggressive(Z)V"))
	private void version$soundDrinking(final CallbackInfo ci) {
		this.version$sound("drink");
	}

	@Inject(method = "attackEntityWithRangedAttack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
	private void version$soundThrowing(final EntityLivingBase target, final float strength, final CallbackInfo ci) {
		this.version$sound("throw");
	}

	@Unique
	private void version$sound(final String what) {
		Entity self = (Entity) (Object) this;
		MoreSounds.play(self, "entity.witch." + what, 1.0F, 0.8F + self.worldObj.rand.nextFloat() * 0.4F);
	}
}
