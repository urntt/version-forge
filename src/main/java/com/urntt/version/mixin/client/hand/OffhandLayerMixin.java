package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.ArmPoses;
import com.urntt.version.client.hand.DrawnHand;
import com.urntt.version.client.hand.Hands;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the items of both hands seen from outside, one after the other, see {@link DrawnHand}. */
@Mixin(LayerHeldItem.class)
public abstract class OffhandLayerMixin {
	@Shadow
	@Final
	private RendererLivingEntity<?> livingEntityRenderer;

	@Shadow
	public abstract void doRenderLayer(EntityLivingBase holder, float limbSwing, float limbSwingAmount, float partialTicks, float age,
			float headYaw, float headPitch, float scale);

	@Inject(method = "doRenderLayer", at = @At("HEAD"))
	private void version$startHand(final EntityLivingBase holder, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float age, final float headYaw, final float headPitch, final float scale,
			final CallbackInfo ci) {
		if (!DrawnHand.isDrawing()) {
			DrawnHand.start(holder, false);
		}
		ArmPoses.startHand(this.version$model());
	}

	@Inject(method = "doRenderLayer", at = @At("RETURN"))
	private void version$drawNextHand(final EntityLivingBase holder, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float age, final float headYaw, final float headPitch, final float scale,
			final CallbackInfo ci) {
		ArmPoses.endHand(this.version$model());
		boolean wasOffhand = DrawnHand.isOffhand();
		DrawnHand.end();
		if (!wasOffhand && holder instanceof EntityPlayer && Hands.offhand((EntityPlayer) holder) != null) {
			DrawnHand.start(holder, true);
			this.doRenderLayer(holder, limbSwing, limbSwingAmount, partialTicks, age, headYaw, headPitch, scale);
		}
	}

	@Redirect(method = "doRenderLayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;getHeldItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getItem(final EntityLivingBase holder) {
		return DrawnHand.item(holder);
	}

	@Redirect(method = "doRenderLayer", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/entity/player/EntityPlayer;fishEntity:Lnet/minecraft/entity/projectile/EntityFishHook;"))
	private EntityFishHook version$getBobber(final EntityPlayer player) {
		return DrawnHand.bobber(player);
	}

	@Unique
	private ModelBiped version$model() {
		return (ModelBiped) this.livingEntityRenderer.getMainModel();
	}
}
