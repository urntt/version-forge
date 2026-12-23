package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Like {@link DrawnParticlesMixin}, for entities. */
@Mixin(RenderManager.class)
public abstract class DrawnEntitiesMixin {
	@ModifyVariable(method = "renderEntityStatic", argsOnly = true, ordinal = 0, at = @At("HEAD"))
	private float version$stay(final float partialTicks, final Entity entity) {
		return Ticks.isFrozen(entity) ? 1.0F : partialTicks;
	}
}
