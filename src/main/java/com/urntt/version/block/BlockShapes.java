package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBrewingStand;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockCarrot;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDeadBush;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockMushroom;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockPotato;
import net.minecraft.block.BlockRail;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRailDetector;
import net.minecraft.block.BlockRailPowered;
import net.minecraft.block.BlockRedFlower;
import net.minecraft.block.BlockRedstoneTorch;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStem;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockVine;
import net.minecraft.block.BlockWall;
import net.minecraft.block.BlockYellowFlower;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.World;

/**
 * The shapes that blocks have in the version chosen for them, where that is not vanilla's. Every block of a class that
 * vanilla uses has them; blocks of other mods with classes of their own keep theirs.
 */
public final class BlockShapes {
	private static final Map<Class<? extends Block>, Shapes> SHAPES = new IdentityHashMap<>();
	private static final double FULL = 16.0;

	private static final BlockShape LADDER = BlockShape.box(0.0, 0.0, 13.0, FULL, FULL, FULL);
	private static final BlockShape LILY_PAD = BlockShape.column(14.0, 14.0, 0.0, 1.5);
	private static final BlockShape FARMLAND = BlockShape.column(FULL, FULL, 0.0, 15.0);
	private static final BlockShape PANE = BlockShape.column(2.0, 2.0, 0.0, FULL);
	private static final BlockShape PANE_ARM = BlockShape.box(7.0, 0.0, 0.0, 9.0, FULL, 8.0);
	private static final BlockShape FRAME = BlockShape.column(FULL, FULL, 0.0, 13.0);
	private static final BlockShape FRAME_WITH_EYE = BlockShape.of(FRAME, BlockShape.column(8.0, 8.0, 13.0, FULL));
	private static final BlockShape BREWING_STAND =
			BlockShape.of(BlockShape.column(2.0, 2.0, 2.0, 14.0), BlockShape.column(14.0, 14.0, 0.0, 2.0));
	private static final BlockShape CAULDRON_LEG =
			BlockShape.of(BlockShape.box(0.0, 0.0, 0.0, 4.0, 3.0, 2.0), BlockShape.box(0.0, 0.0, 2.0, 2.0, 3.0, 4.0));
	private static final BlockShape CAULDRON = BlockShape.of(CAULDRON_LEG, CAULDRON_LEG.towards(EnumFacing.EAST),
			CAULDRON_LEG.towards(EnumFacing.SOUTH), CAULDRON_LEG.towards(EnumFacing.WEST), BlockShape.column(FULL, FULL, 3.0, 4.0),
			BlockShape.walls(2.0, 4.0, FULL)).openInside(BlockShape.column(12.0, 12.0, 4.0, FULL));
	private static final BlockShape HOPPER = BlockShape.of(BlockShape.column(8.0, 8.0, 4.0, 10.0), BlockShape.column(FULL, FULL, 10.0, 11.0),
			BlockShape.walls(2.0, 11.0, FULL));
	private static final BlockShape HOPPER_INSIDE = BlockShape.column(12.0, 12.0, 11.0, FULL);
	private static final BlockShape SPOUT = BlockShape.box(6.0, 4.0, 0.0, 10.0, 8.0, 8.0);
	private static final BlockShape OVER_SPOUT = BlockShape.box(6.0, 8.0, 0.0, 10.0, 10.0, 4.0);
	private static final BlockShape SPOUT_DOWN = BlockShape.column(4.0, 4.0, 0.0, 6.0);
	private static final BlockShape ANVIL = BlockShape.of(BlockShape.column(12.0, 12.0, 0.0, 4.0), BlockShape.column(8.0, 10.0, 4.0, 5.0),
			BlockShape.column(4.0, 8.0, 5.0, 10.0), BlockShape.column(10.0, FULL, 10.0, FULL));
	/** 1.7.10's carpet has no height, but still a box. */
	private static final BlockShape OLD_CARPET = BlockShape.column(FULL, FULL, 0.0, 0.0);
	private static final double CAKE_END = 15.0;
	private static final double OLD_CAKE_HEIGHT = 7.0;

