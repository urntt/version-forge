package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.boat.Boats;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.water.Waterlogging;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;

/**
 * The blocks of a fluid that a player touches, by the rule {@link Features#FLUID_BOX} follows on their side, and what they do
 * to the player: how deep the fluid is, and where its current pushes.
 *
 * <p>In 26.4.1 ({@code EntityFluidInteraction.update}), the whole box touches every fluid that reaches above the feet. In
 * 1.8.9, the box is shrunk by 0.4 blocks at the top and the bottom, for lava also by 0.1 at the sides, and touches a block
 * however low the fluid in it is.
 */
public final class FluidContact {
	/** Up to this depth, 26.4.1 takes shallow fluids for something to stand in. */
	private static final double SHALLOW = 0.4;
	/** How much the box is shrunk on every side: in both versions for water, only in 26.4.1 for lava. */
	private static final double MARGIN = 0.001;
	private static final double VANILLA_HEIGHT_MARGIN = -0.4F;
	private static final double VANILLA_LAVA_MARGIN = -0.1F;
	/** How hard water pushes per tick, in all versions. */
	private static final double WATER_PUSH = 0.014;
	private static final double WEAKEST_SQUARED = 1.0E-5F;
	/** The number of levels of a fluid, of which a source and a falling fluid fill all but one. */
	private static final float LEVELS = 9.0F;
	private static final int SOURCE_LEVEL = 8;

	private final Entity player;
	/** The blocks in the order 26.4.1 goes through them, each with how far those up to it reach above the feet at most. */
	private final Map<BlockPos, Double> depths = new LinkedHashMap<>();
	private double depth;

	private FluidContact(final Entity player) {
		this.player = player;
	}

	public static FluidContact of(final Entity player, final Material fluid) {
		FluidContact contact = new FluidContact(player);
		AxisAlignedBB box = player.getEntityBoundingBox();
		if (VersionRules.version(Features.FLUID_BOX, player) == GameVersion.V26_4_1) {
			contact.touch(aboveBoat(player, box.contract(MARGIN, MARGIN, MARGIN)), fluid, false);
		} else if (fluid == Material.lava) {
			contact.touch(box.expand(VANILLA_LAVA_MARGIN, VANILLA_HEIGHT_MARGIN, VANILLA_LAVA_MARGIN), fluid, true);
		} else if (!Boats.keepDry(player)) {
			contact.touch(box.expand(0.0, VANILLA_HEIGHT_MARGIN, 0.0).contract(MARGIN, MARGIN, MARGIN), fluid, true);
		}
		return contact;
	}

	/** What of the box is above the boat that carries the player, which keeps the rest dry while it floats. */
	private static AxisAlignedBB aboveBoat(final Entity player, final AxisAlignedBB box) {
		Entity vehicle = Boats.vehicle(player);
		if (!(vehicle instanceof EntityBoat)) {
			return box;
		}
		AxisAlignedBB boat = vehicle.getEntityBoundingBox();
		AxisAlignedBB surface = new AxisAlignedBB(boat.minX, boat.maxY, boat.minZ, boat.maxX, boat.maxY + MARGIN, boat.maxZ);
		for (BlockPos pos : BlockPos.getAllInBox(first(surface), last(surface))) {
			IBlockState state = Waterlogging.fluidAt(player.worldObj, pos);
			if (state.getBlock().getMaterial() == Material.water
					&& surface.maxY < pos.getY() + height(player.worldObj, pos, state, Material.water)) {
				return box;
			}
		}
		return new AxisAlignedBB(box.minX, Math.min(Math.max(box.minY, boat.maxY), box.maxY), box.minZ, box.maxX, box.maxY, box.maxZ);
	}

	/** The first of the blocks {@code box} reaches into. */
	private static BlockPos first(final AxisAlignedBB box) {
		return new BlockPos(box.minX, box.minY, box.minZ);
	}

	/** The last of the blocks {@code box} reaches into. */
	private static BlockPos last(final AxisAlignedBB box) {
		return new BlockPos(MathHelper.ceiling_double_int(box.maxX) - 1, MathHelper.ceiling_double_int(box.maxY) - 1,
				MathHelper.ceiling_double_int(box.maxZ) - 1);
	}

