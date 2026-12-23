package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.DroppedItems;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dropped items, see {@link DroppedItems}. */
@Mixin(RenderEntityItem.class)
public abstract class DroppedItemMixin extends Render<EntityItem> {
	@Shadow
	@Final
	private RenderItem itemRenderer;

	private DroppedItemMixin(final RenderManager renderManager) {
		super(renderManager);
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void version$drawCopies(final EntityItem item, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		if (DroppedItems.draw((RenderEntityItem) (Object) this, this.itemRenderer, item, x, y, z, partialTicks)) {
			super.doRender(item, x, y, z, yaw, partialTicks);
			ci.cancel();
		}
	}
}
