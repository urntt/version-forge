package com.urntt.version.mixin.client.option;

import com.urntt.version.client.input.MouseWheel;
import net.minecraft.client.gui.GuiSlot;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies the options of the wheel to the game's lists, which can also scroll by a part of a step. */
@Mixin(GuiSlot.class)
public abstract class ListWheelMixin {
	@Shadow
	protected float amountScrolled;
	@Shadow
	public int slotHeight;

	/** Answers with no movement to a list that has scrolled here already. */
	@Redirect(method = "handleMouseInput", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventDWheel()I", remap = false))
	private int version$scrollPart() {
		if (MouseWheel.isUsual()) {
			return Mouse.getEventDWheel();
		}
		this.amountScrolled -= (float) (MouseWheel.turned() * this.slotHeight / 2.0);
		return 0;
	}
}
