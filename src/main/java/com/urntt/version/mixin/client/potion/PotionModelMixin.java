package com.urntt.version.mixin.client.potion;

import com.urntt.version.client.potion.PotionModels;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lingering potions and tipped arrows have models of their own. Vanilla has one for all arrows and asks it first. */
@Mixin(ItemModelMesher.class)
public abstract class PotionModelMixin {
	@Shadow
	@Final
	private ModelManager modelManager;

	@Inject(method = "getItemModel(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/client/resources/model/IBakedModel;", at = @At("HEAD"),
			cancellable = true)
	private void version$model(final ItemStack stack, final CallbackInfoReturnable<IBakedModel> cir) {
		ModelResourceLocation model = PotionModels.of(stack);
		if (model != null) {
			cir.setReturnValue(this.modelManager.getModel(model));
		}
	}
}
