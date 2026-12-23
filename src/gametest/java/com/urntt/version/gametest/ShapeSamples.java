package com.urntt.version.gametest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockRail;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockStem;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

/** Blocks whose shapes a file from 26.4.1 tells, and how to build each of them in 1.8.9. */
final class ShapeSamples {
	private static final String FILE = "/version-gametest/shapes.txt";
	private static final int COLUMNS = 10;
	private static final int DISTANCE = 4;
	/** What the newer game draws, and aims at, a sixteenth higher than 1.8.9. */
	private static final String WALL = "wall_";
	private static final String WALL_TORCH = "wall_torch";

	private ShapeSamples() {
	}

	/** A block and what 26.4.1 says about it. */
	static final class Sample {
		final String name;
		final BlockPos pos;
		final IBlockState state;
		/** Boxes, in sixteenths: the smallest x, y, and z, then the largest. */
		final double[][] boxes;
		/** The ends of the lines around the shape, in sixteenths. */
		final double[][] edges;

		private Sample(final String name, final BlockPos pos, final IBlockState state, final double[][] boxes, final double[][] edges) {
			this.name = name;
			this.pos = pos;
			this.state = state;
			this.boxes = boxes;
			this.edges = edges;
		}

		/** Whether its newer shape is only drawn: 1.8.9 already aims at the steps of stairs. */
		boolean isOnlyDrawn() {
			return this.kind().equals("stairs");
		}

		/** Whether its newer shape is also what entities collide with and projectiles hit. */
		boolean isSolid() {
			String kind = this.kind();
			return kind.equals("ladder") || kind.equals("hopper") || kind.equals("anvil") || kind.equals("lily") || kind.equals("frame")
					|| kind.equals("brewing") || kind.equals("cauldron") || kind.equals("pane");
		}

		private String kind() {
			return this.name.split("_", 2)[0];
		}
	}

