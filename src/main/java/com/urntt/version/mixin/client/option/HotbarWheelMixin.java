package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.input.MouseWheel;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies the options of the wheel to the hotbar and to spectators. */
@Mixin(Minecraft.class)
public abstract class HotbarWheelMixin {
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventDWheel()I", remap = false))
	private int version$countSteps() {
		return MouseWheel.isUsual() ? Mouse.getEventDWheel() : ClientProxy.mouseWheel().steps();
	}
}
