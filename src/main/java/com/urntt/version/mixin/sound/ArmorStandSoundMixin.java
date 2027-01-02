package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.DamageSource;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: armor stands that are hit or broken ({@code ArmorStand}). */
@Mixin(EntityArmorStand.class)
public abstract class ArmorStandSoundMixin {
	@Inject(method = "attackEntityFrom", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/item/EntityArmorStand;punchCooldown:J",
			opcode = Opcodes.PUTFIELD))
	private void version$soundHit(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		this.version$sound("hit", 0.3F);
	}

	/** In creative mode, it drops nothing. */
	@Inject(method = "attackEntityFrom", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/entity/item/EntityArmorStand;playParticles()V"))
	private void version$soundCreativeEnd(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		this.version$soundEnd(null);
	}

	@Inject(method = "dropContents", at = @At("HEAD"))
	private void version$soundEnd(final CallbackInfo ci) {
		this.version$sound("break", 1.0F);
	}

	/** 1.8.9 makes every armor stand silent. */
	@Unique
	private void version$sound(final String what, final float volume) {
		Entity self = (Entity) (Object) this;
		MoreSounds.play(self.worldObj, self.posX, self.posY, self.posZ, "entity.armor_stand." + what, volume, 1.0F);
	}
}
