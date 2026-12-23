package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.survival.SignAccessor;
import java.util.Arrays;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

/** {@link Features#SIGN_EDIT}: a click opens the screen in which the sign was written ({@code SignBlock.useWithoutItem}). */
public final class SignEditing {
	/** How far away a player can still be writing: 26.4.1 allows 4 blocks more than their reach. */
	private static final double MAX_DISTANCE_SQUARED = 64.0;

	private SignEditing() {
	}

	/** On the server, when {@code player} clicks {@code sign}. Those that run commands only do that. */
	public static void onClick(final TileEntitySign sign, final EntityPlayer player) {
		if (applies() && player.capabilities.allowEdit && Arrays.stream(sign.signText).allMatch(SignEditing::isPlain)
				&& !isSomeoneElseWriting(sign, player)) {
			((SignAccessor) sign).version$setEditable(true);
			player.openEditSign(sign);
		}
	}

	/** On the server, when the sign has its new text. Whoever wrote it has to click again to change it. */
	public static void onWritten(final TileEntitySign sign) {
		if (applies()) {
			sign.setPlayer(null);
		}
	}

	private static boolean applies() {
		return VersionRules.server(Features.SIGN_EDIT) == GameVersion.V26_4_1;
	}

	/** Whether a player could have written {@code line}: names, scores, and translations would be lost, and commands run instead. */
	private static boolean isPlain(final IChatComponent line) {
		return line == null || line instanceof ChatComponentText && line.getChatStyle().getChatClickEvent() == null;
	}

	private static boolean isSomeoneElseWriting(final TileEntitySign sign, final EntityPlayer player) {
		EntityPlayer writer = sign.getPlayer();
		return writer != null && writer != player && writer.isEntityAlive() && writer.worldObj.playerEntities.contains(writer)
				&& writer.getDistanceSqToCenter(sign.getPos()) < MAX_DISTANCE_SQUARED;
	}
}
