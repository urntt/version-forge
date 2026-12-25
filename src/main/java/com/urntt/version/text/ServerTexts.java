package com.urntt.version.text;

import com.urntt.version.command.CommandSource;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

/**
 * Builds the text the server sends to players.
 *
 * <p>Clients are not required to install the mod, so they may not have its translations, and 1.8.9 has no fallback for
 * a translation a client lacks. Those clients receive the text in the server's own language instead, which is English on
 * a dedicated server.
 */
public final class ServerTexts {
	public static final String TNT_DISABLED = "gamerule.version.tnt_disabled";
	public static final String PLAYERS_SLEEPING = "gamerule.version.players_sleeping";
	public static final String SKIPPING_NIGHT = "gamerule.version.skipping_night";
	public static final String SLEEP_NOT_POSSIBLE = "gamerule.version.sleep_not_possible";
	public static final String SPAWN_SET = "bed.version.spawn_set";
	public static final String DEATH_BY_CRAMMING = "death.attack.cramming";
	public static final String DEATH_BY_CRAMMING_AND_KILLER = "death.attack.cramming.player";

	/** Marks a chat packet whose text appears above the hotbar. */
	private static final byte ACTION_BAR = 2;

	private ServerTexts() {
	}

	/**
	 * Returns the translation of {@code key} for {@code sender}, or for whoever gave the command that runs as it.
	 *
	 * @param args the values filled into the text; an {@link IChatComponent} is translated too
	 */
	public static IChatComponent translatable(final ICommandSender sender, final String key, final Object... args) {
		ICommandSender receiver = CommandSource.origin(sender);
		IChatComponent translation = new ChatComponentTranslation(key, args);
		return receiver instanceof EntityPlayerMP && !VersionNetworking.hasMod((EntityPlayerMP) receiver)
				? new ChatComponentText(translation.getUnformattedText())
				: translation;
	}

	/**
	 * Returns the translation of {@code key} for a message that every player receives alike: if one of them lacks the
	 * translation, all of them get the text in the server's language.
	 */
	public static IChatComponent forEveryone(final MinecraftServer server, final String key, final Object... args) {
		IChatComponent translation = new ChatComponentTranslation(key, args);
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			if (!VersionNetworking.hasMod(player)) {
				return new ChatComponentText(translation.getUnformattedText());
			}
		}
		return translation;
	}

	/** A copy of {@code text} in square brackets, as the game names things in messages. */
	public static IChatComponent inBrackets(final IChatComponent text) {
		return new ChatComponentText("[").appendSibling(text.createCopy()).appendText("]");
	}

	/** Shows the translation of {@code key} above the hotbar of {@code player}, whom the server knows. */
	public static void showOnActionBar(final EntityPlayer player, final String key, final Object... args) {
		if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
			((EntityPlayerMP) player).playerNetServerHandler.sendPacket(
					new S02PacketChat(translatable(player, key, args), ACTION_BAR));
		}
	}
}
