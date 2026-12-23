package com.urntt.version.gamerule;

import java.util.ArrayList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.ZombieEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The {@link NewerGameRule}s that Forge has events for. */
public final class GameRuleEvents {
	private static final int NETHER = -1;

	/**
	 * {@link NewerGameRule#DROWNING_DAMAGE}, {@link NewerGameRule#FALL_DAMAGE}, and {@link NewerGameRule#FIRE_DAMAGE}, which
	 * protect players only. Landing with an ender pearl counts as a fall.
	 */
	@SubscribeEvent
	public void onAttack(final LivingAttackEvent event) {
		World world = event.entity.worldObj;
		if (world.isRemote || !(event.entity instanceof EntityPlayer)) {
			return;
		}
		if (event.source == DamageSource.drown && !NewerGameRule.DROWNING_DAMAGE.isOn(world)
				|| event.source == DamageSource.fall && !NewerGameRule.FALL_DAMAGE.isOn(world)
				|| event.source.isFireDamage() && !NewerGameRule.FIRE_DAMAGE.isOn(world)) {
			event.setCanceled(true);
		}
	}

	/** {@link NewerGameRule#ALLOW_ENTERING_NETHER_USING_PORTALS}; whoever is in the nether can still leave it. */
	@SubscribeEvent
	public void onTravel(final EntityTravelToDimensionEvent event) {
		if (event.dimension == NETHER && !NewerGameRule.ALLOW_ENTERING_NETHER_USING_PORTALS.isOn(event.entity.worldObj)) {
			event.setCanceled(true);
		}
	}

	/** {@link NewerGameRule#SPAWN_MONSTERS} also covers the zombies that a hurt zombie calls. */
	@SubscribeEvent
	public void onReinforcements(final ZombieEvent.SummonAidEvent event) {
		if (!NewerGameRule.SPAWN_MONSTERS.isOn(event.world)) {
			event.setResult(Event.Result.DENY);
		}
	}

	/**
	 * {@link NewerGameRule#DO_IMMEDIATE_RESPAWN}: the server respawns a dead player at the end of the tick, as if they had
	 * clicked "Respawn", which closes the death screen of any client. 1.8.9 has no spectating after a hardcore death: there
	 * that click deletes the world or bans the player, so it stays theirs.
	 */
	@SubscribeEvent
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		MinecraftServer server = MinecraftServer.getServer();
		if (event.phase != TickEvent.Phase.END || server.getConfigurationManager() == null) {
			return;
		}
		for (EntityPlayerMP player : new ArrayList<>(server.getConfigurationManager().getPlayerList())) {
			if (player.getHealth() <= 0.0F && NewerGameRule.DO_IMMEDIATE_RESPAWN.isOn(player.worldObj)
					&& !player.worldObj.getWorldInfo().isHardcoreModeEnabled()) {
				player.playerNetServerHandler.processClientStatus(
						new C16PacketClientStatus(C16PacketClientStatus.EnumState.PERFORM_RESPAWN));
			}
		}
	}
}
