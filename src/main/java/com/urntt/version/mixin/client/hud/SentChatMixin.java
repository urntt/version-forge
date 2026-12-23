package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.ChatLength;
import net.minecraft.network.play.client.C01PacketChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link ChatLength} for a message that is sent, which vanilla cuts. */
@Mixin(C01PacketChatMessage.class)
public abstract class SentChatMixin {
	@ModifyConstant(method = "<init>(Ljava/lang/String;)V", constant = @Constant(intValue = 100))
	private int version$allowed(final int vanilla) {
		return ChatLength.allowed(vanilla);
	}
}
