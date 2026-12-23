package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.network.play.client.C01PacketChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#CHAT_LENGTH} on the server, which disconnects a player who sends more. */
@Mixin(C01PacketChatMessage.class)
public abstract class ChatLengthMixin {
	@Unique
	private static final int version$NEWER = 256;

	@ModifyArg(method = "readPacketData", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketBuffer;readStringFromBuffer(I)Ljava/lang/String;"))
	private int version$allowed(final int vanilla) {
		return VersionRules.server(Features.CHAT_LENGTH) == GameVersion.V26_4_1 ? version$NEWER : vanilla;
	}
}
