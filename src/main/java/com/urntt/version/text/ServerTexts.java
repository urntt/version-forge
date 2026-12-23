package com.urntt.version.text;

import com.urntt.version.VersionMod;
import io.netty.channel.Channel;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;

/**
 * Builds the text the server sends to players.
 *
 * <p>Clients are not required to install the mod, so they may not have its translations, and 1.8.9 has no fallback for
 * a translation a client lacks. Those clients receive the text in the server's own language instead, which is English on
 * a dedicated server.
 */
public final class ServerTexts {
	private ServerTexts() {
	}

	/**
	 * Returns the translation of {@code key} for {@code receiver}.
	 *
	 * @param args the values filled into the text; an {@link IChatComponent} is translated too
	 */
	public static IChatComponent translatable(final ICommandSender receiver, final String key, final Object... args) {
		IChatComponent translation = new ChatComponentTranslation(key, args);
		return receiver instanceof EntityPlayerMP && !hasTranslations((EntityPlayerMP) receiver)
				? new ChatComponentText(translation.getUnformattedText())
				: translation;
	}

	/** Whether the player's client runs Forge with this mod. */
	private static boolean hasTranslations(final EntityPlayerMP player) {
		if (player.playerNetServerHandler == null) {
			// A mod's fake player.
			return false;
		}
		NetworkManager connection = player.playerNetServerHandler.netManager;
		if (connection.isLocalChannel()) {
			return true;
		}
		// Only a client with Forge has told the server its mods.
		Channel channel = connection.channel();
		return Boolean.TRUE.equals(channel.attr(NetworkRegistry.FML_MARKER).get())
				&& channel.attr(NetworkDispatcher.FML_DISPATCHER).get().getModList().containsKey(VersionMod.MOD_ID);
	}
}
