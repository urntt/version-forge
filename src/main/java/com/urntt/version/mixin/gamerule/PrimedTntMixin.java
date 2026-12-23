package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link NewerGameRule#TNT_EXPLODES}: while it is off, TNT that was lit before disappears when its fuse runs out. */
@Mixin(EntityTNTPrimed.class)
public abstract class PrimedTntMixin {
	@Inject(method = "explode", at = @At("HEAD"), cancellable = true)
	private void version$fizzle(final CallbackInfo ci) {
		if (!NewerGameRule.TNT_EXPLODES.isOn(((Entity) (Object) this).worldObj)) {
			ci.cancel();
		}
	}
}
