package com.urntt.version.client.hud;

import com.urntt.version.feature.Features;
import java.util.Iterator;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;

/** {@link Features#TAB_LIST}: the list of players in 1.7.10 ({@code GuiIngame.renderGameOverlay}). */
public final class OlderPlayerList {
	private static final int TOP = 10;
	private static final int ROW_HEIGHT = 9;
	private static final int MOST_ROWS = 20;
	private static final int MOST_WIDTH = 300;
	private static final int MOST_COLUMN_WIDTH = 150;
	private static final int BACKGROUND = 0x80000000;
	private static final int SLOT = 0x20FFFFFF;
	private static final int WHITE = 0xFFFFFF;
	/** What the ping's bars take up at the end of a slot. */
	private static final int PING_WIDTH = 12;
	private static final int SCORE_MARGIN = 5;

	private OlderPlayerList() {
	}

	/** Draws the bars for a player's ping, whose right end is a pixel before that of a slot {@code width} wide. */
	@FunctionalInterface
	public interface PingBars {
		void draw(int width, int x, int y, NetworkPlayerInfo player);
	}

	/**
	 * Draws a slot for each player the server has room for, in as many columns as it takes to have at most 20 rows. The
	 * players fill them row by row in the order they came. The scores of {@code objective}, which may be null, are numbers,
	 * where a name leaves room for them.
	 */
	public static void draw(final int screenWidth, final Scoreboard scoreboard, final ScoreObjective objective,
			final Function<NetworkPlayerInfo, String> names, final PingBars bars) {
		Minecraft client = Minecraft.getMinecraft();
		FontRenderer font = client.fontRendererObj;
		NetHandlerPlayClient connection = client.thePlayer.sendQueue;
		int slots = connection.currentServerMaxPlayers;
		int columns = 1;
		int rows = slots;
		while (rows > MOST_ROWS) {
			columns++;
			rows = (slots + columns - 1) / columns;
		}
		int width = Math.min(MOST_WIDTH / columns, MOST_COLUMN_WIDTH);
		int left = (screenWidth - columns * width) / 2;
		Gui.drawRect(left - 1, TOP - 1, left + width * columns, TOP + ROW_HEIGHT * rows, BACKGROUND);
		Iterator<NetworkPlayerInfo> players = connection.getPlayerInfoMap().iterator();
		for (int slot = 0; slot < slots; slot++) {
			int x = left + slot % columns * width;
			int y = TOP + slot / columns * ROW_HEIGHT;
			Gui.drawRect(x, y, x + width - 1, y + ROW_HEIGHT - 1, SLOT);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.enableAlpha();
			if (players.hasNext()) {
				NetworkPlayerInfo player = players.next();
				String name = names.apply(player);
				font.drawStringWithShadow(name, x, y, WHITE);
				if (objective != null) {
					String score = EnumChatFormatting.YELLOW.toString()
							+ scoreboard.getValueFromObjective(player.getGameProfile().getName(), objective).getScorePoints();
					int scoreLeft = x + font.getStringWidth(name) + SCORE_MARGIN;
					int scoreRight = x + width - PING_WIDTH - SCORE_MARGIN;
					if (scoreRight - scoreLeft > SCORE_MARGIN) {
						font.drawStringWithShadow(score, scoreRight - font.getStringWidth(score), y, WHITE);
					}
				}
				// 1.8.9 draws the bars 11 pixels before the end of a slot, 1.7.10 drew them 12 before.
				bars.draw(width - 1, x, y, player);
			}
		}
	}
}
