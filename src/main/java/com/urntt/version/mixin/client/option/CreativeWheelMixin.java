package com.urntt.version.mixin.client.option;

import com.urntt.version.client.input.MouseWheel;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies the options of the wheel to the creative inventory. */
@Mixin(GuiContainerCreative.class)
public abstract class CreativeWheelMixin {
	@Shadow
	private float currentScroll;

	/** Scrolls by a part or by several of the one step that vanilla takes for each event. */
	@Redirect(method = "handleMouseInput", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, ordinal = 0,
			target = "Lnet/minecraft/client/gui/inventory/GuiContainerCreative;currentScroll:F"))
	private void version$scrollPart(final GuiContainerCreative screen, final float scrolled) {
		this.currentScroll = MouseWheel.isUsual() ? scrolled
				: this.currentScroll + (scrolled - this.currentScroll) * (float) Math.abs(MouseWheel.turned());
	}
}
