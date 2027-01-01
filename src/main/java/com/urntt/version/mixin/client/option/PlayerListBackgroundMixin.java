package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Applies {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE} to the names in the list of players. */
@Mixin(GuiPlayerTabOverlay.class)
public abstract class PlayerListBackgroundMixin {
	@Unique
	private static final int VERSION$NAME = 0x20FFFFFF;

	@ModifyConstant(method = "renderPlayerlist", constant = @Constant(intValue = VERSION$NAME))
	private int version$background(final int vanilla) {
		return TextBackground.of(vanilla);
	}
}
