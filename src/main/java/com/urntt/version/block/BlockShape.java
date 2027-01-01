package com.urntt.version.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The shape of a block, made of boxes, which 1.8.9 has no class for. */
public final class BlockShape {
	private static final double PIXEL = 1.0 / 16.0;
	private static final double MIDDLE = 8.0;
	private static final double SIZE = 16.0;
	/** How far along a look the block is looked for that it starts in. */
	private static final double START = 0.001;
	private static final int AXES = 3;

	private final List<AxisAlignedBB> boxes;
	/** The inside of a block that is open at the top, or {@code null}. */
	private final BlockShape inside;

	private BlockShape(final List<AxisAlignedBB> boxes) {
		this(boxes, null);
	}

	private BlockShape(final List<AxisAlignedBB> boxes, final BlockShape inside) {
		this.boxes = Collections.unmodifiableList(boxes);
		this.inside = inside;
	}

	/** All of {@code shapes} together. */
	static BlockShape of(final BlockShape... shapes) {
		List<AxisAlignedBB> boxes = new ArrayList<>();
		for (BlockShape shape : shapes) {
			boxes.addAll(shape.boxes);
		}
		return new BlockShape(boxes);
	}

	/** A box from one corner to the other, in sixteenths of a block. */
	static BlockShape box(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
		return new BlockShape(Collections.singletonList(new AxisAlignedBB(minX * PIXEL, minY * PIXEL, minZ * PIXEL, maxX * PIXEL,
				maxY * PIXEL, maxZ * PIXEL)));
	}

	/** A box around the middle of the block, in sixteenths. */
	static BlockShape column(final double sizeX, final double sizeZ, final double minY, final double maxY) {
		return box(MIDDLE - sizeX / 2.0, minY, MIDDLE - sizeZ / 2.0, MIDDLE + sizeX / 2.0, maxY, MIDDLE + sizeZ / 2.0);
	}

	/** What entities collide with in vanilla. */
	static BlockShape ofCollision(final World world, final BlockPos pos, final IBlockState state) {
		AxisAlignedBB block = new AxisAlignedBB(pos, pos.add(1, 1, 1));
		List<AxisAlignedBB> boxes = new ArrayList<>();
		state.getBlock().addCollisionBoxesToList(world, pos, state, block, boxes, null);
		boxes.replaceAll(box -> box.offset(-pos.getX(), -pos.getY(), -pos.getZ()));
		return new BlockShape(boxes);
	}

	/** The box that vanilla gives {@code block}. */
	static BlockShape ofBounds(final IBlockAccess world, final BlockPos pos, final Block block) {
		block.setBlockBoundsBasedOnState(world, pos);
		return of(block);
	}

	/** The slab and the one or two steps of stairs, which vanilla only tells about blocks that are in the world. */
	static BlockShape ofStairs(final IBlockAccess world, final BlockPos pos, final BlockStairs stairs) {
		stairs.setBaseCollisionBounds(world, pos);
		BlockShape shape = of(stairs);
		boolean mayHaveSecond = stairs.func_176306_h(world, pos);
		shape = of(shape, of(stairs));
		if (mayHaveSecond && stairs.func_176304_i(world, pos)) {
			shape = of(shape, of(stairs));
		}
		stairs.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		return shape;
	}

	private static BlockShape of(final Block block) {
		return new BlockShape(Collections.singletonList(new AxisAlignedBB(block.getBlockBoundsMinX(), block.getBlockBoundsMinY(),
				block.getBlockBoundsMinZ(), block.getBlockBoundsMaxX(), block.getBlockBoundsMaxY(), block.getBlockBoundsMaxZ())));
	}

	/** This shape, whose walls count as {@code inside}'s top or side where a look goes through that before it meets them. */
	BlockShape openInside(final BlockShape inside) {
		return new BlockShape(this.boxes, inside);
	}

	/** This shape, moved by parts of a block. */
	BlockShape move(final double x, final double z) {
		List<AxisAlignedBB> moved = new ArrayList<>();
		for (AxisAlignedBB box : this.boxes) {
			moved.add(box.offset(x, 0.0, z));
		}
		return new BlockShape(moved);
	}

