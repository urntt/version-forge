package com.urntt.version.mixin.client.item;

import com.urntt.version.client.ClientProxy;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives each kind of spawn egg its newer texture, where vanilla has one for all in different colors. */
@Mixin(ItemModelMesher.class)
public abstract class SpawnEggModelMixin {
	@Inject(method = "getItemModel(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/client/resources/model/IBakedModel;", at = @At("HEAD"),
			cancellable = true)
	private void version$egg(final ItemStack stack, final CallbackInfoReturnable<IBakedModel> cir) {
		IBakedModel model = ClientProxy.newerAssets().blockItemTextures().model(stack);
		if (model != null) {
			cir.setReturnValue(model);
		}
	}
}
