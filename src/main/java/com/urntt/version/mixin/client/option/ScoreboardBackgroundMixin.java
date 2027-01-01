package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.gui.GuiIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Applies {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE} to the scores at the side of the screen. */
@Mixin(GuiIngame.class)
public abstract class ScoreboardBackgroundMixin {
	@Unique
	private static final int VERSION$SCORE = 0x50000000;
	@Unique
	private static final int VERSION$TITLE = 0x60000000;

	@ModifyConstant(method = "renderScoreboard", constant = {@Constant(intValue = VERSION$SCORE), @Constant(intValue = VERSION$TITLE)})
	private int version$background(final int vanilla) {
		return TextBackground.of(vanilla);
	}
}
