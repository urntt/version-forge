package com.urntt.version.gamerule;

import com.urntt.version.mixin.gamerule.PigmanAngerAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** {@link NewerGameRule#UNIVERSAL_ANGER} and {@link NewerGameRule#FORGIVE_DEAD_PLAYERS} ({@code NeutralMob}). */
public final class NeutralMobs {
	/** How close a mob has to be to learn that a player has died. */
	private static final double RANGE = 32.0;
	private static final double RANGE_Y = 10.0;

	/** Gives the neutral mobs that 1.8.9 has the two goals that 26.4.1's have, at the same places. Zombie pigmen go for whoever is next already. */
	@SubscribeEvent
	public void onJoin(final EntityJoinWorldEvent event) {
		if (event.world.isRemote || !(event.entity instanceof EntityCreature) || angerOf(event.entity) != null) {
			return;
		}
		EntityCreature mob = (EntityCreature) event.entity;
		if (mob instanceof EntityWolf) {
			addGoals(mob, 4, 8, true);
		} else if (mob instanceof EntityIronGolem) {
			addGoals(mob, 3, 4, false);
		} else if (mob instanceof EntityEnderman) {
			UniversalAnger anger = new UniversalAnger(mob, false);
			// 1.8.9's endermen always consider whoever they see, and drop them in the next tick, so that no later goal gets its turn.
			mob.targetTasks.taskEntries.add(0, mob.targetTasks.new EntityAITaskEntry(1, anger.new Attack()));
			mob.targetTasks.addTask(4, anger.new Forget());
		} else if (mob instanceof EntityPigZombie) {
			mob.targetTasks.addTask(3, new UniversalAnger(mob, true).new Forget());
		}
	}

	private static void addGoals(final EntityCreature mob, final int attack, final int forget, final boolean tellsOthers) {
		UniversalAnger anger = new UniversalAnger(mob, tellsOthers);
		mob.targetTasks.addTask(attack, anger.new Attack());
		mob.targetTasks.addTask(forget, anger.new Forget());
	}

	/** Returns null for a mob that is not neutral. */
	static UniversalAnger angerOf(final Entity mob) {
		if (mob instanceof EntityCreature) {
			for (EntityAITasks.EntityAITaskEntry entry : ((EntityCreature) mob).targetTasks.taskEntries) {
				if (entry.action instanceof UniversalAnger.Forget) {
					return ((UniversalAnger.Forget) entry.action).anger();
				}
			}
		}
		return null;
	}

	/** 1.8.9's zombie pigmen go on hunting whoever hit them once they are back, until their anger is over. The others forget them anyway. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onDeath(final LivingDeathEvent event) {
		if (event.entity.worldObj.isRemote || !(event.entity instanceof EntityPlayer) || !NewerGameRule.FORGIVE_DEAD_PLAYERS.isOn(event.entity.worldObj)) {
			return;
		}
		EntityPlayer player = (EntityPlayer) event.entity;
		BlockPos pos = new BlockPos(player);
		for (EntityCreature mob : player.worldObj.getEntitiesWithinAABB(EntityCreature.class,
				new AxisAlignedBB(pos, pos.add(1, 1, 1)).expand(RANGE, RANGE_Y, RANGE))) {
			UniversalAnger anger = angerOf(mob);
			if (anger != null && anger.isAt(player)) {
				anger.stop();
				if (mob instanceof EntityPigZombie) {
					((PigmanAngerAccessor) mob).version$setAnger(0);
				}
			}
		}
	}
}
