package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.DrawnItems;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link DrawnItems} which items are drawn. */
@Mixin(RenderItem.class)
public abstract class RenderItemMixin {
	@Inject(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/resources/model/IBakedModel;)V", at = @At("HEAD"))
	private void version$record(final ItemStack stack, final IBakedModel model, final CallbackInfo info) {
		DrawnItems.record(stack);
	}
}
