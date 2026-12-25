package com.urntt.version.command.form;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.rcon.RConConsoleSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;

/** What 1.8.9's {@code ServerCommandManager.notifyOperators} does, for commands that run as someone else than who gave them. */
public final class VanillaReplies {
	/** The game's flag for commands that tell the sender themselves. */
	private static final int WITHOUT_ANSWER = 1;

	private VanillaReplies() {
	}

	public static void tell(final CommandSource source, final int flags, final String key, final Object... args) {
		if (source.isSilent()) {
			return;
		}
		MinecraftServer server = MinecraftServer.getServer();
		ICommandSender origin = CommandSource.origin(source);
		if (source.sendCommandFeedback() && isForOperators(server, origin)) {
			for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
				if (player != origin && server.getConfigurationManager().canSendCommands(player.getGameProfile())) {
					player.addChatMessage(Replies.forOperators(source, player, new ChatComponentTranslation(key, args)));
				}
			}
		}
		if (origin != server && server.worldServers[0].getGameRules().getBoolean("logAdminCommands")) {
			server.addChatMessage(Replies.forOperators(source, server, new ChatComponentTranslation(key, args)));
		}
		boolean isAnswered = origin instanceof CommandBlockLogic ? ((CommandBlockLogic) origin).shouldTrackOutput()
				: server.worldServers[0].getGameRules().getBoolean("sendCommandFeedback");
		if ((flags & WITHOUT_ANSWER) == 0 && isAnswered || origin instanceof MinecraftServer) {
			source.addChatMessage(new ChatComponentTranslation(key, args));
		}
	}

	private static boolean isForOperators(final MinecraftServer server, final ICommandSender origin) {
		if (origin instanceof MinecraftServer) {
			return server.shouldBroadcastConsoleToOps();
		}
		return !(origin instanceof RConConsoleSource) || server.shouldBroadcastRconToOps();
	}
}
