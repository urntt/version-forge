package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiNewChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#CHAT_POSITION}: which line the mouse points at. {@link ForgeHudMixin} moves the lines. */
@Mixin(GuiNewChat.class)
public abstract class ChatMixin {
	@Unique
	private static final int VERSION$RISE = 12;

	@ModifyConstant(method = "getChatComponent", constant = @Constant(intValue = 27))
	private int version$raiseLines(final int vanilla) {
		return VersionRules.client(Features.CHAT_POSITION) == GameVersion.V26_4_1 ? vanilla + VERSION$RISE : vanilla;
	}
}
