package com.urntt.version.boat;

import com.urntt.version.VersionMod;
import com.urntt.version.command.team.CollisionRule;
import com.urntt.version.network.BoatPayload;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.water.Waterlogging;
import java.util.List;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * How one newer boat floats and is rowed ({@code AbstractBoat.tick}). Whoever rows it moves it on their client, which tells
 * the server; the server moves the others.
 */
public final class RowedBoat {
	/** The part of the boat's data that says which oars move, which 1.8.9 does not use. */
	public static final int OARS_DATA = 20;
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);

	private static final double GRAVITY = 0.04;
	/** How much of a floating boat is under water. */
	private static final double DRAUGHT = 0.65;
	private static final double RISING_DRAG = 0.75;
	private static final float WATER_DRAG = 0.9F;
	private static final float DIVING_DRAG = 0.45F;
	private static final double DIVING_LIFT = 0.01F;
	private static final double SINKING_IN_FLOW = -7.0E-4;
	/** How far below the surface a boat that falls into water stops, less than its height. */
	private static final double LANDING = 0.101;
	private static final float SOUL_SAND_DRAG = 0.4F;
	/** How far below the feet the block is that slows an entity. */
	private static final double GROUND = 0.500001;
	private static final double SKIN = 0.001;

	private static final float ROWING = 0.04F;
	private static final float ROWING_BACK = 0.005F;
	/** How much one oar pushes the boat. */
	private static final float TURNING = 0.005F;
	private static final float OAR_SPEED = (float) (Math.PI / 8.0);
	/** Where an oar meets the water. */
	private static final double OAR_SOUND = (float) (Math.PI / 4.0);
	private static final float CIRCLE = (float) (Math.PI * 2.0);
	private static final float RADIANS = (float) (Math.PI / 180.0);

	/** After as many ticks under water everyone has to leave the boat. */
	private static final int LONGEST_DIVE = 60;
	/** In as many ticks a client follows what the server tells about a boat. */
	private static final int FOLLOWING_TICKS = 3;
	/** The server moves a boat itself after as many ticks without word from who rows it. */
	private static final int LONGEST_SILENCE = 60;

	/** The square of the largest way in one tick that the server believes. */
	private static final double LONGEST_WAY_SQ = 100.0;
	/** The square of how far a client's boat may be from where the server's is stopped. */
	private static final double LARGEST_ERROR_SQ = 0.0625;
	/** For how many ticks a boat may float in the air: twice as long as players, because it falls half as fast. */
	private static final int LONGEST_FLIGHT = 160;
	private static final double FALLING = -0.03125;

	private final EntityBoat boat;
	private Place place;
	private double waterLevel;
	private float groundDrag;
	/** The vertical speed at the end of the last movement. */
	private double fallSpeed;
	private float turn;
	private int diveTicks;
	private final float[] oars = new float[2];

	private boolean left;
	private boolean right;
	private boolean forwards;
	private boolean backwards;

	private double toX;
	private double toY;
	private double toZ;
	private float toYaw;
	private int followingTicks;

	private Entity rower;
	private int heardTick;
	private double startX;
	private double startY;
	private double startZ;
	private boolean isFlying;
	private int flightTicks;

	public RowedBoat(final EntityBoat boat) {
		this.boat = boat;
	}

	public static RowedBoat of(final EntityBoat boat) {
		return ((RowedEntity) boat).version$rowed();
	}

	/** How far the boat turned in this tick, 0 if it is moved by another side. */
	float turn() {
		return this.turn;
	}

	public boolean isUnderWater() {
		return this.place == Place.UNDER_WATER || this.place == Place.UNDER_FLOW;
	}

	/** Whether nobody can stay in the boat, because it has been under water for too long. */
	public boolean isLost() {
		return this.diveTicks >= LONGEST_DIVE;
	}

	/**
	 * Whether the server leaves the boat to 1.8.9's rules, because whoever rows it has no mod that would move it, or has turned
	 * it off.
	 */
	public boolean isRowedByOldClient() {
		Entity first = this.boat.riddenByEntity;
		if (this.boat.worldObj.isRemote || !(first instanceof EntityPlayer)) {
			this.rower = first;
			return false;
		}
		if (first != this.rower) {
			this.rower = first;
			this.heardTick = this.boat.ticksExisted;
			this.isFlying = false;
		}
		return !(first instanceof EntityPlayerMP) || !VersionNetworking.hasMod((EntityPlayerMP) first)
				|| this.boat.ticksExisted - this.heardTick > LONGEST_SILENCE;
	}

	/** Moves the boat for a tick, instead of {@code EntityBoat.onUpdate}. */
	public void tick() {
		World world = this.boat.worldObj;
		Place before = this.place;
		this.place = this.findPlace();
		this.diveTicks = this.isUnderWater() ? this.diveTicks + 1 : 0;
		if (!world.isRemote && this.isLost()) {
			Boats.empty(this.boat);
		}
		if (this.boat.getTimeSinceHit() > 0) {
			this.boat.setTimeSinceHit(this.boat.getTimeSinceHit() - 1);
		}
		if (this.boat.getDamageTaken() > 0.0F) {
			this.boat.setDamageTaken(this.boat.getDamageTaken() - 1.0F);
		}
		this.boat.onEntityUpdate();

		boolean hasRower = this.boat.riddenByEntity instanceof EntityPlayer;
		if (world.isRemote ? this.isOwn() : !hasRower) {
			if (!hasRower) {
				this.moveOars(false, false);
			}
			this.floatOn(before);
			if (world.isRemote) {
				this.row();
			}
			this.boat.moveEntity(this.boat.motionX, this.boat.motionY, this.boat.motionZ);
			this.slowOnSoulSand();
		} else {
			this.boat.motionX = 0.0;
			this.boat.motionY = 0.0;
			this.boat.motionZ = 0.0;
			this.turn = 0.0F;
			if (world.isRemote) {
				this.followServer();
			} else {
				this.watchRower();
			}
		}
		if (!world.isRemote) {
			this.breakLilyPads();
		}
		this.turnOars();
		this.meetOthers();
	}

	/** Whether this client's player rows the boat. */
	public boolean isOwn() {
		return this.boat.worldObj.isRemote && this.boat.riddenByEntity != null && VersionMod.proxy.isOwnPlayer(this.boat.riddenByEntity);
	}

	// Where the boat is

	private Place findPlace() {
		AxisAlignedBB box = this.boat.getEntityBoundingBox();
		Place under = this.findWaterAbove(box);
		if (under != null) {
			this.waterLevel = box.maxY;
			return under;
		} else if (this.findWaterLevel(box)) {
			return Place.WATER;
		}
		this.groundDrag = this.findGroundDrag(box);
		return this.groundDrag > 0.0F ? Place.LAND : Place.AIR;
	}

	private Place findWaterAbove(final AxisAlignedBB box) {
		double top = box.maxY + SKIN;
		boolean isUnder = false;
		for (BlockPos pos : cells(box.minX, box.maxY, box.minZ, box.maxX, top, box.maxZ)) {
			if (top < pos.getY() + Boats.waterHeight(this.boat.worldObj, pos)) {
				IBlockState state = this.boat.worldObj.getBlockState(pos);
				if (state.getBlock() instanceof BlockLiquid && state.getValue(BlockLiquid.LEVEL) != 0) {
					return Place.UNDER_FLOW;
				}
				isUnder = true;
			}
		}
		return isUnder ? Place.UNDER_WATER : null;
	}

	/** Answers with whether the boat touches the water that it is in the blocks of. */
	private boolean findWaterLevel(final AxisAlignedBB box) {
		boolean isIn = false;
		this.waterLevel = -Double.MAX_VALUE;
		for (BlockPos pos : cells(box.minX, box.minY, box.minZ, box.maxX, box.minY + SKIN, box.maxZ)) {
			double height = Boats.waterHeight(this.boat.worldObj, pos);
			if (height > 0.0) {
				this.waterLevel = Math.max(this.waterLevel, pos.getY() + height);
				isIn |= box.minY < pos.getY() + height;
			}
		}
		return isIn;
	}

	/** The blocks that a box is in; a side that only touches the next block is not in it. */
	private static Iterable<BlockPos> cells(final double minX, final double minY, final double minZ, final double maxX, final double maxY,
			final double maxZ) {
		return BlockPos.getAllInBox(new BlockPos(minX, minY, minZ), new BlockPos(
				MathHelper.ceiling_double_int(maxX) - 1, MathHelper.ceiling_double_int(maxY) - 1, MathHelper.ceiling_double_int(maxZ) - 1));
	}

	/** How much of its speed the boat keeps on what it lies on, the average of the blocks, or 0 above nothing. */
	private float findGroundDrag(final AxisAlignedBB box) {
		AxisAlignedBB below = new AxisAlignedBB(box.minX, box.minY - SKIN, box.minZ, box.maxX, box.minY, box.maxZ);
		float sum = 0.0F;
		int count = 0;
		for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(below.minX, below.minY - 1.0, below.minZ), new BlockPos(below.maxX, below.maxY, below.maxZ))) {
			IBlockState state = this.boat.worldObj.getBlockState(pos);
			if (!(state.getBlock() instanceof BlockLilyPad)
					&& Boats.collisions(this.boat, pos, below).stream().anyMatch(below::intersectsWith)) {
				sum += state.getBlock().slipperiness;
				count++;
			}
		}
		return count == 0 ? 0.0F : sum / count;
	}

	// How it moves

	private void floatOn(final Place before) {
		if (before == Place.AIR && this.place != Place.AIR && this.place != Place.LAND) {
			this.landInWater();
			return;
		}
		double weight = -GRAVITY;
		double lift = 0.0;
		float drag = WATER_DRAG;
		switch (this.place) {
			case WATER:
				lift = (this.waterLevel - this.boat.posY) / this.boat.height;
				break;
			case UNDER_FLOW:
				weight = SINKING_IN_FLOW;
				break;
			case UNDER_WATER:
				lift = DIVING_LIFT;
				drag = DIVING_DRAG;
				break;
			case LAND:
				drag = this.groundDrag;
				break;
			case AIR:
			default:
				break;
		}
		this.boat.motionX *= drag;
		this.boat.motionY += weight;
		this.boat.motionZ *= drag;
		this.turn *= drag;
		if (lift > 0.0) {
			this.boat.motionY = (this.boat.motionY + lift * GRAVITY / DRAUGHT) * RISING_DRAG;
		}
	}

	/** A boat that falls into water stays at its surface. */
	private void landInWater() {
		double rise = this.surfaceAbove() - this.boat.height + LANDING - this.boat.posY;
		if (this.boat.worldObj.getCollidingBoundingBoxes(this.boat, this.boat.getEntityBoundingBox().offset(0.0, rise, 0.0)).isEmpty()) {
			this.boat.setPosition(this.boat.posX, this.boat.posY + rise, this.boat.posZ);
			this.boat.motionY = 0.0;
			this.fallSpeed = 0.0;
		}
		this.place = Place.WATER;
	}

	/** Where the water above the boat ends, as far as it fell in the last tick. */
	private double surfaceAbove() {
		AxisAlignedBB box = this.boat.getEntityBoundingBox();
		int last = MathHelper.ceiling_double_int(box.maxY - this.fallSpeed);
		for (int y = MathHelper.floor_double(box.maxY); y < last; y++) {
			double height = 0.0;
			for (BlockPos pos : cells(box.minX, y, box.minZ, box.maxX, y + 1.0, box.maxZ)) {
				height = Math.max(height, Boats.waterHeight(this.boat.worldObj, pos));
			}
			if (height < 1.0) {
				return y + height;
			}
		}
		return last + 1.0;
	}

	/** Sets what the player who rows the boat wants to do in the next tick. */
	public void steer(final boolean toLeft, final boolean toRight, final boolean goForwards, final boolean goBackwards) {
		this.left = toLeft;
		this.right = toRight;
		this.forwards = goForwards;
		this.backwards = goBackwards;
	}

	private void row() {
		if (this.left) {
			this.turn--;
		}
		if (this.right) {
			this.turn++;
		}
		this.boat.rotationYaw += this.turn;
		float push = 0.0F;
		if (this.left != this.right && !this.forwards && !this.backwards) {
			push = TURNING;
		}
		if (this.forwards) {
			push += ROWING;
		}
		if (this.backwards) {
			push -= ROWING_BACK;
		}
		float heading = Boats.heading(this.boat) * RADIANS;
		this.boat.motionX -= MathHelper.sin(heading) * push;
		this.boat.motionZ += MathHelper.cos(heading) * push;
		this.moveOars(this.right && !this.left || this.forwards, this.left && !this.right || this.forwards);
	}

	/** Called when the boat has moved vertically, instead of {@code EntityBoat.updateFallState}: no fall breaks it. */
	public void onFell(final boolean isOnGround) {
		this.fallSpeed = this.boat.motionY;
		if (isOnGround) {
			this.boat.fallDistance = 0.0F;
		}
	}

	private void slowOnSoulSand() {
		BlockPos feet = new BlockPos(this.boat);
		World world = this.boat.worldObj;
		if (world.getBlockState(feet).getBlock() == Blocks.soul_sand || Waterlogging.fluidAt(world, feet).getBlock().getMaterial() != Material.water
				&& world.getBlockState(new BlockPos(this.boat.posX, this.boat.posY - GROUND, this.boat.posZ)).getBlock() == Blocks.soul_sand) {
			this.boat.motionX *= SOUL_SAND_DRAG;
			this.boat.motionZ *= SOUL_SAND_DRAG;
		}
	}

	private void breakLilyPads() {
		AxisAlignedBB box = this.boat.getEntityBoundingBox();
		AxisAlignedBB way = box.union(box.offset(this.boat.prevPosX - this.boat.posX, this.boat.prevPosY - this.boat.posY,
				this.boat.prevPosZ - this.boat.posZ)).contract(SKIN, SKIN, SKIN);
		for (BlockPos pos : cells(way.minX, way.minY, way.minZ, way.maxX, way.maxY, way.maxZ)) {
			if (this.boat.worldObj.getBlockState(pos).getBlock() instanceof BlockLilyPad) {
				this.boat.worldObj.destroyBlock(pos, true);
			}
		}
	}

	private void meetOthers() {
		World world = this.boat.worldObj;
		boolean takesMobs = !world.isRemote && !(this.boat.riddenByEntity instanceof EntityPlayer);
		List<Entity> others = world.getEntitiesWithinAABBExcludingEntity(this.boat, this.boat.getEntityBoundingBox().expand(0.2F, -0.01F, 0.2F));
		for (Entity other : others) {
			// A client only pushes its own player.
			if (other.canBePushed() && (!world.isRemote || VersionMod.proxy.isOwnPlayer(other)) && CollisionRule.allows(this.boat, other)
					&& !(takesMobs && canTake(other) && Boats.enter(other, this.boat))) {
				this.boat.applyEntityCollision(other);
			}
		}
	}

	private static boolean canTake(final Entity entity) {
		return entity instanceof EntityLivingBase && !(entity instanceof EntityPlayer) && !(entity instanceof EntityWaterMob)
				&& !(entity instanceof EntityGuardian && ((EntityGuardian) entity).isElder())
				&& entity.width < Boats.WIDTH && entity.ridingEntity == null && entity.riddenByEntity == null;
	}

	// The oars

	private void moveOars(final boolean leftMoves, final boolean rightMoves) {
		this.boat.getDataWatcher().updateObject(OARS_DATA, (byte) ((leftMoves ? 1 : 0) | (rightMoves ? 2 : 0)));
	}

	private boolean isMoving(final int oar) {
		return this.boat.riddenByEntity instanceof EntityPlayer && (this.boat.getDataWatcher().getWatchableObjectByte(OARS_DATA) & 1 << oar) != 0;
	}

	private void turnOars() {
		for (int oar = 0; oar < this.oars.length; oar++) {
			if (!this.isMoving(oar)) {
				this.oars[oar] = 0.0F;
				continue;
			}
			if (this.boat.worldObj.isRemote && this.place != Place.AIR && this.oars[oar] % CIRCLE <= OAR_SOUND
					&& (this.oars[oar] + OAR_SPEED) % CIRCLE >= OAR_SOUND) {
				float heading = Boats.heading(this.boat) * RADIANS;
				int side = oar == 0 ? 1 : -1;
				VersionMod.proxy.playOar(this.place != Place.LAND, this.boat.posX + MathHelper.cos(heading) * side, this.boat.posY,
						this.boat.posZ + MathHelper.sin(heading) * side);
			}
			this.oars[oar] += OAR_SPEED;
		}
	}

	/** Where the left oar, 0, or the right one, 1, is in its circle; it rests at 0. */
	public float oar(final int oar, final float partialTicks) {
		return this.isMoving(oar) ? this.oars[oar] - OAR_SPEED * (1.0F - partialTicks) : 0.0F;
	}

	// What the sides tell each other

	/** The server told the client where the boat is. */
	public void follow(final double x, final double y, final double z, final float yaw) {
		if (!this.isOwn()) {
			this.toX = x;
			this.toY = y;
			this.toZ = z;
			this.toYaw = yaw;
			this.followingTicks = FOLLOWING_TICKS;
		}
	}

	private void followServer() {
		if (this.followingTicks > 0) {
			float part = 1.0F / this.followingTicks;
			this.boat.rotationYaw += MathHelper.wrapAngleTo180_float(this.toYaw - this.boat.rotationYaw) * part;
			this.boat.setPosition(this.boat.posX + (this.toX - this.boat.posX) * part, this.boat.posY + (this.toY - this.boat.posY) * part,
					this.boat.posZ + (this.toZ - this.boat.posZ) * part);
			this.followingTicks--;
		}
	}

	/** What the boat's rower tells the server at the end of a tick, or the server if it does not believe them. */
	public BoatPayload describe() {
		return new BoatPayload(this.boat.posX, this.boat.posY, this.boat.posZ, this.boat.rotationYaw, this.isMoving(0), this.isMoving(1));
	}

	/** The server does not believe the client's player where the boat is. */
	public void onCorrected(final BoatPayload told) {
		this.boat.setPositionAndRotation(told.x(), told.y(), told.z(), told.yaw(), 0.0F);
	}

	/** Remembers where the boat is before its rower's next movements. */
	private void watchRower() {
		this.startX = this.boat.posX;
		this.startY = this.boat.posY;
		this.startZ = this.boat.posZ;
		this.flightTicks = this.isFlying ? this.flightTicks + 1 : 0;
		if (this.flightTicks > LONGEST_FLIGHT && this.boat.riddenByEntity instanceof EntityPlayerMP) {
			LOGGER.warn("{} was kicked for floating a boat too long!", this.boat.riddenByEntity.getName());
			((EntityPlayerMP) this.boat.riddenByEntity).playerNetServerHandler.kickPlayerFromServer("Flying is not enabled on this server");
		}
	}

	/** Moves the server's boat to where {@code player}, who rows it, says it is, as far as that can be. */
	public void onRowed(final EntityPlayerMP player, final BoatPayload told) {
		this.heardTick = this.boat.ticksExisted;
		double wayX = told.x() - this.startX;
		double wayY = told.y() - this.startY;
		double wayZ = told.z() - this.startZ;
		if (wayX * wayX + wayY * wayY + wayZ * wayZ > LONGEST_WAY_SQ && !player.getName().equals(player.mcServer.getServerOwner())) {
			LOGGER.warn("The boat of {} moved too quickly! {},{},{}", player.getName(), wayX, wayY, wayZ);
			VersionNetworking.sendBoat(player, this.describe());
			return;
		}
		double oldX = this.boat.posX;
		double oldY = this.boat.posY;
		double oldZ = this.boat.posZ;
		AxisAlignedBB oldBox = this.boat.getEntityBoundingBox();
		double rise = told.y() - oldY;
		boolean wasOnGround = this.boat.onGround;
		this.boat.moveEntity(told.x() - oldX, rise, told.z() - oldZ);
		double errorX = told.x() - this.boat.posX;
		double errorZ = told.z() - this.boat.posZ;
		boolean isWrong = errorX * errorX + errorZ * errorZ > LARGEST_ERROR_SQ;
		if (isWrong) {
			LOGGER.warn("The boat of {} moved wrongly!", player.getName());
		}
		this.boat.setPosition(told.x(), told.y(), told.z());
		if (isWrong && this.isFree(oldBox) || this.entersBlock(oldBox)) {
			this.boat.setPosition(oldX, oldY, oldZ);
			VersionNetworking.sendBoat(player, this.describe());
			return;
		}
		this.boat.setPositionAndRotation(told.x(), told.y(), told.z(), told.yaw(), 0.0F);
		this.boat.isAirBorne = true;
		this.moveOars(told.movesLeftOar(), told.movesRightOar());
		this.isFlying = rise >= FALLING && !wasOnGround && !player.mcServer.isFlightAllowed() && !this.boat.worldObj.checkBlockCollision(
				oldBox.offset(told.x() - oldX, told.y() - oldY, told.z() - oldZ).expand(0.0625, 0.0625, 0.0625).addCoord(0.0, -0.55, 0.0));
	}

	private boolean isFree(final AxisAlignedBB box) {
		return this.boat.worldObj.getCollidingBoundingBoxes(this.boat, box.contract(SKIN, SKIN, SKIN)).isEmpty();
	}

	/** Whether the boat is in something now that it was not in before. */
	private boolean entersBlock(final AxisAlignedBB oldBox) {
		return this.boat.worldObj.getCollidingBoundingBoxes(this.boat, this.boat.getEntityBoundingBox().contract(SKIN, SKIN, SKIN)).stream()
				.anyMatch(box -> !box.intersectsWith(oldBox.contract(SKIN, SKIN, SKIN)));
	}

	/** Where a boat can be. */
	private enum Place {
		WATER,
		UNDER_WATER,
		/** Under flowing water, which does not lift it. */
		UNDER_FLOW,
		LAND,
		AIR
	}
}
