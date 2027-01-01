package com.urntt.version.mixin.client.option;

import com.urntt.version.client.input.MouseWheel;
import net.minecraftforge.fml.client.GuiScrollingList;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies the options of the wheel to Forge's lists, which take each event for as much as the wheel moved. */
@Mixin(value = GuiScrollingList.class, remap = false)
public abstract class ModListWheelMixin {
	@Shadow
	@Final
	protected int slotHeight;
	@Shadow
	private float scrollDistance;

	/** Answers with no movement to a list that has scrolled here already. */
	@Redirect(method = "drawScreen(IIF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventDWheel()I"))
	private int version$scrollPart() {
		if (MouseWheel.isUsual()) {
			return Mouse.getEventDWheel();
		}
		this.scrollDistance -= (float) (MouseWheel.turned() * this.slotHeight / 2.0);
		return 0;
	}
}
