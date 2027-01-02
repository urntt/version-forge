package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: a cow that is milked. */
@Mixin(EntityCow.class)
public abstract class MilkedCowSoundMixin {
	/** The first of both ways out is the one with the milk. */
	@Inject(method = "interact", at = @At(value = "RETURN", ordinal = 0))
	private void version$soundMilking(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.playBy(player, "entity.cow.milk");
	}
}
