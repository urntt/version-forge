package com.urntt.version.mixin.survival;

import com.urntt.version.survival.MonsterLight;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link MonsterLight} for all monsters that want the dark, also those from spawners. Blazes and the like override this. */
@Mixin(EntityMob.class)
public abstract class MonsterLightMixin {
	@Inject(method = "isValidLightLevel", cancellable = true, at = @At("HEAD"))
	private void version$checkBlockLight(final CallbackInfoReturnable<Boolean> info) {
		EntityMob self = (EntityMob) (Object) this;
		if (MonsterLight.forbids(self.worldObj, new BlockPos(self.posX, self.getEntityBoundingBox().minY, self.posZ))) {
			info.setReturnValue(false);
		}
	}
}
