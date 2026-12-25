package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.DrawnHand;
import com.urntt.version.client.hand.DrawnHand.HeldMap;
import com.urntt.version.client.hand.Hands;
import com.urntt.version.client.hand.OneHandedMap;
import com.urntt.version.hand.Offhand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Both hands in first person, one after the other, see {@link DrawnHand}. What the game remembers of the hand it draws is
 * exchanged with the same about the other one.
 */
@Mixin(ItemRenderer.class)
public abstract class OffhandViewMixin {
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	private ItemStack itemToRender;
	@Shadow
	private float equippedProgress;
	@Shadow
	private float prevEquippedProgress;
	@Shadow
	private int equippedItemSlot;
	@Unique
	private ItemStack version$otherItem;
	@Unique
	private float version$otherProgress;
	@Unique
	private float version$otherPreviousProgress;
	@Unique
	private int version$otherSlot = -1;

	@Shadow
	public abstract void updateEquippedItem();

	@Shadow
	public abstract void renderItemInFirstPerson(float partialTicks);

	@Shadow
	private void renderPlayerArm(final AbstractClientPlayer player, final float lowered, final float swing) {
		throw new AssertionError();
	}

	@Shadow
	private void renderItemMap(final AbstractClientPlayer player, final float pitch, final float lowered, final float swing) {
		throw new AssertionError();
	}

	@Unique
	private void version$exchangeHands() {
		ItemStack item = this.itemToRender;
		float progress = this.equippedProgress;
		float previousProgress = this.prevEquippedProgress;
		int slot = this.equippedItemSlot;
		this.itemToRender = this.version$otherItem;
		this.equippedProgress = this.version$otherProgress;
		this.prevEquippedProgress = this.version$otherPreviousProgress;
		this.equippedItemSlot = this.version$otherSlot;
		this.version$otherItem = item;
		this.version$otherProgress = progress;
		this.version$otherPreviousProgress = previousProgress;
		this.version$otherSlot = slot;
	}

	@Inject(method = "updateEquippedItem", at = @At("RETURN"))
	private void version$updateOffhand(final CallbackInfo info) {
		EntityPlayer player = this.mc.thePlayer;
		if (!Offhand.isActing(player)) {
			version$exchangeHands();
			Offhand.act(player, this::updateEquippedItem);
			version$exchangeHands();
		}
	}

	/** Called after the item in a hand did something. */
	@Inject(method = {"resetEquippedProgress", "resetEquippedProgress2"}, at = @At("HEAD"), cancellable = true)
	private void version$lowerOffhand(final CallbackInfo info) {
		if (Offhand.isActing(this.mc.thePlayer)) {
			this.version$otherProgress = 0.0F;
			info.cancel();
		}
	}

	@Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
	private void version$startHand(final float partialTicks, final CallbackInfo info) {
		if (!DrawnHand.isDrawing()) {
			DrawnHand.start(this.mc.thePlayer, false);
			if (!Hands.isInView(this.mc.thePlayer, false)) {
				DrawnHand.end();
				version$drawOffhand(partialTicks);
				info.cancel();
				return;
			}
		}
		DrawnHand.hold(!version$isMap() ? HeldMap.NONE
				: DrawnHand.isOffhand() || this.version$otherItem != null ? HeldMap.IN_ONE_HAND : HeldMap.IN_BOTH_HANDS);
		GlStateManager.pushMatrix();
	}

	@Inject(method = "renderItemInFirstPerson", at = @At("RETURN"))
	private void version$drawNextHand(final float partialTicks, final CallbackInfo info) {
		GlStateManager.popMatrix();
		boolean wasOffhand = DrawnHand.isOffhand();
		DrawnHand.end();
		if (!wasOffhand && Hands.isInView(this.mc.thePlayer, true)) {
			version$drawOffhand(partialTicks);
		}
	}

	@Unique
	private void version$drawOffhand(final float partialTicks) {
		if (this.version$otherItem != null) {
			version$exchangeHands();
			DrawnHand.start(this.mc.thePlayer, true);
			this.renderItemInFirstPerson(partialTicks);
			version$exchangeHands();
		}
	}

	@Unique
	private boolean version$isMap() {
		return this.itemToRender != null && this.itemToRender.getItem() instanceof ItemMap;
	}

	/** Maps are not mirrored. */
	@Inject(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/GlStateManager;pushMatrix()V"))
	private void version$mirror(final float partialTicks, final CallbackInfo info) {
		if (DrawnHand.isLeft() && DrawnHand.map() == HeldMap.NONE) {
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
		}
	}

	@Group(name = "version$swing", min = 1, max = 1)
	@Redirect(method = "renderItemInFirstPerson",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getSwingProgress(F)F"))
	private float version$getSwing(final AbstractClientPlayer player, final float partialTicks) {
		return DrawnHand.swing(player, partialTicks);
	}

	/** Older versions of OptiFine know that it is the player at this computer. */
	@Group(name = "version$swing", min = 1, max = 1)
	@Redirect(method = "renderItemInFirstPerson",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;getSwingProgress(F)F"))
	private float version$getSwing(final EntityPlayerSP player, final float partialTicks) {
		return DrawnHand.swing(player, partialTicks);
	}

	@Group(name = "version$useCount", min = 1, max = 1)
	@Redirect(method = "renderItemInFirstPerson",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getItemInUseCount()I"))
	private int version$getUseCount(final AbstractClientPlayer player) {
		return DrawnHand.useCount(player);
	}

	@Group(name = "version$useCount", min = 1, max = 1)
	@Redirect(method = "renderItemInFirstPerson",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;getItemInUseCount()I"))
	private int version$getUseCount(final EntityPlayerSP player) {
		return DrawnHand.useCount(player);
	}

	@Redirect(method = "renderItemInFirstPerson", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItemMap(Lnet/minecraft/client/entity/AbstractClientPlayer;FFF)V"))
	private void version$drawMap(final ItemRenderer renderer, final AbstractClientPlayer player, final float pitch, final float lowered,
			final float swing) {
		if (DrawnHand.map() == HeldMap.IN_BOTH_HANDS) {
			this.renderItemMap(player, pitch, lowered, swing);
		} else {
			OneHandedMap.draw(this.itemToRender, lowered, swing,
					player.isInvisible() ? null : () -> this.renderPlayerArm(player, lowered, swing));
		}
	}

	/** 1.8.9 also draws the item of a map, too small to be seen, but not in the place of a map in one hand. */
	@Redirect(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem("
			+ "Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
			+ "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"))
	private void version$drawItem(final ItemRenderer renderer, final EntityLivingBase holder, final ItemStack stack,
			final ItemCameraTransforms.TransformType view) {
		if (DrawnHand.map() != HeldMap.IN_ONE_HAND) {
			renderer.renderItem(holder, stack, view);
		}
	}

	@Redirect(method = "renderPlayerArm", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/RenderPlayer;renderRightArm(Lnet/minecraft/client/entity/AbstractClientPlayer;)V"))
	private void version$drawArm(final RenderPlayer renderer, final AbstractClientPlayer player) {
		if (DrawnHand.isLeft()) {
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
			renderer.renderLeftArm(player);
		} else {
			renderer.renderRightArm(player);
		}
	}
}
