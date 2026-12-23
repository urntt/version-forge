package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.WorldItems;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Snowballs, potions, and other thrown items, see {@link WorldItems}. */
@Mixin(RenderSnowball.class)
public abstract class ThrownItemMixin {
	@Inject(method = "doRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderItem;renderItem("
			+ "Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"))
	private void version$place(final Entity entity, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		WorldItems.placeThrown();
	}
}
