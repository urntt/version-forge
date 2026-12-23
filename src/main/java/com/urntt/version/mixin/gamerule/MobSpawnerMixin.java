package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link NewerGameRule#SPAWNER_BLOCKS_ENABLED}: while it is off, monster spawners stand still. */
@Mixin(MobSpawnerBaseLogic.class)
public abstract class MobSpawnerMixin {
	@Inject(method = "isActivated", at = @At("HEAD"), cancellable = true)
	private void version$deactivate(final CallbackInfoReturnable<Boolean> cir) {
		if (!NewerGameRule.SPAWNER_BLOCKS_ENABLED.isOn(((MobSpawnerBaseLogic) (Object) this).getSpawnerWorld())) {
			cir.setReturnValue(false);
		}
	}
}
