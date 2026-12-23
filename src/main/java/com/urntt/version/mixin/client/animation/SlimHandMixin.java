package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.HeldItems;
import net.minecraft.client.model.ModelPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** How far slim arms move the hand out, see {@link HeldItems}. */
@Mixin(ModelPlayer.class)
public abstract class SlimHandMixin {
	@ModifyConstant(method = "postRenderArm", constant = @Constant(floatValue = 1.0F))
	private float version$offset(final float vanilla) {
		return HeldItems.slimHandOffset(vanilla);
	}
}
