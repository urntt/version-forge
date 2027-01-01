package com.urntt.version.gamerule;

import com.urntt.version.mixin.gamerule.PigmanAngerAccessor;
import java.util.UUID;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

/**
 * How angry one neutral mob is at players in general, while {@link NewerGameRule#UNIVERSAL_ANGER} is on. A mob that a player
 * hurts then forgets who it was and attacks the next player it sees, and stays with that one. Zombie pigmen keep count
 * themselves, as they do in 1.8.9.
 */
final class UniversalAnger {
	/** In ticks ({@code TimeUtil.rangeOfSeconds(20, 39)}). */
	private static final int SHORTEST = 400;
	private static final int LONGEST = 780;
	private static final int LONGEST_PIGMAN_SOUND_DELAY = 40;
	private static final int CHANCE = 10;
	private static final double TELLING_HEIGHT = 10.0;

	private final EntityCreature mob;
	private final boolean tellsOthers;
	/** The world's time at which the mob calms down. */
	private long end;
	/** The player it has chosen, or null. */
	private UUID target;

	UniversalAnger(final EntityCreature mob, final boolean tellsOthers) {
		this.mob = mob;
		this.tellsOthers = tellsOthers;
	}

	private void start() {
		this.stop();
		if (this.mob instanceof EntityPigZombie) {
			PigmanAngerAccessor pigman = (PigmanAngerAccessor) this.mob;
			pigman.version$setAnger(this.duration());
			pigman.version$setSoundDelay(this.mob.getRNG().nextInt(LONGEST_PIGMAN_SOUND_DELAY));
		} else {
			this.goOn();
		}
	}

	private void goOn() {
		this.end = this.mob.worldObj.getTotalWorldTime() + this.duration();
	}

	private int duration() {
		return SHORTEST + this.mob.getRNG().nextInt(LONGEST - SHORTEST + 1);
	}

	/** Whether the mob is after {@code player}, or would be as soon as it saw them. */
	boolean isAt(final EntityPlayer player) {
		EntityLivingBase attacked = this.mob.getAttackTarget();
		if (attacked != null) {
			return attacked == player;
		}
		UUID remembered = this.mob instanceof EntityPigZombie ? ((PigmanAngerAccessor) this.mob).version$getAngerTarget() : this.target;
		return player.getUniqueID().equals(remembered);
	}

	void stop() {
		this.mob.setRevengeTarget(null);
		this.mob.setAttackTarget(null);
		this.target = null;
		this.end = 0L;
		if (this.mob instanceof EntityPigZombie) {
			((PigmanAngerAccessor) this.mob).version$setAngerTarget(null);
		}
	}

	private boolean isRuleOn() {
		return NewerGameRule.UNIVERSAL_ANGER.isOn(this.mob.worldObj);
	}

	/** {@code ResetUniversalAngerTargetGoal}: forgets who it was, and lets others of its kind get angry, too. */
	final class Forget extends EntityAIBase {
		private int lastHurt;

		UniversalAnger anger() {
			return UniversalAnger.this;
		}

		@Override
		public boolean shouldExecute() {
			EntityCreature mob = UniversalAnger.this.mob;
			return mob.getAITarget() instanceof EntityPlayer && mob.getRevengeTimer() > this.lastHurt && UniversalAnger.this.isRuleOn();
		}

		@Override
		public void startExecuting() {
			EntityCreature mob = UniversalAnger.this.mob;
			this.lastHurt = mob.getRevengeTimer();
			UniversalAnger.this.start();
			if (UniversalAnger.this.tellsOthers) {
				double range = mob.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue();
				AxisAlignedBB near = new AxisAlignedBB(mob.posX, mob.posY, mob.posZ, mob.posX + 1.0, mob.posY + 1.0, mob.posZ + 1.0)
						.expand(range, TELLING_HEIGHT, range);
				for (EntityCreature other : mob.worldObj.getEntitiesWithinAABB(mob.getClass(), near)) {
					UniversalAnger anger = NeutralMobs.angerOf(other);
					if (other != mob && anger != null) {
						anger.start();
					}
				}
			}
		}
	}

	/** {@code NearestAttackableTargetGoal} with {@code isAngryAt}. */
	final class Attack extends EntityAINearestAttackableTarget<EntityPlayer> {
		Attack() {
			// Endermen look for a player all the time, and the others now and then.
			super(UniversalAnger.this.mob, EntityPlayer.class, UniversalAnger.this.mob instanceof EntityEnderman ? 0 : CHANCE, true, false,
					player -> UniversalAnger.this.target == null || UniversalAnger.this.target.equals(player.getUniqueID()));
		}

		@Override
		public boolean shouldExecute() {
			return UniversalAnger.this.end > this.taskOwner.worldObj.getTotalWorldTime() && UniversalAnger.this.isRuleOn() && super.shouldExecute();
		}

		@Override
		public void startExecuting() {
			UniversalAnger.this.target = this.targetEntity.getUniqueID();
			super.startExecuting();
			this.scream(true);
		}

		@Override
		public void resetTask() {
			super.resetTask();
			this.scream(false);
		}

		private void scream(final boolean isScreaming) {
			if (this.taskOwner instanceof EntityEnderman) {
				((EntityEnderman) this.taskOwner).setScreaming(isScreaming);
			}
		}

		@Override
		public void updateTask() {
			UniversalAnger.this.goOn();
		}
	}
}
