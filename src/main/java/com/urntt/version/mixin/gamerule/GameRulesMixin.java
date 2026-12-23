package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the {@link NewerGameRule}s to every world, before a saved world's values are read. */
@Mixin(GameRules.class)
public abstract class GameRulesMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$addNewerRules(final CallbackInfo ci) {
		NewerGameRule.addTo((GameRules) (Object) this);
	}
}
