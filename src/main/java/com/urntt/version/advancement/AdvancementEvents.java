package com.urntt.version.advancement;

import java.util.ArrayList;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AchievementEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Notices what players do for {@link Advancements}, as far as Forge tells. Mixins notice the rest. */
public final class AdvancementEvents {
	private static final int TICKS_PER_SECOND = 20;
	/** So much of the player is left out when 1.8.9 looks for blocks that they touch. */
	private static final double EDGE = 0.001;

	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		if (event.side != Side.SERVER || event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) {
			return;
		}
		EntityPlayerMP player = (EntityPlayerMP) event.player;
		Advancements.of(player).ifPresent(own -> {
			own.journeys.follow(player);
			if (own.isWaiting(Trigger.ENTER_BLOCK)) {
				touchBlocks(player);
			}
		});
	}

	private static void touchBlocks(final EntityPlayerMP player) {
		AxisAlignedBB box = player.getEntityBoundingBox();
		BlockPos from = new BlockPos(box.minX + EDGE, box.minY + EDGE, box.minZ + EDGE);
		BlockPos to = new BlockPos(box.maxX - EDGE, box.maxY - EDGE, box.maxZ - EDGE);
		if (player.worldObj.isAreaLoaded(from, to)) {
			for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
				IBlockState state = player.worldObj.getBlockState(pos);
				if (state.getBlock() != Blocks.air) {
					Trigger.ENTER_BLOCK.fire(player, state);
				}
			}
		}
	}

	/**
	 * Once everything has happened in a tick, the clients learn about it. What depends on the time is here too: in 1.8.9, a
	 * player on the server only has a tick for each packet from their client, which come unevenly.
	 */
	@SubscribeEvent
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		// A copy, because what an advancement runs can make players leave.
		for (EntityPlayerMP player : new ArrayList<>(MinecraftServer.getServer().getConfigurationManager().getPlayerList())) {
			Trigger.TICK.fire(player, null);
			if (player.ticksExisted % TICKS_PER_SECOND == 0) {
				Trigger.LOCATION.fire(player, null);
			}
			Advancements.update(player);
		}
	}

	@SubscribeEvent
	public void onPlayerSaved(final net.minecraftforge.event.entity.player.PlayerEvent.SaveToFile event) {
		if (event.entityPlayer instanceof EntityPlayerMP) {
			Advancements.save((EntityPlayerMP) event.entityPlayer);
		}
	}

	@SubscribeEvent
	public void onPlayerLoggedOut(final PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.player instanceof EntityPlayerMP) {
			Advancements.forget((EntityPlayerMP) event.player);
		}
	}

	/** Achievements are what 1.8.9 has instead. */
	@SubscribeEvent
	public void onAchievement(final AchievementEvent event) {
		if (event.entityPlayer instanceof EntityPlayerMP && Advancements.of((EntityPlayerMP) event.entityPlayer).isPresent()) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onDeath(final LivingDeathEvent event) {
		EntityLivingBase killer = event.entityLiving.getAttackingEntity();
		if (killer == null || event.entity.worldObj.isRemote) {
			return;
		}
		if (killer instanceof EntityPlayer && killer != event.entity) {
			Trigger.PLAYER_KILLED_ENTITY.fire((EntityPlayer) killer, new Hit(event.entity, event.source, 0.0F, false));
		}
		if (event.entity instanceof EntityPlayer) {
			Trigger.ENTITY_KILLED_PLAYER.fire((EntityPlayer) event.entity, new Hit(killer, event.source, 0.0F, false));
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onHurt(final LivingHurtEvent event) {
		Entity attacker = event.source.getEntity();
		if (event.entity instanceof EntityPlayer) {
			Trigger.ENTITY_HURT_PLAYER.fire((EntityPlayer) event.entity, new Hit(attacker, event.source, event.ammount, false));
		}
		if (attacker instanceof EntityPlayer) {
			Trigger.PLAYER_HURT_ENTITY.fire((EntityPlayer) attacker, new Hit(event.entity, event.source, event.ammount, false));
		}
	}

	/** The stack is what is left of it. */
	@SubscribeEvent
	public void onConsumed(final PlayerUseItemEvent.Finish event) {
		ItemStack item = event.item.copy();
		if (!event.entityPlayer.capabilities.isCreativeMode) {
			item.stackSize++;
		}
		Trigger.CONSUME_ITEM.fire(event.entityPlayer, item);
	}

	@SubscribeEvent
	public void onUsing(final PlayerUseItemEvent.Tick event) {
		Trigger.USING_ITEM.fire(event.entityPlayer, event.item);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onPlaced(final BlockEvent.PlaceEvent event) {
		Trigger.PLACED_BLOCK.fire(event.player, new BlockUse(event.pos, event.placedBlock, event.itemInHand));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onTravel(final EntityTravelToDimensionEvent event) {
		if (event.entity instanceof EntityPlayerMP) {
			Journeys.leave((EntityPlayerMP) event.entity, event.dimension, event.entity.getPositionVector());
		}
	}

	@SubscribeEvent
	public void onDimensionChanged(final PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.player instanceof EntityPlayerMP) {
			Journeys.arrive((EntityPlayerMP) event.player, event.fromDim, event.toDim);
		}
	}

	/** Players near a golem or boss have built it. */
	public static void summon(final Entity summoned, final double range) {
		AxisAlignedBB area = summoned.getEntityBoundingBox().expand(range, range, range);
		for (EntityPlayer player : summoned.worldObj.getEntitiesWithinAABB(EntityPlayer.class, area)) {
			Trigger.SUMMONED_ENTITY.fire(player, summoned);
		}
	}

	/** {@code player} threw an eye of ender that flies to {@code stronghold}. */
	public static void throwEye(final EntityPlayer player, final BlockPos stronghold) {
		double x = player.posX - stronghold.getX();
		double z = player.posZ - stronghold.getZ();
		Trigger.USED_ENDER_EYE.fire(player, (double) MathHelper.sqrt_double(x * x + z * z));
	}
}