	private static final BlockShape STEM_TO_FRUIT = BlockShape.box(6.0, 0.0, 0.0, 10.0, 10.0, 10.0);
	private static final BlockShape FENCE = BlockShape.column(4.0, 4.0, 0.0, FULL);
	private static final BlockShape FENCE_ARM = BlockShape.box(6.0, 0.0, 0.0, 10.0, FULL, 8.0);
	private static final BlockShape WALL = BlockShape.column(8.0, 8.0, 0.0, FULL);
	/** As high as 1.8.9 draws them; the newer ones are drawn 14/16 high. */
	private static final BlockShape WALL_ARM = BlockShape.box(5.0, 0.0, 0.0, 11.0, 13.0, 11.0);
	private static final BlockShape WIRE = BlockShape.column(10.0, 10.0, 0.0, 1.0);
	private static final BlockShape WIRE_ARM = BlockShape.box(3.0, 0.0, 0.0, 13.0, 1.0, 8.0);
	private static final BlockShape WIRE_UP = BlockShape.box(3.0, 0.0, 0.0, 13.0, FULL, 1.0);
	private static final String NOT_ATTACHED = "none";
	private static final String ATTACHED_UP = "up";
	private static final BlockShape FLOWER = BlockShape.column(6.0, 6.0, 0.0, 10.0);
	private static final int COLUMN_X = 3129871;
	private static final long COLUMN_Z = 116129781L;
	private static final long COLUMN_SQUARE = 42317861L;
	private static final long COLUMN_FACTOR = 11L;
	private static final BlockShape MUSHROOM = BlockShape.column(6.0, 6.0, 0.0, 6.0);
	private static final BlockShape SAPLING = BlockShape.column(12.0, 12.0, 0.0, 12.0);
	private static final BlockShape GRASS = BlockShape.column(12.0, 12.0, 0.0, 13.0);
	private static final BlockShape TORCH = BlockShape.column(4.0, 4.0, 0.0, 10.0);
	private static final BlockShape TORCH_ON_WALL = BlockShape.box(5.5, 3.0, 11.0, 10.5, 13.0, FULL);
	private static final BlockShape LEVER_ON_WALL = BlockShape.box(5.0, 4.0, 10.0, 11.0, 12.0, FULL);
	private static final BlockShape HOOK = BlockShape.box(5.0, 0.0, 10.0, 11.0, 10.0, FULL);
	private static final BlockShape TRIPWIRE = BlockShape.column(FULL, FULL, 0.0, 8.0);
	private static final BlockShape TRIPWIRE_BETWEEN_HOOKS = BlockShape.column(FULL, FULL, 1.0, 2.5);
	private static final BlockShape VINE = BlockShape.box(0.0, 0.0, 0.0, FULL, FULL, 1.0);
	private static final BlockShape VINE_ON_TOP = BlockShape.column(FULL, FULL, 15.0, FULL);
	private static final BlockShape RAIL = BlockShape.column(FULL, FULL, 0.0, 2.0);
	private static final BlockShape RAIL_SLOPE = BlockShape.column(FULL, FULL, 0.0, 8.0);

