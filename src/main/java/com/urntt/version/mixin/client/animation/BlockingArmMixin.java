package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.HeldItems;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The arm that blocks with a sword, seen from outside, see {@link HeldItems}. */
@Mixin(ModelBiped.class)
public abstract class BlockingArmMixin {
	@Shadow
	public ModelRenderer bipedHead;
	@Shadow
	public ModelRenderer bipedRightArm;

	/** The turn is set right after the raise, and is the only number that no other arm has. */
	@ModifyConstant(method = "setRotationAngles", constant = @Constant(floatValue = (float) (-Math.PI / 6.0)))
	private float version$followHead(final float vanilla) {
		this.bipedRightArm.rotateAngleX += HeldItems.blockingRaise(this.bipedHead.rotateAngleX);
		return HeldItems.blockingTurn(vanilla, this.bipedHead.rotateAngleY);
	}
}