	private void touch(final AxisAlignedBB box, final Material fluid, final boolean atAnyHeight) {
		World world = this.player.worldObj;
		BlockPos from = first(box);
		BlockPos to = last(box);
		if (!world.isAreaLoaded(from, to)) {
			return;
		}
		double feet = this.player.getEntityBoundingBox().minY;
		for (int x = from.getX(); x <= to.getX(); x++) {
			for (int y = from.getY(); y <= to.getY(); y++) {
				for (int z = from.getZ(); z <= to.getZ(); z++) {
					BlockPos pos = new BlockPos(x, y, z);
					IBlockState state = Waterlogging.fluidAt(world, pos);
					if (state.getBlock().getMaterial() != fluid) {
						continue;
					}
					double top = y + height(world, pos, state, fluid);
					if (atAnyHeight || top >= box.minY) {
						this.depth = Math.max(this.depth, top - feet);
						this.depths.put(pos, this.depth);
					}
				}
			}
		}
	}

	/** How much of its block a fluid fills: all of it below more of the same fluid. */
	public static double height(final World world, final BlockPos pos, final IBlockState state, final Material fluid) {
		Block block = state.getBlock();
		if (Waterlogging.fluidAt(world, pos.up()).getBlock().getMaterial() == fluid) {
			return 1.0;
		} else if (block instanceof BlockLiquid) {
			int level = state.getValue(BlockLiquid.LEVEL);
			return (level >= SOURCE_LEVEL ? SOURCE_LEVEL : SOURCE_LEVEL - level) / LEVELS;
		}
		return block instanceof IFluidBlock ? Math.abs(((IFluidBlock) block).getFilledPercentage(world, pos)) : 1.0;
	}

	/** Whether a player's eyes are in water as 26.4.1 sees it: not between the surface and the top of the highest block of it. */
	public static boolean areEyesInWater(final Entity player) {
		World world = player.worldObj;
		double eyes = player.posY + player.getEyeHeight();
		BlockPos pos = new BlockPos(player.posX, eyes, player.posZ);
		IBlockState state = Waterlogging.fluidAt(world, pos);
		if (state.getBlock().getMaterial() != Material.water) {
			return false;
		}
		boolean isCovered = Waterlogging.isSource(world, pos) && world.isSideSolid(pos.up(), EnumFacing.DOWN);
		return isCovered || eyes <= pos.getY() + height(world, pos, state, Material.water);
	}

	public boolean isInside() {
		return !this.depths.isEmpty();
	}

	/** Whether the fluid is so shallow that 26.4.1 lets a player who stands in it jump, and slows them less in lava. */
	public boolean isShallow() {
		return this.depth <= SHALLOW;
	}

	/** 1.8.9's push by water: always the whole one, in the direction of the sum of the currents. */
	public Vec3 fullPush() {
		double x = 0.0;
		double y = 0.0;
		double z = 0.0;
		for (BlockPos pos : this.depths.keySet()) {
			Vec3 flow = this.flow(pos);
			x += flow.xCoord;
			y += flow.yCoord;
			z += flow.zCoord;
		}
		return scale(new Vec3(x, y, z).normalize(), WATER_PUSH);
	}

	/** 26.4.1's push by water: along the average of the currents, in which shallow ones count less. */
	public Vec3 averagePush() {
		return this.averagePush(WATER_PUSH);
	}

	/** 26.4.1's push by a fluid whose whole push is {@code strength}. */
	public Vec3 averagePush(final double strength) {
		double x = 0.0;
		double y = 0.0;
		double z = 0.0;
		for (Map.Entry<BlockPos, Double> block : this.depths.entrySet()) {
			Vec3 flow = this.flow(block.getKey());
			double weight = block.getValue() < SHALLOW ? block.getValue() : 1.0;
			x += flow.xCoord * weight;
			y += flow.yCoord * weight;
			z += flow.zCoord * weight;
		}
		boolean still = x * x + y * y + z * z < WEAKEST_SQUARED;
		return still ? new Vec3(0.0, 0.0, 0.0) : scale(new Vec3(x, y, z), strength / this.depths.size());
	}

	/** The direction of the current in a block, with the length 1 or 0. */
	private Vec3 flow(final BlockPos pos) {
		World world = this.player.worldObj;
		return Waterlogging.fluidAt(world, pos).getBlock().modifyAcceleration(world, pos, this.player, new Vec3(0.0, 0.0, 0.0));
	}

	private static Vec3 scale(final Vec3 vector, final double factor) {
		return new Vec3(vector.xCoord * factor, vector.yCoord * factor, vector.zCoord * factor);
	}
}