	static {
		add(Features.LADDER_SHAPE, Use.EVERYTHING, (world, pos, state) -> LADDER.towards(state.getValue(BlockLadder.FACING)), BlockLadder.class);
		add(Features.LILY_PAD_SHAPE, Use.EVERYTHING, (world, pos, state) -> LILY_PAD, BlockLilyPad.class);
		// It already looks 15/16 high.
		add(Features.FARMLAND_SHAPE, Use.COLLISION, (world, pos, state) -> FARMLAND, BlockFarmland.class);
		add(Features.PANE_SHAPE, Use.EVERYTHING, BlockShapes::pane, BlockPane.class, BlockStainedGlassPane.class);
		add(Features.END_PORTAL_FRAME_SHAPE, Use.EVERYTHING,
				(world, pos, state) -> state.getValue(BlockEndPortalFrame.EYE) ? FRAME_WITH_EYE : FRAME, BlockEndPortalFrame.class);
		add(Features.BREWING_STAND_SHAPE, Use.EVERYTHING, (world, pos, state) -> BREWING_STAND, BlockBrewingStand.class);
		add(Features.CAULDRON_SHAPE, Use.EVERYTHING, (world, pos, state) -> CAULDRON, BlockCauldron.class);
		add(Features.HOPPER_SHAPE, Use.EVERYTHING, (world, pos, state) -> hopper(state.getValue(BlockHopper.FACING)), BlockHopper.class);
		add(Features.ANVIL_SHAPE, Use.EVERYTHING, (world, pos, state) -> state.getValue(BlockAnvil.FACING).getAxis() == EnumFacing.Axis.X
				? ANVIL.towards(EnumFacing.EAST) : ANVIL, BlockAnvil.class);
		add(Features.CARPET_SHAPE, Use.COLLISION, (world, pos, state) -> OLD_CARPET, BlockCarpet.class);
		add(Features.CARPET_SHAPE, Use.COLLISION, (world, pos, state) -> BlockShape.box(1.0 + 2.0 * state.getValue(BlockCake.BITES), 0.0, 1.0,
				CAKE_END, OLD_CAKE_HEIGHT, CAKE_END), BlockCake.class);

		add(Features.CROP_OUTLINE, Use.AIM, (world, pos, state) -> plant(FULL, 2.0 + 2.0 * state.getValue(BlockCrops.AGE)), BlockCrops.class);
		add(Features.CROP_OUTLINE, Use.AIM, (world, pos, state) -> plant(FULL, 2.0 + state.getValue(BlockCrops.AGE)), BlockCarrot.class,
				BlockPotato.class);
		add(Features.CROP_OUTLINE, Use.AIM, (world, pos, state) -> plant(FULL, 5.0 + 3.0 * state.getValue(BlockNetherWart.AGE)),
				BlockNetherWart.class);
		add(Features.CROP_OUTLINE, Use.AIM, BlockShapes::stem, BlockStem.class);
		add(Features.FENCE_OUTLINE, Use.AIM, BlockShapes::fence, BlockFence.class);
		add(Features.FENCE_OUTLINE, Use.AIM, BlockShapes::wall, BlockWall.class);
		add(Features.WIRE_OUTLINE, Use.AIM, BlockShapes::wire, BlockRedstoneWire.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> flower(pos), BlockYellowFlower.class, BlockRedFlower.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> MUSHROOM, BlockMushroom.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> SAPLING, BlockSapling.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> GRASS, BlockTallGrass.class, BlockDeadBush.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> onWallOr(TORCH, TORCH_ON_WALL, state.getValue(BlockTorch.FACING)),
				BlockTorch.class, BlockRedstoneTorch.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> lever(state.getValue(BlockLever.FACING)), BlockLever.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> HOOK.towards(state.getValue(BlockTripWireHook.FACING)),
				BlockTripWireHook.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> state.getValue(BlockTripWire.ATTACHED) ? TRIPWIRE_BETWEEN_HOOKS : TRIPWIRE,
				BlockTripWire.class);
		add(Features.SMALL_OUTLINE, Use.AIM, BlockShapes::vine, BlockVine.class);
		add(Features.SMALL_OUTLINE, Use.AIM, (world, pos, state) -> state.getValue(((BlockRailBase) state.getBlock()).getShapeProperty())
				.isAscending() ? RAIL_SLOPE : RAIL, BlockRail.class, BlockRailPowered.class, BlockRailDetector.class);
		// 1.8.9 already aims at the steps and collides with them, and only draws the whole block.
		add(Features.STAIR_OUTLINE, Use.DRAWN, BlockShape::ofCollision, BlockStairs.class);
	}

	private BlockShapes() {
	}

	/** Tells the shape of a block. */
	private interface Shape {
		BlockShape of(World world, BlockPos pos, IBlockState state);
	}

	/** What a shape is for. */
	private enum Use {
		/** Everything collides with it, hits it, and sees it. */
		EVERYTHING(true, true, true, true),
		COLLISION(true, false, false, false),
		/** Players aim at it. Projectiles and the sight of mobs keep vanilla's shape. */
		AIM(false, false, true, true),
		/** Only the outline shows it. */
		DRAWN(false, false, false, true);

		private final boolean collides;
		private final boolean isHit;
		private final boolean isAimedAt;
		private final boolean isDrawn;

		Use(final boolean collides, final boolean isHit, final boolean isAimedAt, final boolean isDrawn) {
			this.collides = collides;
			this.isHit = isHit;
			this.isAimedAt = isAimedAt;
			this.isDrawn = isDrawn;
		}
	}

	/** The other shape of a class of blocks, and what for. */
	private static final class Shapes {
		private final Feature feature;
		private final Use use;
		private final Shape shape;

		private Shapes(final Feature feature, final Use use, final Shape shape) {
			this.feature = feature;
			this.use = use;
			this.shape = shape;
		}
	}

	@SafeVarargs
	private static void add(final Feature feature, final Use use, final Shape shape, final Class<? extends Block>... blocks) {
		for (Class<? extends Block> block : blocks) {
			SHAPES.put(block, new Shapes(feature, use, shape));
		}
	}

	private static BlockShape pane(final World world, final BlockPos pos, final IBlockState state) {
		BlockShape shape = PANE;
		for (EnumFacing side : EnumFacing.HORIZONTALS) {
			if (((BlockPane) state.getBlock()).canPaneConnectTo(world, pos, side)) {
				shape = BlockShape.of(shape, PANE_ARM.towards(side));
			}
		}
		return shape;
	}

