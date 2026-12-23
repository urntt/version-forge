package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Like {@link DrawnParticlesMixin}, for block entities. */
@Mixin(TileEntityRendererDispatcher.class)
public abstract class DrawnBlockEntitiesMixin {
	@ModifyVariable(method = "renderTileEntity", argsOnly = true, ordinal = 0, at = @At("HEAD"))
	private float version$stay(final float partialTicks) {
		return Ticks.client().runs() ? partialTicks : 1.0F;
	}
}
