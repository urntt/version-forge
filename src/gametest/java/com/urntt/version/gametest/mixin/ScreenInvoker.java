package com.urntt.version.gametest.mixin;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.IChatComponent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Does what a click on a text in the chat does. */
@Mixin(GuiScreen.class)
public interface ScreenInvoker {
	@Invoker("handleComponentClick")
	boolean version$click(IChatComponent component);
}
