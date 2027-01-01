package com.urntt.version.mixin.client.sky;

import com.urntt.version.client.sky.CloudHeight;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The game draws clouds before the blocks for those below them, and after everything else for those above, see {@link CloudHeight}. */
@Mixin(EntityRenderer.class)
public abstract class CloudOrderMixin {
	@ModifyConstant(method = "renderWorldPass", constant = @Constant(doubleValue = CloudHeight.OLDER))
	private double version$height(final double vanilla) {
		return CloudHeight.of((float) vanilla);
	}
}
