package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Applies {@link NewerOption#HIDE_SKY_FLASHES}: the sky and the light do not hear of a lightning bolt, which still shows. */
@Mixin(World.class)
public abstract class SkyFlashMixin {
	@Shadow
	@Final
	public boolean isRemote;

	@ModifyVariable(method = "setLastLightningBolt", at = @At("HEAD"), argsOnly = true)
	private int version$hideFlash(final int ticks) {
		return this.isRemote && NewerOption.HIDE_SKY_FLASHES.isOn() ? 0 : ticks;
	}
}
