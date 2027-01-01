package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.HighContrast;
import net.minecraft.client.gui.GuiSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the edges of lists in {@link HighContrast}. */
@Mixin(GuiSlot.class)
public abstract class ListEdgeMixin {
	@Shadow
	public int left;
	@Shadow
	public int right;

	@Inject(method = "overlayBackground", at = @At("TAIL"))
	private void version$drawEdge(final int startY, final int endY, final int startAlpha, final int endAlpha, final CallbackInfo info) {
		HighContrast.drawListEdge(this.left, this.right, startY, endY);
	}
}
