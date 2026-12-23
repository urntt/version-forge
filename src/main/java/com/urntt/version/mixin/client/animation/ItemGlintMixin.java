package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.Glint;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The shimmer of enchanted items, see {@link Glint}. */
@Mixin(RenderItem.class)
public abstract class ItemGlintMixin {
	@Unique
	private boolean version$inScreen;

	@Inject(method = "renderItemIntoGUI", at = @At("HEAD"))
	private void version$enterScreen(final ItemStack stack, final int x, final int y, final CallbackInfo ci) {
		this.version$inScreen = true;
	}

	@Inject(method = "renderItemIntoGUI", at = @At("RETURN"))
	private void version$leaveScreen(final ItemStack stack, final int x, final int y, final CallbackInfo ci) {
		this.version$inScreen = false;
	}

	@Inject(method = "renderEffect", at = @At("HEAD"), cancellable = true)
	private void version$drawGlint(final IBakedModel model, final CallbackInfo ci) {
		if (Glint.drawOnItem(model, this.version$inScreen)) {
			ci.cancel();
		}
	}
}
