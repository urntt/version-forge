package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: a mooshroom that gives stew. */
@Mixin(EntityMooshroom.class)
public abstract class MilkedMooshroomSoundMixin {
	/** With one bowl. */
	@Inject(method = "interact", at = @At(value = "RETURN", ordinal = 0))
	private void version$soundStew(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, "entity.mooshroom.milk");
	}

	/** With one of several bowls. */
	@Inject(method = "interact", at = @At(value = "RETURN", ordinal = 1))
	private void version$soundStewOfMany(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, "entity.mooshroom.milk");
	}
}
