package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Like {@link DrawnParticlesMixin}, for entities. */
@Mixin(RenderManager.class)
public abstract class DrawnEntitiesMixin {
	@ModifyArg(method = "renderEntitySimple", index = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/RenderManager;renderEntityStatic(Lnet/minecraft/entity/Entity;FZ)Z"))
	private float version$stay(final Entity entity, final float partialTicks, final boolean hidesBox) {
		return Ticks.drawnPart(entity, partialTicks);
	}
}
