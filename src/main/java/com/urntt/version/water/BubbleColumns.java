package com.urntt.version.water;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.boat.ColumnBoat;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.water.ArrowInGroundAccessor;
import com.urntt.version.world.WorldHeights;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * {@link Features#BUBBLE_COLUMNS}: the water above soul sand lifts what is in it ({@code BubbleColumnBlock}), and the water
 * above a block that pulls, such as version-extra's magma block, draws it down. There is no block for it here: a column is
 * wherever still water reaches down to such a block, so the world stays as it is without the mod.
 */
public final class BubbleColumns {
	/** Where a column takes what is in it. */
	public enum Flow {
		UP, DOWN
	}

	/** The blocks that other mods' columns go down to. */
	private static final Set<Block> PULLING = new HashSet<>();

	private static final double SKIN = 1.0E-5;
	/** An entity that goes further than this in a tick is also moved by what it passes on the way. */
	private static final double FAR = 0.99999;
	private static final double STEP = 0.25;
	/** Further than this, it did not go there itself. */
	private static final double FARTHEST = 16.0;

	private static final double LIFT = 0.06;
	private static final double LIFT_AT_TOP = 0.1;
	private static final double PULL = 0.03;
	private static final double FASTEST_UP = 0.7;
	private static final double FASTEST_UP_AT_TOP = 1.8;
	private static final double FASTEST_DOWN = -0.3;
	private static final double FASTEST_DOWN_AT_TOP = -0.9;

	private BubbleColumns() {
	}

	/** For the mod that {@code block} is from: the water above it pulls down. */
	public static void addPulling(final Block block) {
		PULLING.add(block);
	}

	public static boolean isNewer(final World world) {
		return VersionRules.version(Features.BUBBLE_COLUMNS, world) == GameVersion.V26_4_1;
	}

	/** Where the column takes what is at {@code pos}, or {@code null} if there is none, whatever the feature is set to. */
	public static Flow at(final World world, final BlockPos pos) {
		BlockPos below = pos;
		for (int bottom = WorldHeights.bottom(world); below.getY() >= bottom && isStill(world, below); below = below.down()) {
			if (!isStill(world, below.down())) {
				return above(world.getBlockState(below.down()).getBlock());
			}
		}
		return null;
	}

	private static Flow above(final Block block) {
		if (block == Blocks.soul_sand) {
			return Flow.UP;
		}
		return PULLING.contains(block) ? Flow.DOWN : null;
	}

	/** Whether there is a whole block of water that does not flow. Other blocks with water in them end a column. */
	private static boolean isStill(final World world, final BlockPos pos) {
		if (!world.isBlockLoaded(pos)) {
			return false;
		}
		IBlockState state = world.getBlockState(pos);
		return (state.getBlock() == Blocks.water || state.getBlock() == Blocks.flowing_water) && state.getValue(BlockLiquid.LEVEL) == 0;
	}

	/** Whether {@code entity} has its eyes in a column, where everyone can breathe. */
	public static boolean canBreathe(final EntityLivingBase entity) {
		return isNewer(entity.worldObj)
				&& at(entity.worldObj, new BlockPos(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ)) != null;
	}

	/** Called before the first tick of an entity: what is thrown in a column is moved at once. */
	public static void onFirstTick(final Entity entity) {
		if (entity instanceof EntityThrowable && isNewer(entity.worldObj)) {
			touch(entity, entity.getEntityBoundingBox(), 0.0);
		}
	}

	/** Called after each tick of an entity that rides nothing ({@code Entity.applyEffectsFromBlocks}). */
	public static void onTicked(final Entity entity) {
		World world = entity.worldObj;
		if (entity.isDead || entity.noClip && entity instanceof EntityPlayer || entity instanceof EntityHanging || !isNewer(world)) {
			if (entity instanceof EntityBoat) {
				ColumnBoat.of((EntityBoat) entity).leave();
			}
			return;
		}
		double x = entity.posX - entity.lastTickPosX;
		double y = entity.posY - entity.lastTickPosY;
		double z = entity.posZ - entity.lastTickPosZ;
		AxisAlignedBB end = entity.getEntityBoundingBox();
		double way = Math.sqrt(x * x + y * y + z * z);
		if (way > FAR && way < FARTHEST) {
			pass(entity, end, x, y, z, way);
		}
		touch(entity, end, y);
		if (entity instanceof EntityBoat) {
			// The newer game does this twice for boats.
			touch(entity, end, y);
			ColumnBoat.of((EntityBoat) entity).tick();
		}
	}

	/** Lets the columns on the way act on an entity that is too fast to be in each of them at the end of a tick. */
	private static void pass(final Entity entity, final AxisAlignedBB end, final double x, final double y, final double z, final double way) {
		Set<BlockPos> atEnd = cells(end, true);
		Set<BlockPos> passed = new LinkedHashSet<>();
		int steps = MathHelper.ceiling_double_int(way / STEP);
		for (int step = steps; step > 0; step--) {
			double back = -(double) step / steps;
			passed.addAll(cells(end.offset(x * back, y * back, z * back), y >= 0.0));
		}
		passed.removeAll(atEnd);
		passed.forEach(pos -> touch(entity, pos));
	}

	private static void touch(final Entity entity, final AxisAlignedBB box, final double y) {
		cells(box, y >= 0.0).forEach(pos -> touch(entity, pos));
	}

	/** The blocks that {@code box} is in, in the order in which whoever goes up or down comes to them. */
	private static Set<BlockPos> cells(final AxisAlignedBB box, final boolean isUpwards) {
		Set<BlockPos> cells = new LinkedHashSet<>();
		int bottom = MathHelper.floor_double(box.minY + SKIN);
		int top = MathHelper.floor_double(box.maxY - SKIN);
		for (int x = MathHelper.floor_double(box.minX + SKIN); x <= MathHelper.floor_double(box.maxX - SKIN); x++) {
			for (int z = MathHelper.floor_double(box.minZ + SKIN); z <= MathHelper.floor_double(box.maxZ - SKIN); z++) {
				for (int height = 0; height <= top - bottom; height++) {
					cells.add(new BlockPos(x, isUpwards ? bottom + height : top - height, z));
				}
			}
		}
		return cells;
	}

	private static void touch(final Entity entity, final BlockPos pos) {
		World world = entity.worldObj;
		Flow flow = at(world, pos);
		if (flow == null || entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying
				|| entity instanceof EntityArrow && ((ArrowInGroundAccessor) entity).version$isInGround()) {
			return;
		}
		boolean isAtTop = isOpen(world, pos.up());
		if (isAtTop && entity instanceof EntityBoat) {
			ColumnBoat.of((EntityBoat) entity).onTop(flow);
			return;
		}
		if (isAtTop && !(isProjectile(entity) && world.isRemote)) {
			splash(world, pos);
		}
		if (isProjectile(entity)) {
			entity.motionY += flow == Flow.DOWN ? -PULL : isAtTop ? LIFT_AT_TOP : LIFT;
		} else if (isMovedHere(entity)) {
			entity.motionY = speed(flow, isAtTop, entity.motionY);
		}
		if (!isAtTop) {
			entity.fallDistance = 0.0F;
		}
	}

	private static double speed(final Flow flow, final boolean isAtTop, final double before) {
		if (flow == Flow.DOWN) {
			return Math.max(isAtTop ? FASTEST_DOWN_AT_TOP : FASTEST_DOWN, before - PULL);
		}
		return isAtTop ? Math.min(FASTEST_UP_AT_TOP, before + LIFT_AT_TOP) : Math.min(FASTEST_UP, before + LIFT);
	}

	/** Whether nothing is there, not even water. */
	private static boolean isOpen(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		return !state.getBlock().getMaterial().isLiquid() && !Waterlogging.isIn(world, pos)
				&& state.getBlock().getCollisionBoundingBox(world, pos, state) == null;
	}

	/** Ender pearls are moved as everything else, unlike other projectiles. */
	private static boolean isProjectile(final Entity entity) {
		return (entity instanceof IProjectile || entity instanceof EntityFireball || entity instanceof EntityFishHook
				|| entity instanceof EntityFireworkRocket) && !(entity instanceof EntityEnderPearl);
	}

	/** Whether this side moves {@code entity}: players move themselves, the server moves mobs, and both sides everything else. */
	private static boolean isMovedHere(final Entity entity) {
		if (entity instanceof EntityPlayer) {
			return entity.worldObj.isRemote && VersionMod.proxy.isOwnPlayer(entity);
		} else if (entity instanceof EntityBoat) {
			return ColumnBoat.of((EntityBoat) entity).isMovedHere();
		}
		return !(entity instanceof EntityLivingBase) || !entity.worldObj.isRemote;
	}

	/** Shows every player how {@code pos}, the top of a column, splashes. */
	private static void splash(final World world, final BlockPos pos) {
		if (world instanceof WorldServer) {
			for (int i = 0; i < 2; i++) {
				((WorldServer) world).spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + world.rand.nextDouble(), pos.getY() + 1.0,
						pos.getZ() + world.rand.nextDouble(), 1, 0.0, 0.0, 0.0, 1.0);
				((WorldServer) world).spawnParticle(EnumParticleTypes.WATER_BUBBLE, pos.getX() + world.rand.nextDouble(), pos.getY() + 1.0,
						pos.getZ() + world.rand.nextDouble(), 1, 0.0, 0.01, 0.0, 0.2);
			}
		}
	}
}
