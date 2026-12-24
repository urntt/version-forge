package com.urntt.version.effect;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.GlowPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Every entity. With {@link Features#GLOWING}, clients outline those that the server marks. */
public interface Glowing {
	int WHITE = 0xFFFFFF;
	int NO_COLOR = -1;
	/** The colors of texts, by their numbers. */
	int[] COLORS = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
			0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

	/** Whether the entity glows without the effect, as {@code /entitydata} can make it. */
	boolean version$isTagged();

	/** Whether the entity is marked, which clients know, too. */
	boolean version$isMarked();

	void version$mark(boolean marked);

	/** Red, green, and blue of the outline, as the server last told the clients. */
	int version$color();

	void version$setColor(int color);

	/** Marks the entities in {@code world}, on the server. */
	static void update(final World world) {
		boolean applies = VersionRules.server(Features.GLOWING) == GameVersion.V26_4_1;
		for (Entity entity : world.loadedEntityList) {
			Glowing glowing = (Glowing) entity;
			boolean glows = applies && (glowing.version$isTagged()
					|| entity instanceof EntityLivingBase && NewerEffect.GLOWING.isActive((EntityLivingBase) entity));
			if (glows != glowing.version$isMarked()) {
				glowing.version$mark(glows);
			}
			int color = glows ? color(entity, WHITE) : WHITE;
			if (color != glowing.version$color()) {
				glowing.version$setColor(color);
				GlowPayload payload = new GlowPayload(entity.getEntityId(), color);
				((WorldServer) world).getEntityTracker().getTrackingPlayers(entity)
						.forEach(player -> VersionNetworking.sendGlow((EntityPlayerMP) player, payload));
			}
		}
	}

	/** The color of the entity's team, or {@code none} ({@code Entity.getTeamColor}). Clients only know the teams of players. */
	static int color(final Entity entity, final int none) {
		Team team = entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).getTeam()
				: entity.worldObj.getScoreboard().getPlayersTeam(entity.getUniqueID().toString());
		int number = team instanceof ScorePlayerTeam ? ((ScorePlayerTeam) team).getChatFormat().getColorIndex() : NO_COLOR;
		return number == NO_COLOR ? none : COLORS[number];
	}
}
