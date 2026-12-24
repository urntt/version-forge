package com.urntt.version.mixin.client.hud;

import net.minecraft.client.gui.GuiTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiTextField.class)
public interface TextFieldAccessor {
	/** The number of the first letter that is visible in a field too short for its text. */
	@Accessor("lineScrollOffset")
	int version$firstVisible();
}
