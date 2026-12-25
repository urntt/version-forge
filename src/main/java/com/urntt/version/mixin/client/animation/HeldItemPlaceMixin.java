package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.HeldItems;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where an item is held, see {@link HeldItems}. Works no matter how the game asks Forge for the place, which OptiFine changes. */
@Mixin(RenderItem.class)
public abstract class HeldItemPlaceMixin {
	@Shadow
	protected abstract void renderItemModelTransform(ItemStack stack, IBakedModel model, ItemCameraTransforms.TransformType view);

	@Redirect(method = {"renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V",
			"renderItemModelForEntity"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderItem;renderItemModelTransform("
					+ "Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/resources/model/IBakedModel;"
					+ "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"))
	private void version$place(final RenderItem renderer, final ItemStack stack, final IBakedModel model,
			final ItemCameraTransforms.TransformType view) {
		this.renderItemModelTransform(stack, HeldItems.placed(stack, model, view), view);
	}

	@Inject(method = "renderItemModelTransform", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderItem;renderItem("
			+ "Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/resources/model/IBakedModel;)V"))
	private void version$unmirror(final ItemStack stack, final IBakedModel model, final ItemCameraTransforms.TransformType view,
			final CallbackInfo info) {
		HeldItems.unmirror(stack, model, view);
	}
}
