package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.ArmPoses;
import com.urntt.version.client.hand.Hands;
import com.urntt.version.client.movement.SwimmingModel;
import com.urntt.version.feature.Features;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the arms of players who hold something in both hands, and then the limbs of swimming and crawling ones for
 * {@link Features#POSES}. The same goes for their armor.
 */
@Mixin(ModelBiped.class)
public abstract class PlayerModelMixin extends ModelBase {
	/** How far the left arm swings, instead of the right one. */
	@Unique
	private float version$leftSwing;

	@Inject(method = "setRotationAngles", at = @At("HEAD"))
	private void version$takeLeftSwing(final float limbSwing, final float limbSwingAmount, final float age, final float yaw,
			final float pitch, final float scale, final Entity entity, final CallbackInfo ci) {
		this.version$leftSwing = 0.0F;
		if (this.swingProgress > 0.0F && entity instanceof EntityPlayer && Hands.swingsLeft((EntityPlayer) entity)) {
			this.version$leftSwing = this.swingProgress;
			this.swingProgress = 0.0F;
		}
	}

	/** Before the outer layers of the model take over the angles. */
	@Inject(method = "setRotationAngles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;copyModelAngles("
			+ "Lnet/minecraft/client/model/ModelRenderer;Lnet/minecraft/client/model/ModelRenderer;)V"))
	private void version$pose(final float limbSwing, final float limbSwingAmount, final float age, final float yaw, final float pitch,
			final float scale, final Entity entity, final CallbackInfo ci) {
		if (!(entity instanceof EntityPlayer)) {
			return;
		}
		ModelBiped model = (ModelBiped) (Object) this;
		EntityPlayer player = (EntityPlayer) entity;
		ArmPoses.finish(model, player, this.version$leftSwing);
		// The age is that of the entity in this frame, or 0 for the arm of the first-person view, which never swims.
		if (age >= entity.ticksExisted) {
			SwimmingModel.pose(model, player, limbSwing, age - entity.ticksExisted, this.version$leftSwing > 0.0F);
		}
		if (this.version$leftSwing > 0.0F) {
			// The armor asks for it.
			this.swingProgress = this.version$leftSwing;
		}
	}
}
