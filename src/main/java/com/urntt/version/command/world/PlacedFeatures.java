package com.urntt.version.command.world;

import java.util.Collection;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockHelper;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.GeneratorBushFeature;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraft.world.gen.feature.WorldGenBigTree;
import net.minecraft.world.gen.feature.WorldGenBlockBlob;
import net.minecraft.world.gen.feature.WorldGenCactus;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import net.minecraft.world.gen.feature.WorldGenClay;
import net.minecraft.world.gen.feature.WorldGenDeadBush;
import net.minecraft.world.gen.feature.WorldGenDesertWells;
import net.minecraft.world.gen.feature.WorldGenDoublePlant;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenFire;
import net.minecraft.world.gen.feature.WorldGenForest;
import net.minecraft.world.gen.feature.WorldGenGlowStone1;
import net.minecraft.world.gen.feature.WorldGenHellLava;
import net.minecraft.world.gen.feature.WorldGenIcePath;
import net.minecraft.world.gen.feature.WorldGenIceSpike;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.feature.WorldGenLiquids;
import net.minecraft.world.gen.feature.WorldGenMegaJungle;
import net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import net.minecraft.world.gen.feature.WorldGenMelon;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraft.world.gen.feature.WorldGenPumpkin;
import net.minecraft.world.gen.feature.WorldGenReed;
import net.minecraft.world.gen.feature.WorldGenSand;
import net.minecraft.world.gen.feature.WorldGenSavannaTree;
import net.minecraft.world.gen.feature.WorldGenShrub;
import net.minecraft.world.gen.feature.WorldGenSpikes;
import net.minecraft.world.gen.feature.WorldGenSwamp;
import net.minecraft.world.gen.feature.WorldGenTaiga1;
import net.minecraft.world.gen.feature.WorldGenTaiga2;
import net.minecraft.world.gen.feature.WorldGenTallGrass;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraft.world.gen.feature.WorldGenVines;
import net.minecraft.world.gen.feature.WorldGenWaterlily;
import net.minecraft.world.gen.feature.WorldGenerator;

/** The trees, ores, and other small things that 1.8.9 itself puts into its worlds, by the names of newer versions. */
final class PlacedFeatures {
	private static final Map<String, Feature> ALL = new TreeMap<>();
	private static final int EXTRA_HEIGHT = 7;
	/** How far from the given place 1.8.9 makes ores. */
	private static final int ORE_OFFSET = -8;

	/** Something that can be put into a world. */
	@FunctionalInterface
	interface Feature {
		/** Answers with whether there was a place for it. */
		boolean place(World world, Random random, BlockPos pos);
	}

