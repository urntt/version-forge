package com.urntt.version.locator;

import com.urntt.version.effect.Glowing;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.network.LocatorPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link NewerGameRule#LOCATOR_BAR}: tells players with the mod where the others in their world are, as 26.4.1's server does. */
public final class Locator {
	/** From how far away players are only told the direction. */
	private static final float FAR = 332.0F;
	/** Black would not be visible. */
	private static final int BLACK_TEAM = 0x303030;

	/** What each client has been told. Whoever respawns keeps the connection. Used on the server's thread only. */
	private final Map<NetHandlerPlayServer, Map<UUID, Waypoint>> told = new WeakHashMap<>();

	@SubscribeEvent
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		MinecraftServer server = MinecraftServer.getServer();
		if (event.phase == TickEvent.Phase.END && server.getConfigurationManager() != null) {
			for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
				if (VersionNetworking.hasMod(player)) {
					this.tell(player);
				}
			}
		}
	}

	private void tell(final EntityPlayerMP receiver) {
		Map<UUID, Waypoint> known = this.told.computeIfAbsent(receiver.playerNetServerHandler, unused -> new HashMap<>());
		Map<UUID, Waypoint> visible = visible(receiver);
		List<Waypoint> news = new ArrayList<>();
		for (UUID id : new ArrayList<>(known.keySet())) {
			if (!visible.containsKey(id)) {
				known.remove(id);
				news.add(Waypoint.none(id));
			}
		}
		for (Waypoint waypoint : visible.values()) {
			if (!waypoint.isOldNewsAfter(known.get(waypoint.id()))) {
				known.put(waypoint.id(), waypoint);
				news.add(waypoint);
			}
		}
		if (!news.isEmpty()) {
			VersionNetworking.sendWaypoints(receiver, new LocatorPayload(news));
		}
	}

	private static Map<UUID, Waypoint> visible(final EntityPlayerMP receiver) {
		Map<UUID, Waypoint> waypoints = new HashMap<>();
		if (NewerGameRule.LOCATOR_BAR.isOn(receiver.worldObj)) {
			for (EntityPlayer source : receiver.worldObj.playerEntities) {
				if (source != receiver && !source.isDead && (receiver.isSpectator() || !isHidden(source) && !carries(source, receiver))) {
					waypoints.put(source.getUniqueID(), waypoint(source, receiver));
				}
			}
		}
		return waypoints;
	}

	private static boolean isHidden(final EntityPlayer source) {
		return source.isSpectator() || source.isSneaking() || source.isPotionActive(Potion.invisibility) || hasMask(source.inventory.armorInventory[3]);
	}

	/** Pumpkins and heads hide whoever wears them. */
	private static boolean hasMask(final ItemStack helmet) {
		return helmet != null && (helmet.getItem() == Items.skull || helmet.getItem() == Item.getItemFromBlock(Blocks.pumpkin));
	}

	private static boolean carries(final EntityPlayer source, final EntityPlayer receiver) {
		for (Entity vehicle = receiver.ridingEntity; vehicle != null; vehicle = vehicle.ridingEntity) {
			if (vehicle == source) {
				return true;
			}
		}
		return false;
	}

	private static Waypoint waypoint(final EntityPlayer source, final EntityPlayerMP receiver) {
		UUID id = source.getUniqueID();
		int color = color(source);
		if (source.getDistanceToEntity(receiver) > FAR) {
			return Waypoint.direction(id, color, (float) Math.atan2(receiver.posX - source.posX, source.posZ - receiver.posZ));
		}
		BlockPos pos = new BlockPos(source);
		boolean isNear = receiver.getServerForPlayer().getPlayerManager().isPlayerWatchingChunk(receiver, pos.getX() >> 4, pos.getZ() >> 4);
		return isNear ? Waypoint.block(id, color, pos.getX(), pos.getY(), pos.getZ()) : Waypoint.chunk(id, color, pos.getX() >> 4, pos.getZ() >> 4);
	}

	private static int color(final EntityPlayer source) {
		int color = Glowing.color(source, Waypoint.NO_COLOR);
		return color == 0 ? BLACK_TEAM : color;
	}
}