	private static BlockShape hopper(final EnumFacing facing) {
		if (facing == EnumFacing.DOWN) {
			return BlockShape.of(HOPPER, SPOUT_DOWN).openInside(HOPPER_INSIDE);
		}
		return BlockShape.of(HOPPER, SPOUT.towards(facing)).openInside(BlockShape.of(HOPPER_INSIDE, OVER_SPOUT.towards(facing)));
	}

	private static BlockShape plant(final double size, final double height) {
		return BlockShape.column(size, size, 0.0, height);
	}

	private static BlockShape stem(final World world, final BlockPos pos, final IBlockState state) {
		EnumFacing fruit = state.getBlock().getActualState(state, world, pos).getValue(BlockStem.FACING);
		return fruit == EnumFacing.UP ? plant(2.0, 2.0 + 2.0 * state.getValue(BlockStem.AGE)) : STEM_TO_FRUIT.towards(fruit);
	}

	private static BlockShape fence(final World world, final BlockPos pos, final IBlockState state) {
		IBlockState actual = state.getBlock().getActualState(state, world, pos);
		return arms(FENCE, FENCE_ARM, actual, BlockFence.NORTH, BlockFence.SOUTH, BlockFence.WEST, BlockFence.EAST);
	}

	private static BlockShape wall(final World world, final BlockPos pos, final IBlockState state) {
		IBlockState actual = state.getBlock().getActualState(state, world, pos);
		boolean isAlongZ = actual.getValue(BlockWall.NORTH) && actual.getValue(BlockWall.SOUTH);
		boolean isAlongX = actual.getValue(BlockWall.WEST) && actual.getValue(BlockWall.EAST);
		boolean isStraight = isAlongZ && !actual.getValue(BlockWall.WEST) && !actual.getValue(BlockWall.EAST)
				|| isAlongX && !actual.getValue(BlockWall.NORTH) && !actual.getValue(BlockWall.SOUTH);
		BlockShape post = isStraight && !actual.getValue(BlockWall.UP) ? BlockShape.of() : WALL;
		return arms(post, WALL_ARM, actual, BlockWall.NORTH, BlockWall.SOUTH, BlockWall.WEST, BlockWall.EAST);
	}

	private static BlockShape arms(final BlockShape post, final BlockShape arm, final IBlockState state, final IProperty<Boolean> north,
			final IProperty<Boolean> south, final IProperty<Boolean> west, final IProperty<Boolean> east) {
		return BlockShape.of(post, state.getValue(north) ? arm : BlockShape.of(), state.getValue(south) ? arm.towards(EnumFacing.SOUTH)
				: BlockShape.of(), state.getValue(west) ? arm.towards(EnumFacing.WEST) : BlockShape.of(), state.getValue(east)
				? arm.towards(EnumFacing.EAST) : BlockShape.of());
	}

	/** Wire that connects to one side only is drawn, and aimed at, right through the block. */
	private static BlockShape wire(final World world, final BlockPos pos, final IBlockState state) {
		IBlockState actual = state.getBlock().getActualState(state, world, pos);
		String north = nameOf(actual, BlockRedstoneWire.NORTH);
		String south = nameOf(actual, BlockRedstoneWire.SOUTH);
		String west = nameOf(actual, BlockRedstoneWire.WEST);
		String east = nameOf(actual, BlockRedstoneWire.EAST);
		boolean isAlongZ = !north.equals(NOT_ATTACHED) || !south.equals(NOT_ATTACHED);
		boolean isAlongX = !west.equals(NOT_ATTACHED) || !east.equals(NOT_ATTACHED);
		boolean isOnlyAlongZ = isAlongZ && !isAlongX;
		boolean isOnlyAlongX = isAlongX && !isAlongZ;
		return BlockShape.of(WIRE, wireArm(EnumFacing.NORTH, north, isOnlyAlongZ), wireArm(EnumFacing.SOUTH, south, isOnlyAlongZ),
				wireArm(EnumFacing.WEST, west, isOnlyAlongX), wireArm(EnumFacing.EAST, east, isOnlyAlongX));
	}

	private static BlockShape wireArm(final EnumFacing side, final String attached, final boolean isLine) {
		if (attached.equals(NOT_ATTACHED) && !isLine) {
			return BlockShape.of();
		}
		BlockShape arm = WIRE_ARM.towards(side);
		return attached.equals(ATTACHED_UP) ? BlockShape.of(arm, WIRE_UP.towards(side)) : arm;
	}