	/** Every sample, at a distance from the others, with {@code corner} as the lowest. */
	static Map<String, Sample> read(final BlockPos corner) {
		Map<String, Sample> samples = new LinkedHashMap<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(ShapeSamples.class.getResourceAsStream(FILE),
				StandardCharsets.UTF_8))) {
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				if (line.startsWith("#")) {
					continue;
				}
				String[] parts = line.split("\\|");
				int index = samples.size();
				BlockPos pos = corner.add(index % COLUMNS * DISTANCE, 0, index / COLUMNS * DISTANCE);
				boolean isWall = parts[0].startsWith(WALL) && !parts[0].startsWith(WALL_TORCH);
				samples.put(parts[0], new Sample(parts[0], pos, state(parts[0]), numbers(parts[1], isWall), numbers(parts[2], isWall)));
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		return samples;
	}

	private static double[][] numbers(final String text, final boolean isWall) {
		String[] groups = text.split(" ");
		double[][] numbers = new double[groups.length][];
		for (int i = 0; i < groups.length; i++) {
			String[] values = groups[i].split(",");
			numbers[i] = new double[values.length];
			for (int k = 0; k < values.length; k++) {
				numbers[i][k] = Double.parseDouble(values[k]);
				if (isWall && k % 3 == 1 && numbers[i][k] == 14.0) {
					numbers[i][k] = 13.0;
				}
			}
		}
		return numbers;
	}

	/** The blocks to place for {@code sample}, with what holds it and what it connects to. */
	static Map<BlockPos, IBlockState> blocks(final Sample sample) {
		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		if (sample.name.startsWith(WALL_TORCH)) {
			blocks.put(sample.pos.offset(facing(sample.name).getOpposite()), Blocks.stone.getDefaultState());
		} else {
			// Anvils fall, and torches, wire, and rails drop.
			blocks.put(sample.pos.down(), Blocks.stone.getDefaultState());
		}
		String kind = sample.kind();
		String sides = sample.name.substring(sample.name.indexOf('_') + 1);
		boolean isWire = kind.equals("wire");
		if (isWire && sides.equals("n_up")) {
			blocks.put(sample.pos.north(), Blocks.stone.getDefaultState());
			blocks.put(sample.pos.north().up(), Blocks.redstone_wire.getDefaultState());
		} else if (sample.name.startsWith("attached_stem_")) {
			blocks.put(sample.pos.offset(facing(sample.name)), Blocks.melon_block.getDefaultState());
		} else if (isWire || kind.equals("pane") || kind.equals("fence") || kind.equals("wall") && !sample.name.startsWith(WALL_TORCH)) {
			IBlockState neighbor = isWire ? Blocks.redstone_block.getDefaultState() : Blocks.stone.getDefaultState();
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				if (sides.indexOf(side.getName().charAt(0)) >= 0) {
					blocks.put(sample.pos.offset(side), neighbor);
				}
			}
		} else if (sample.name.equals("vine_up_n")) {
			blocks.put(sample.pos.up(), Blocks.stone.getDefaultState());
		}
		blocks.put(sample.pos, sample.state);
		return blocks;
	}

	private static EnumFacing facing(final String name) {
		return EnumFacing.byName(name.substring(name.lastIndexOf('_') + 1));
	}

	private static int age(final String name) {
		return Integer.parseInt(name.substring(name.lastIndexOf('_') + 1));
	}

	private static IBlockState state(final String name) {
		String[] parts = name.split("_");
		switch (parts[0]) {
			case "ladder":
				return Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, facing(name));
			case "hopper":
				return Blocks.hopper.getDefaultState().withProperty(BlockHopper.FACING, facing(name));
			case "anvil":
				return Blocks.anvil.getDefaultState().withProperty(BlockAnvil.FACING, facing(name));
			case "lily":
				return Blocks.waterlily.getDefaultState();
			case "frame":
				return Blocks.end_portal_frame.getDefaultState().withProperty(BlockEndPortalFrame.EYE, parts.length > 1);
			case "brewing":
				return Blocks.brewing_stand.getDefaultState();
			case "cauldron":
				return Blocks.cauldron.getDefaultState();
			case "pane":
				return Blocks.glass_pane.getDefaultState();
			case "fence":
				return Blocks.oak_fence.getDefaultState();
			case "wall":
				return name.startsWith(WALL_TORCH) ? Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, facing(name))
						: Blocks.cobblestone_wall.getDefaultState();
			case "wire":
				return Blocks.redstone_wire.getDefaultState();
			case "vine":
				String sides = parts[parts.length - 1];
				return Blocks.vine.getDefaultState().withProperty(BlockVine.NORTH, sides.contains("n"))
						.withProperty(BlockVine.SOUTH, sides.contains("s")).withProperty(BlockVine.WEST, sides.contains("w"))
						.withProperty(BlockVine.EAST, sides.contains("e"));
			case "hook":
				return Blocks.tripwire_hook.getDefaultState().withProperty(BlockTripWireHook.FACING, facing(name));
			case "attached":
				return Blocks.melon_stem.getDefaultState().withProperty(BlockStem.AGE, 7);
			case "stem":
				return Blocks.melon_stem.getDefaultState().withProperty(BlockStem.AGE, age(name));
			case "lever":
				return Blocks.lever.getDefaultState().withProperty(BlockLever.FACING, lever(parts[1], facing(name)));
			case "wheat":
				return Blocks.wheat.getDefaultState().withProperty(BlockCrops.AGE, age(name));
			case "carrots":
				return Blocks.carrots.getDefaultState().withProperty(BlockCrops.AGE, age(name));
			case "potatoes":
				return Blocks.potatoes.getDefaultState().withProperty(BlockCrops.AGE, age(name));
			case "wart":
				return Blocks.nether_wart.getDefaultState().withProperty(BlockNetherWart.AGE, age(name));
			case "tripwire":
				return Blocks.tripwire.getDefaultState().withProperty(BlockTripWire.ATTACHED, parts.length > 1);
			case "rail":
				return Blocks.rail.getDefaultState().withProperty(BlockRail.SHAPE, BlockRailBase.EnumRailDirection.ASCENDING_EAST);
			case "stairs":
				return Blocks.oak_stairs.getDefaultState();
			case "torch":
				return Blocks.torch.getDefaultState();
			case "grass":
				return Blocks.tallgrass.getStateFromMeta(1);
			case "dead":
				return Blocks.deadbush.getDefaultState();
			case "brown":
				return Blocks.brown_mushroom.getDefaultState();
			default:
				throw new AssertionError(name);
		}
	}

	private static BlockLever.EnumOrientation lever(final String face, final EnumFacing facing) {
		boolean isAlongX = facing.getAxis() == EnumFacing.Axis.X;
		switch (face) {
			case "floor":
				return isAlongX ? BlockLever.EnumOrientation.UP_X : BlockLever.EnumOrientation.UP_Z;
			case "ceiling":
				return isAlongX ? BlockLever.EnumOrientation.DOWN_X : BlockLever.EnumOrientation.DOWN_Z;
			default:
				return BlockLever.EnumOrientation.valueOf(facing.name());
		}
	}
}
