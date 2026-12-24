package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.HeldItems;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where an item is held, see {@link HeldItems}. */
@Mixin(RenderItem.class)
public abstract class HeldItemPlaceMixin {
	@Redirect(method = "renderItemModelTransform", at = @At(value = "INVOKE",
			target = "Lnet/minecraftforge/client/ForgeHooksClient;handleCameraTransforms(Lnet/minecraft/client/resources/model/IBakedModel;"
					+ "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)"
					+ "Lnet/minecraft/client/resources/model/IBakedModel;", remap = false))
	private IBakedModel version$place(final IBakedModel model, final ItemCameraTransforms.TransformType view, final ItemStack stack,
			final IBakedModel stackModel, final ItemCameraTransforms.TransformType stackView) {
		IBakedModel placed = HeldItems.place(stack, model, view);
		HeldItems.unmirror(stack, placed, view);
		return placed;
	}
}
