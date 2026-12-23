package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.movement.SwimmingModel;
import com.urntt.version.feature.Features;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the limbs of swimming and crawling players, and of their armor, for {@link Features#POSES}. */
@Mixin(ModelBiped.class)
public abstract class SwimmingModelMixin {
	/** Before the outer layers of the model take over the angles. */
	@Inject(method = "setRotationAngles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;copyModelAngles("
			+ "Lnet/minecraft/client/model/ModelRenderer;Lnet/minecraft/client/model/ModelRenderer;)V"))
	private void version$swim(final float limbSwing, final float limbSwingAmount, final float age, final float yaw, final float pitch,
			final float scale, final Entity entity, final CallbackInfo ci) {
		// The age is that of the entity in this frame, or 0 for the arm of the first-person view, which never swims.
		if (entity instanceof EntityPlayer && age >= entity.ticksExisted) {
			SwimmingModel.pose((ModelBiped) (Object) this, (EntityPlayer) entity, limbSwing, age - entity.ticksExisted);
		}
	}
}