	/** This shape, which looks north, turned towards {@code facing}. */
	BlockShape towards(final EnumFacing facing) {
		List<AxisAlignedBB> turned = new ArrayList<>();
		for (AxisAlignedBB box : this.boxes) {
			switch (facing) {
				case SOUTH:
					turned.add(new AxisAlignedBB(1.0 - box.maxX, box.minY, 1.0 - box.maxZ, 1.0 - box.minX, box.maxY, 1.0 - box.minZ));
					break;
				case WEST:
					turned.add(new AxisAlignedBB(box.minZ, box.minY, 1.0 - box.maxX, box.maxZ, box.maxY, 1.0 - box.minX));
					break;
				case EAST:
					turned.add(new AxisAlignedBB(1.0 - box.maxZ, box.minY, box.minX, 1.0 - box.minZ, box.maxY, box.maxX));
					break;
				default:
					turned.add(box);
			}
		}
		return new BlockShape(turned);
	}

	/** A box between the walls of a block, {@code thickness} sixteenths thick. */
	static BlockShape walls(final double thickness, final double minY, final double maxY) {
		double end = SIZE - thickness;
		return of(box(0.0, minY, 0.0, SIZE, maxY, thickness), box(0.0, minY, end, SIZE, maxY, SIZE),
				box(0.0, minY, thickness, thickness, maxY, end), box(end, minY, thickness, SIZE, maxY, end));
	}

	/** The boxes, from the corner of the block. */
	public List<AxisAlignedBB> boxes() {
		return this.boxes;
	}

	/** The same shape as boxes that do not overlap, see {@link SeparateBoxes}. */
	public List<AxisAlignedBB> separateBoxes() {
		return SeparateBoxes.of(this.boxes);
	}

	/** The smallest box around the whole shape. */
	public AxisAlignedBB bounds() {
		AxisAlignedBB bounds = this.boxes.get(0);
		for (AxisAlignedBB box : this.boxes) {
			bounds = bounds.union(box);
		}
		return bounds;
	}

	/** Adds the boxes of the block at {@code pos} that touch {@code area}. */
	public void addCollisions(final BlockPos pos, final AxisAlignedBB area, final List<AxisAlignedBB> collisions) {
		for (AxisAlignedBB box : this.boxes) {
			AxisAlignedBB placed = box.offset(pos.getX(), pos.getY(), pos.getZ());
			if (area.intersectsWith(placed)) {
				collisions.add(placed);
			}
		}
	}

	/** The box of the block at {@code pos} that {@code point} is in, or {@code null}. */
	public AxisAlignedBB boxAt(final BlockPos pos, final Vec3 point) {
		for (AxisAlignedBB box : this.boxes) {
			AxisAlignedBB placed = box.offset(pos.getX(), pos.getY(), pos.getZ());
			if (placed.isVecInside(point)) {
				return placed;
			}
		}
		return null;
	}

	/** Where a look from {@code start} to {@code end} meets the block at {@code pos}, or {@code null}. */
	public MovingObjectPosition clip(final BlockPos pos, final Vec3 start, final Vec3 end) {
		MovingObjectPosition hit = this.clipBoxes(pos, start, end);
		if (hit == null || this.inside == null) {
			return hit;
		}
		MovingObjectPosition opening = this.inside.clipBoxes(pos, start, end);
		return opening != null && start.squareDistanceTo(opening.hitVec) < start.squareDistanceTo(hit.hitVec)
				? new MovingObjectPosition(hit.hitVec, opening.sideHit, pos) : hit;
	}

	private MovingObjectPosition clipBoxes(final BlockPos pos, final Vec3 start, final Vec3 end) {
		Vec3 way = end.subtract(start);
		Vec3 from = new Vec3(start.xCoord + way.xCoord * START, start.yCoord + way.yCoord * START, start.zCoord + way.zCoord * START);
		if (this.boxAt(pos, from) != null) {
			EnumFacing back = EnumFacing.getFacingFromVector((float) -way.xCoord, (float) -way.yCoord, (float) -way.zCoord);
			return new MovingObjectPosition(from, back, pos);
		}
		MovingObjectPosition nearest = null;
		for (AxisAlignedBB box : this.boxes) {
			MovingObjectPosition hit = box.offset(pos.getX(), pos.getY(), pos.getZ()).calculateIntercept(start, end);
			if (hit != null && (nearest == null || start.squareDistanceTo(hit.hitVec) < start.squareDistanceTo(nearest.hitVec))) {
				nearest = hit;
			}
		}
		return nearest == null ? null : new MovingObjectPosition(nearest.hitVec, nearest.sideHit, pos);
	}