	/** The values of redstone wire's properties are of a class that only its package sees. */
	private static String nameOf(final IBlockState state, final IProperty<?> property) {
		return ((IStringSerializable) state.getValue(property)).getName();
	}

	/** Flowers are drawn a little beside the middle of their block, by its column. Vanilla only has this number on clients. */
	private static BlockShape flower(final BlockPos pos) {
		long column = pos.getX() * COLUMN_X ^ pos.getZ() * COLUMN_Z;
		long random = column * column * COLUMN_SQUARE + column * COLUMN_FACTOR;
		return FLOWER.move(offset(random >> 16), offset(random >> 24));
	}

	private static double offset(final long random) {
		return ((float) (random & 15L) / 15.0F - 0.5) * 0.5;
	}

	private static BlockShape onWallOr(final BlockShape onFloor, final BlockShape onWall, final EnumFacing facing) {
		return facing == EnumFacing.UP ? onFloor : onWall.towards(facing);
	}

	private static BlockShape lever(final BlockLever.EnumOrientation facing) {
		switch (facing) {
			case UP_X:
				return BlockShape.column(8.0, 6.0, 0.0, 6.0);
			case UP_Z:
				return BlockShape.column(6.0, 8.0, 0.0, 6.0);
			case DOWN_X:
				return BlockShape.column(8.0, 6.0, 10.0, FULL);
			case DOWN_Z:
				return BlockShape.column(6.0, 8.0, 10.0, FULL);
			default:
				return LEVER_ON_WALL.towards(facing.getFacing());
		}
	}

	private static BlockShape vine(final World world, final BlockPos pos, final IBlockState state) {
		IBlockState actual = state.getBlock().getActualState(state, world, pos);
		BlockShape shape = arms(actual.getValue(BlockVine.UP) ? VINE_ON_TOP : BlockShape.of(), VINE, actual, BlockVine.NORTH, BlockVine.SOUTH,
				BlockVine.WEST, BlockVine.EAST);
		return shape.boxes().isEmpty() ? null : shape;
	}

	/**
	 * What {@code entity}, if any, collides with at {@code pos}, or {@code null} for vanilla's shape. Boats pass lily pads
	 * in every version: they break the newer ones as soon as they touch them, which 1.8.9's boats do too late.
	 */
	public static BlockShape collision(final World world, final BlockPos pos, final IBlockState state, final Entity entity) {
		Shapes shapes = SHAPES.get(state.getBlock().getClass());
		return shapes == null || !shapes.use.collides || entity instanceof EntityBoat && shapes.feature == Features.LILY_PAD_SHAPE ? null
				: shape(shapes, world, pos, state);
	}

	/**
	 * What a line meets at {@code pos}, or {@code null} for vanilla's shape.
	 *
	 * @param isAim whether the line is where a player looks, not the way of a projectile or the sight of a mob
	 */
	public static BlockShape hit(final World world, final BlockPos pos, final IBlockState state, final boolean isAim) {
		Shapes shapes = SHAPES.get(state.getBlock().getClass());
		return shapes == null || !(isAim ? shapes.use.isAimedAt : shapes.use.isHit) ? null : shape(shapes, world, pos, state);
	}

	/** What is drawn around the block at {@code pos} that a player aims at, or {@code null} for vanilla's outline. */
	public static BlockShape outline(final World world, final BlockPos pos, final IBlockState state) {
		Shapes shapes = SHAPES.get(state.getBlock().getClass());
		return shapes == null || !shapes.use.isDrawn ? null : shape(shapes, world, pos, state);
	}

	/**
	 * What 26.4.1 draws around {@code state}, whatever the player has chosen for the outline.
	 *
	 * @param pos where it is, or was until just now
	 */
	public static BlockShape newer(final World world, final BlockPos pos, final IBlockState state) {
		if (state.getBlock() instanceof BlockStairs) {
			return BlockShape.ofStairs(new StateInWorld(world, pos, state), pos, (BlockStairs) state.getBlock());
		}
		Shapes shapes = SHAPES.get(state.getBlock().getClass());
		BlockShape shape = shapes == null || !shapes.use.isDrawn ? null : shapes.shape.of(world, pos, state);
		return shape == null ? BlockShape.ofBounds(new StateInWorld(world, pos, state), pos, state.getBlock()) : shape;
	}

	private static BlockShape shape(final Shapes shapes, final World world, final BlockPos pos, final IBlockState state) {
		return VersionRules.version(shapes.feature, world) == GameVersion.V1_8_9 ? null : shapes.shape.of(world, pos, state);
	}
}
