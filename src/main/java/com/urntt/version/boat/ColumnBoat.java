package com.urntt.version.boat;

import com.urntt.version.feature.Features;
import com.urntt.version.water.BubbleColumns.Flow;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * {@link Features#BUBBLE_COLUMNS} for one boat ({@code AbstractBoat.tickBubbleColumn}): at the top of a column it rocks for
 * three seconds, and then it is thrown up, or sinks without its passengers.
 */
public final class ColumnBoat {
	/** The part of the boat's data that says whether it rocks, which 1.8.9 does not use. */
	public static final int ROCKING_DATA = 21;
	/** What the server tells about a boat that sinks or is thrown, as 26.4.1 does; 1.8.9 does nothing then. */
	private static final byte SINKS = 71;
	private static final byte IS_THROWN = 72;

	private static final int ROCKING_TICKS = 60;
	private static final double SINKING = 0.7;
	private static final double THROWING = 0.6;
	/** The sound and the splash come as often as once in this many times. */
	private static final int SPLASHES = 100;
	private static final float MOST_ROCKING = 10.0F;
	private static final float ROCKING_SPEED = 0.5F;
	private static final float MORE_ROCKING = 0.05F;
	private static final float LESS_ROCKING = 0.1F;

	private final EntityBoat boat;
	private Flow flow;
	private boolean isOnTop;
	private int ticksLeft;

	private float strength;
	private float angle;
	private float lastAngle;

	public ColumnBoat(final EntityBoat boat) {
		this.boat = boat;
	}

	public static ColumnBoat of(final EntityBoat boat) {
		return ((RowedEntity) boat).version$column();
	}

	/** Called when the boat is at the top of a column. */
	public void onTop(final Flow columns) {
		World world = this.boat.worldObj;
		if (!world.isRemote) {
			this.isOnTop = true;
			this.flow = columns;
			if (this.ticksLeft == 0) {
				this.ticksLeft = ROCKING_TICKS;
			}
		} else if (!RowedBoat.of(this.boat).isUnderWater() && world.rand.nextInt(SPLASHES) == 0) {
			world.playSound(this.boat.posX, this.boat.posY, this.boat.posZ, "game.neutral.swim.splash", 1.0F, 0.8F + 0.4F * world.rand.nextFloat(), false);
			world.spawnParticle(EnumParticleTypes.WATER_SPLASH, this.boat.posX + world.rand.nextFloat(), this.boat.posY + 0.7,
					this.boat.posZ + world.rand.nextFloat(), 0.0, 0.0, 0.0);
		}
	}

	/** Called in each tick, after {@link #onTop}. */
	public void tick() {
		if (this.boat.worldObj.isRemote) {
			this.strength = MathHelper.clamp_float(this.strength + (this.isRocking() ? MORE_ROCKING : -LESS_ROCKING), 0.0F, 1.0F);
			this.lastAngle = this.angle;
			this.angle = MOST_ROCKING * MathHelper.sin(ROCKING_SPEED * this.boat.ticksExisted) * this.strength;
			return;
		}
		if (!this.isOnTop) {
			this.ticksLeft = 0;
		} else if (--this.ticksLeft == 0) {
			if (this.flow == Flow.DOWN) {
				Boats.empty(this.boat);
			}
			this.boat.worldObj.setEntityState(this.boat, this.flow == Flow.DOWN ? SINKS : IS_THROWN);
			this.leaveTop(this.flow);
		}
		this.isOnTop = false;
		this.setRocking(this.ticksLeft > 0);
	}

	/** Called instead of {@link #tick} where there are no columns. */
	public void leave() {
		this.ticksLeft = 0;
		this.strength = 0.0F;
		this.angle = 0.0F;
		this.lastAngle = 0.0F;
		if (!this.boat.worldObj.isRemote) {
			this.setRocking(false);
		}
	}

	/** Called on a client when the server tells {@code status} about the boat. */
	public void onStatus(final byte status) {
		if (status == SINKS || status == IS_THROWN) {
			this.leaveTop(status == SINKS ? Flow.DOWN : Flow.UP);
		}
	}

	private void leaveTop(final Flow way) {
		if (!this.isMovedHere()) {
			return;
		}
		if (way == Flow.DOWN) {
			this.boat.motionY -= SINKING;
		} else {
			this.boat.motionY = THROWING;
		}
	}

	/** Whether this side moves the boat: the client of whoever rows a newer one, and the server all others. */
	public boolean isMovedHere() {
		World world = this.boat.worldObj;
		RowedBoat rowed = RowedBoat.of(this.boat);
		if (world.isRemote) {
			return Boats.isNewer(world) && rowed.isOwn();
		}
		return !Boats.isNewer(world) || !(this.boat.riddenByEntity instanceof EntityPlayer) || rowed.isRowedByOldClient();
	}

	private boolean isRocking() {
		return this.boat.getDataWatcher().getWatchableObjectByte(ROCKING_DATA) != 0;
	}

	private void setRocking(final boolean isRocking) {
		this.boat.getDataWatcher().updateObject(ROCKING_DATA, (byte) (isRocking ? 1 : 0));
	}

	/** By how many degrees the boat leans, or 0 under water. */
	public float angle(final float partialTicks) {
		return RowedBoat.of(this.boat).isUnderWater() ? 0.0F : this.lastAngle + (this.angle - this.lastAngle) * partialTicks;
	}
}