	static {
		IBlockState jungleLog = Blocks.log.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
		IBlockState jungleLeaves = leaves(BlockPlanks.EnumType.JUNGLE);
		add("acacia", random -> new WorldGenSavannaTree(true));
		add("birch", random -> new WorldGenForest(true, false));
		add("birch_tall", random -> new WorldGenForest(true, true));
		add("dark_oak", random -> new WorldGenCanopyTree(true));
		add("fancy_oak", random -> new WorldGenBigTree(true));
		add("jungle_bush", random -> new WorldGenShrub(jungleLog, leaves(BlockPlanks.EnumType.OAK)));
		add("jungle_tree", random -> new WorldGenTrees(true, 4 + random.nextInt(EXTRA_HEIGHT), jungleLog, jungleLeaves, true));
		add("jungle_tree_no_vine", random -> new WorldGenTrees(true, 4 + random.nextInt(EXTRA_HEIGHT), jungleLog, jungleLeaves, false));
		add("mega_jungle_tree", random -> new WorldGenMegaJungle(true, 10, 20, jungleLog, jungleLeaves));
		add("mega_pine", random -> new WorldGenMegaPineTree(true, false));
		add("mega_spruce", random -> new WorldGenMegaPineTree(true, true));
		add("oak", random -> new WorldGenTrees(true));
		add("pine", random -> new WorldGenTaiga1());
		add("spruce", random -> new WorldGenTaiga2(true));
		add("swamp_oak", random -> new WorldGenSwamp());

		add("brown_mushroom", random -> new GeneratorBushFeature(Blocks.brown_mushroom));
		add("cactus", random -> new WorldGenCactus());
		add("dead_bush", random -> new WorldGenDeadBush());
		add("grass", random -> new WorldGenTallGrass(BlockTallGrass.EnumType.GRASS));
		add("huge_brown_mushroom", random -> new WorldGenBigMushroom(Blocks.brown_mushroom_block));
		add("huge_red_mushroom", random -> new WorldGenBigMushroom(Blocks.red_mushroom_block));
		add("large_fern", random -> tall(BlockDoublePlant.EnumPlantType.FERN));
		add("melon", random -> new WorldGenMelon());
		add("pumpkin", random -> new WorldGenPumpkin());
		add("red_mushroom", random -> new GeneratorBushFeature(Blocks.red_mushroom));
		add("sugar_cane", random -> new WorldGenReed());
		add("sunflower", random -> tall(BlockDoublePlant.EnumPlantType.SUNFLOWER));
		add("tall_grass", random -> tall(BlockDoublePlant.EnumPlantType.GRASS));
		add("vines", random -> new WorldGenVines());
		add("waterlily", random -> new WorldGenWaterlily());

		add("desert_well", random -> new WorldGenDesertWells());
		add("disk_clay", random -> new WorldGenClay(4));
		add("disk_gravel", random -> new WorldGenSand(Blocks.gravel, 6));
		add("disk_sand", random -> new WorldGenSand(Blocks.sand, 7));
		add("end_spike", random -> new WorldGenSpikes(Blocks.end_stone));
		add("forest_rock", random -> new WorldGenBlockBlob(Blocks.mossy_cobblestone, 0));
		add("glowstone_extra", random -> new WorldGenGlowStone1());
		add("ice_patch", random -> new WorldGenIcePath(4));
		add("ice_spike", random -> new WorldGenIceSpike());
		add("lake_lava", random -> new WorldGenLakes(Blocks.lava));
		add("lake_water", random -> new WorldGenLakes(Blocks.water));
		add("monster_room", random -> new WorldGenDungeons());
		add("patch_fire", random -> new WorldGenFire());
		add("spring_lava_overworld", random -> new WorldGenLiquids(Blocks.flowing_lava));
		add("spring_nether_closed", random -> new WorldGenHellLava(Blocks.flowing_lava, true));
		add("spring_nether_open", random -> new WorldGenHellLava(Blocks.flowing_lava, false));
		add("spring_water", random -> new WorldGenLiquids(Blocks.flowing_water));

		addOre("ore_andesite", stone(BlockStone.EnumType.ANDESITE), 33, Blocks.stone);
		addOre("ore_coal", Blocks.coal_ore.getDefaultState(), 17, Blocks.stone);
		addOre("ore_diamond_medium", Blocks.diamond_ore.getDefaultState(), 8, Blocks.stone);
		addOre("ore_diorite", stone(BlockStone.EnumType.DIORITE), 33, Blocks.stone);
		addOre("ore_dirt", Blocks.dirt.getDefaultState(), 33, Blocks.stone);
		addOre("ore_gold", Blocks.gold_ore.getDefaultState(), 9, Blocks.stone);
		addOre("ore_granite", stone(BlockStone.EnumType.GRANITE), 33, Blocks.stone);
		addOre("ore_gravel", Blocks.gravel.getDefaultState(), 33, Blocks.stone);
		addOre("ore_infested", Blocks.monster_egg.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.STONE), 9,
				Blocks.stone);
		addOre("ore_iron", Blocks.iron_ore.getDefaultState(), 9, Blocks.stone);
		addOre("ore_lapis", Blocks.lapis_ore.getDefaultState(), 7, Blocks.stone);
		addOre("ore_quartz", Blocks.quartz_ore.getDefaultState(), 14, Blocks.netherrack);
		addOre("ore_redstone", Blocks.redstone_ore.getDefaultState(), 8, Blocks.stone);
		// 1.8.9 only puts a single block into its hills.
		ALL.put("ore_emerald", (world, random, pos) -> world.getBlockState(pos).getBlock() == Blocks.stone
				&& world.setBlockState(pos, Blocks.emerald_ore.getDefaultState(), 2));
	}

	private PlacedFeatures() {
	}

	private static void add(final String name, final Function<Random, WorldGenerator> generator) {
		ALL.put(name, (world, random, pos) -> generator.apply(random).generate(world, random, pos));
	}

	private static void addOre(final String name, final IBlockState ore, final int size, final Block replaced) {
		ALL.put(name, (world, random, pos) -> new WorldGenMinable(ore, size, BlockHelper.forBlock(replaced)).generate(world, random,
				pos.add(ORE_OFFSET, 0, ORE_OFFSET)));
	}

	private static IBlockState leaves(final BlockPlanks.EnumType wood) {
		return Blocks.leaves.getDefaultState().withProperty(BlockOldLeaf.VARIANT, wood).withProperty(BlockLeaves.CHECK_DECAY, false);
	}

	private static IBlockState stone(final BlockStone.EnumType kind) {
		return Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, kind);
	}

	private static WorldGenerator tall(final BlockDoublePlant.EnumPlantType kind) {
		WorldGenDoublePlant generator = new WorldGenDoublePlant();
		generator.setPlantType(kind);
		return generator;
	}

	static Collection<String> names() {
		return ALL.keySet();
	}

	/** Null if there is none with this name. */
	static Feature find(final String name) {
		return ALL.get(name);
	}
}
