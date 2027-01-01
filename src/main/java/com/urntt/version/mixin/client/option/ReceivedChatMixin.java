package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets {@link com.urntt.version.client.hud.DelayedChat} keep back what players say, but not what the game tells. */
@Mixin(NetHandlerPlayClient.class)
public abstract class ReceivedChatMixin {
	@Unique
	private static final byte VERSION$FROM_PLAYER = 0;

	@Redirect(method = "handleChat",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;printChatMessage(Lnet/minecraft/util/IChatComponent;)V"))
	private void version$delayMessage(final GuiNewChat chat, final IChatComponent message, final S02PacketChat packet) {
		if (packet.getType() == VERSION$FROM_PLAYER) {
			ClientProxy.delayedChat().add(message);
		} else {
			chat.printChatMessage(message);
		}
	}
}