	/**
	 * The lines along which the whole shape has an edge, each as two corners: x, y, and z of the first, then of the second.
	 * Every box is made bigger by {@code margin} on every side before that.
	 */
	public List<double[]> edges(final double margin) {
		double[][] grid = new double[AXES][];
		for (int axis = 0; axis < AXES; axis++) {
			TreeSet<Double> planes = new TreeSet<>();
			for (AxisAlignedBB box : this.boxes) {
				planes.add(min(box, axis) - margin);
				planes.add(max(box, axis) + margin);
			}
			grid[axis] = new double[planes.size()];
			int index = 0;
			for (double plane : planes) {
				grid[axis][index++] = plane;
			}
		}
		boolean[][][] full = this.fill(grid, margin);
		List<double[]> edges = new ArrayList<>();
		for (int axis = 0; axis < AXES; axis++) {
			addEdges(edges, full, grid, axis);
		}
		return edges;
	}

	/** Which cells between the planes of {@code grid} belong to a box. The cells around the outside stay empty. */
	private boolean[][][] fill(final double[][] grid, final double margin) {
		boolean[][][] full = new boolean[grid[0].length + 1][grid[1].length + 1][grid[2].length + 1];
		for (AxisAlignedBB box : this.boxes) {
			int[] first = new int[AXES];
			int[] last = new int[AXES];
			for (int axis = 0; axis < AXES; axis++) {
				first[axis] = Arrays.binarySearch(grid[axis], min(box, axis) - margin);
				last[axis] = Arrays.binarySearch(grid[axis], max(box, axis) + margin);
			}
			for (int x = first[0]; x < last[0]; x++) {
				for (int y = first[1]; y < last[1]; y++) {
					for (int z = first[2]; z < last[2]; z++) {
						full[x + 1][y + 1][z + 1] = true;
					}
				}
			}
		}
		return full;
	}

	/** Adds the edges along {@code axis}: lines with one or three full cells around them, or with two across from each other. */
	private static void addEdges(final List<double[]> edges, final boolean[][][] full, final double[][] grid, final int axis) {
		int second = (axis + 1) % AXES;
		int third = (axis + 2) % AXES;
		int[] at = new int[AXES];
		for (at[second] = 0; at[second] < grid[second].length; at[second]++) {
			for (at[third] = 0; at[third] < grid[third].length; at[third]++) {
				int start = -1;
				for (int along = 0; along <= grid[axis].length; along++) {
					at[axis] = along;
					boolean isEdge = along < grid[axis].length && isEdge(full, at, axis, second, third);
					if (isEdge && start < 0) {
						start = along;
					} else if (!isEdge && start >= 0) {
						double[] edge = new double[2 * AXES];
						edge[axis] = grid[axis][start];
						edge[AXES + axis] = grid[axis][along];
						edge[second] = grid[second][at[second]];
						edge[AXES + second] = edge[second];
						edge[third] = grid[third][at[third]];
						edge[AXES + third] = edge[third];
						edges.add(edge);
						start = -1;
					}
				}
			}
		}
	}

	private static boolean isEdge(final boolean[][][] full, final int[] at, final int axis, final int second, final int third) {
		int[] cell = new int[AXES];
		// Behind the plane that the line starts at.
		cell[axis] = at[axis] + 1;
		int around = 0;
		int acrossFromFirst = 0;
		for (int side = 0; side < 4; side++) {
			cell[second] = at[second] + (side & 1);
			cell[third] = at[third] + (side >> 1);
			if (full[cell[0]][cell[1]][cell[2]]) {
				around++;
				acrossFromFirst += side == 0 || side == 3 ? 1 : 0;
			}
		}
		return around == 1 || around == 3 || around == 2 && acrossFromFirst != 1;
	}

	private static double min(final AxisAlignedBB box, final int axis) {
		return axis == 0 ? box.minX : axis == 1 ? box.minY : box.minZ;
	}

	private static double max(final AxisAlignedBB box, final int axis) {
		return axis == 0 ? box.maxX : axis == 1 ? box.maxY : box.maxZ;
	}
}
