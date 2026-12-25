package com.urntt.version.command;

import com.urntt.version.text.ServerTexts;
import java.util.Collection;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

/**
 * What the mod's commands answer. Vanilla's own methods send the same translation to every client, but those without the mod
 * do not have it.
 */
public final class Replies {
	private Replies() {
	}

	public static void tell(final ICommandSender sender, final String key, final Object... args) {
		sender.addChatMessage(ServerTexts.translatable(sender, key, args));
	}

	public static void fail(final ICommandSender sender, final String key, final Object... args) {
		sender.addChatMessage(colored(ServerTexts.translatable(sender, key, args), EnumChatFormatting.RED));
	}

	/** Ends a command without success. The game then tells the reason in red. */
	public static CommandException failure(final ICommandSender sender, final String key, final Object... args) {
		IChatComponent text = ServerTexts.translatable(sender, key, args);
		return text instanceof ChatComponentTranslation ? new CommandException(key, args) : new CommandException(asKey(text));
	}

	/** Like {@link #failure}, and tells how the command is used. */
	public static CommandException wrongUsage(final ICommandSender sender, final String key) {
		IChatComponent text = ServerTexts.translatable(sender, key);
		return new WrongUsageException(text instanceof ChatComponentTranslation ? key : asKey(text));
	}

	/** A key without a translation stands for itself, but the game fills in values. */
	private static String asKey(final IChatComponent text) {
		return text.getUnformattedText().replace("%", "%%");
	}

	/** Tells the sender that a command succeeded and, as vanilla does, the other operators and the server's log. */
	public static void announce(final ICommandSender sender, final String key, final Object... args) {
		MinecraftServer server = MinecraftServer.getServer();
		ICommandSender origin = CommandSource.origin(sender);
		tell(sender, key, args);
		if (!sender.sendCommandFeedback()) {
			return;
		}
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			if (player != origin && server.getConfigurationManager().canSendCommands(player.getGameProfile())) {
				player.addChatMessage(adminMessage(sender, player, key, args));
			}
		}
		if (origin != server) {
			server.addChatMessage(adminMessage(sender, server, key, args));
		}
	}

	/** The grey "[Player: ...]" that vanilla shows operators for each other's commands. */
	private static IChatComponent adminMessage(final ICommandSender sender, final ICommandSender receiver, final String key,
			final Object... args) {
		return forOperators(sender, receiver, ServerTexts.translatable(receiver, key, args));
	}

	/** The same for a text that is there already. */
	public static IChatComponent forOperators(final ICommandSender sender, final ICommandSender receiver, final IChatComponent text) {
		IChatComponent message = ServerTexts.translatable(receiver, "chat.type.admin", sender.getName(), text);
		message.getChatStyle().setItalic(true);
		return colored(message, EnumChatFormatting.GRAY);
	}

	/** Several names in one message. */
	public static IChatComponent list(final Collection<? extends IChatComponent> names) {
		IChatComponent list = new ChatComponentText("");
		for (IChatComponent name : names) {
			if (!list.getSiblings().isEmpty()) {
				list.appendText(", ");
			}
			list.appendSibling(name);
		}
		return list;
	}

	private static IChatComponent colored(final IChatComponent message, final EnumChatFormatting color) {
		message.getChatStyle().setColor(color);
		return message;
	}
}
