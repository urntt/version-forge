package com.urntt.version.mixin.client.item;

import com.urntt.version.client.hud.CooldownOverlay;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the {@link CooldownOverlay} above everything else of an item. */
@Mixin(RenderItem.class)
public abstract class ItemCooldownMixin {
	@Inject(method = "renderItemOverlayIntoGUI", at = @At("RETURN"))
	private void version$drawCooldown(final FontRenderer font, final ItemStack stack, final int x, final int y, final String text,
			final CallbackInfo info) {
		CooldownOverlay.draw(stack, x, y);
	}
}
