package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.urntt.version.client.water.WaterView;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.water.WaterFlow;
import com.urntt.version.water.WaterTicks;
import com.urntt.version.water.Waterlogging;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSourceImpl;
import net.minecraft.block.BlockSponge;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Blocks with water in them. */
public final class VersionWaterloggingGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	/** In front of the player's eyes, with nothing around. */
	private static final BlockPos BASE = new BlockPos(0, GROUND + 1, 2);
	private static final int WITHOUT_NEIGHBORS = 2;
	private static final int WITH_NEIGHBORS = 3;
	/** What the sides are called: down, up, north, south, west, and east. */
	private static final String SIDES = "dunswe";
	/** Water reaches as far as it can in this time, 5 ticks for each block. */
	private static final int FLOW_TICKS = 50;
	private static final int DRY_TICKS = 120;
	/** How far inside its block the sides of water are drawn. */
	private static final double INSET = 0.001;

	/**
	 * Where 26.4.1's {@code FlowingFluid.canPassThroughWall} lets water pass from a block, with 1.8.9's names: into air, into
	 * a slab at the bottom, and into one at the top.
	 */
	private static final String[][] PASSES = {
			{"stone_slab[half=bottom]", "unswe", "nswe", "u"},
			{"stone_slab[half=top]", "dnswe", "d", "nswe"},
			{"oak_stairs[facing=north,half=bottom]", "uswe", "swe", "u"},
			{"oak_stairs[facing=east,half=top]", "dnsw", "d", "nsw"},
			{"fence", "dunswe", "dnswe", "unswe"},
			{"glass_pane", "dunswe", "dnswe", "unswe"},
			{"iron_bars", "dunswe", "dnswe", "unswe"},
			{"cobblestone_wall", "dunswe", "dnswe", "unswe"},
			{"ladder[facing=north]", "dunwe", "dnwe", "unwe"},
			{"trapdoor[half=top]", "dnswe", "dnswe", "nswe"},
			{"trapdoor[half=bottom]", "unswe", "nswe", "unswe"},
			{"trapdoor[facing=north,open=true]", "dunwe", "dnwe", "unwe"},
			{"standing_sign", "dunswe", "dnswe", "unswe"},
			{"chest", "dunswe", "dnswe", "unswe"},
			{"ender_chest", "dunswe", "dnswe", "unswe"},
			{"rail", "dunswe", "dnswe", "unswe"},
			{"leaves", "", "", ""},
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the player at the place", client -> client.thePlayer.posX < 1.0);
		checkPlacing(context);
		checkPassing(context);
		checkFlow(context);
		checkSources(context);
		checkBuckets(context);
		checkDispensers(context);
		checkBeingInWater(context);
		checkOtherBlocks(context);
		checkRemoving(context);
		checkDrawing(context);
		checkSaving(context);
		context.leaveWorld();
	}

	/** Puts blocks into a source and looks whether there is still water on both sides. */
	private static void checkPlacing(final ClientGameTestContext context) {
		Item[] onTop = {Item.getItemFromBlock(Blocks.stone_slab), Item.getItemFromBlock(Blocks.oak_stairs), Item.getItemFromBlock(Blocks.oak_fence),
				Item.getItemFromBlock(Blocks.iron_bars), Item.getItemFromBlock(Blocks.glass_pane), Item.getItemFromBlock(Blocks.stained_glass_pane),
				Item.getItemFromBlock(Blocks.cobblestone_wall), Items.sign, Item.getItemFromBlock(Blocks.chest),
				Item.getItemFromBlock(Blocks.trapped_chest), Item.getItemFromBlock(Blocks.ender_chest), Item.getItemFromBlock(Blocks.rail),
				Item.getItemFromBlock(Blocks.golden_rail), Item.getItemFromBlock(Blocks.leaves), Item.getItemFromBlock(Blocks.barrier),
				Item.getItemFromBlock(Blocks.stone), Item.getItemFromBlock(Blocks.oak_fence_gate)};
		Item[] atSide = {Item.getItemFromBlock(Blocks.ladder), Item.getItemFromBlock(Blocks.trapdoor), Item.getItemFromBlock(Blocks.iron_trapdoor), Items.sign};
		String all = "stone_slab oak_stairs fence iron_bars glass_pane stained_glass_pane cobblestone_wall standing_sign chest trapped_chest ender_chest "
				+ "rail golden_rail leaves barrier, ladder trapdoor iron_trapdoor wall_sign";
		compare(context, Features.WATERLOGGING, "the blocks that keep the water of a source",
				test -> String.join(" ", kept(test, EnumFacing.UP, onTop)) + ", " + String.join(" ", kept(test, EnumFacing.SOUTH, atSide)), ", ", all);
		Settings.choose(context, Features.WATERLOGGING, GameVersion.V26_4_1);
		setBlock(context, BASE.down(), Blocks.stone.getDefaultState());
		setSilently(context, BASE, BlockStates.of("water[level=1]"));
		setHeld(context, new ItemStack(Blocks.stone_slab));
		click(context, BASE.down(), EnumFacing.UP);
		String inCurrent = look(context, BASE);
		check(inCurrent.equals("stone_slab"), "a slab in water that flows should not have water in it, but there is " + inCurrent);
		Settings.choose(context, Features.WATERLOGGING, GameVersion.VANILLA);
		clear(context);
	}

	private static List<String> kept(final ClientGameTestContext context, final EnumFacing side, final Item... items) {
		List<String> kept = new ArrayList<>();
		for (Item item : items) {
			setBlock(context, BASE.offset(side.getOpposite()), Blocks.stone.getDefaultState());
			setSilently(context, BASE, Blocks.water.getDefaultState());
			setHeld(context, new ItemStack(item));
			click(context, BASE.offset(side.getOpposite()), side);
			String there = look(context, BASE);
			check(!there.startsWith("water") && !there.startsWith("air"), item.getUnlocalizedName() + " should be placed, but there is " + there);
			if (there.endsWith("+water")) {
				kept.add(there.substring(0, there.indexOf('+')));
			}
			context.runOnClient(client -> client.thePlayer.closeScreen());
			clear(context);
		}
		return kept;
	}

	private static void checkPassing(final ClientGameTestContext context) {
		List<String> wrong = new ArrayList<>();
		String[] besides = {"air", "stone_slab[half=bottom]", "stone_slab[half=top]"};
		for (String[] passes : PASSES) {
			for (int i = 0; i < besides.length; i++) {
				IBlockState beside = BlockStates.of(besides[i]);
				String found = context.computeOnServer(server -> passing(world(server), BlockStates.of(passes[0]), beside));
				if (!found.equals(passes[i + 1])) {
					wrong.add(passes[0] + " to " + besides[i] + ": " + found + " instead of " + passes[i + 1]);
				}
			}
		}
		LOGGER.info("Water passes between {} pairs of blocks as in 26.4.1, except {}", PASSES.length * besides.length - wrong.size(), wrong);
		check(wrong.isEmpty(), "water should pass between blocks as in 26.4.1, but " + wrong);
	}

	private static String passing(final World world, final IBlockState state, final IBlockState beside) {
		StringBuilder sides = new StringBuilder();
		for (EnumFacing side : EnumFacing.values()) {
			world.setBlockState(BASE, state, WITHOUT_NEIGHBORS);
			world.setBlockState(BASE.offset(side), beside, WITHOUT_NEIGHBORS);
			if (WaterFlow.passes(world, BASE, side)) {
				sides.append(SIDES.charAt(side.getIndex()));
			}
			world.setBlockState(BASE.offset(side), Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
		}
		world.setBlockState(BASE, Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
		return sides.toString();
	}

	/** Lets water flow out of blocks on a floor. */
	private static void checkFlow(final ClientGameTestContext context) {
		movePlayerAway(context);
		compare(context, Features.WATERLOGGING, "where the water of a slab, of stairs, and of a chest on a floor flows", test ->
				flow(test, "stone_slab[half=bottom]") + ", " + flow(test, "oak_stairs[facing=north,half=bottom]") + ", " + flow(test, "chest"),
				"nowhere, nowhere, nowhere", "n12 s12 w12 e12, n34 s12 w12 e12, n12 s12 w12 e12");
		compare(context, Features.WATERLOGGING, "where the water of a fence and of a slab in the air flows", test ->
				flowInAir(test, "fence") + ", " + flowInAir(test, "stone_slab[half=bottom]"),
				"- below and - beside, - below and - beside", "8 below and 1 beside, - below and 1 beside");
		compare(context, Features.WATERLOGGING, "how far water goes on that flows onto a slab with water in its lower and one in its upper half", test ->
				flowOnto(test, "stone_slab[half=bottom]") + ", " + flowOnto(test, "stone_slab[half=top]"), "1 2, 1 2", "1 -, 1 2");
		compare(context, Features.WATERLOGGING, "what is left where water flowed once it is taken out of the slab", test -> {
			floor(test);
			setSilently(test, BASE, BlockStates.of("stone_slab[half=bottom]"));
			pour(test, BASE);
			waitForServer(test, FLOW_TICKS);
			String before = look(test, BASE.north());
			test.runOnServer(server -> Waterlogging.remove(world(server), BASE));
			waitForServer(test, DRY_TICKS);
			String after = look(test, BASE.north()) + " " + look(test, BASE);
			clear(test);
			return before + ", then " + after;
		}, "air, then air stone_slab", "water 1, then air stone_slab");
		compare(context, Features.WATERLOGGING, "a rail beside a source of water", test -> {
			floor(test);
			setSilently(test, BASE, Blocks.rail.getDefaultState());
			setBlock(test, BASE.north(), Blocks.flowing_water.getDefaultState());
			waitForServer(test, FLOW_TICKS);
			String rail = look(test, BASE);
			clear(test);
			return rail;
		}, "water 1", "rail");
		movePlayerBack(context);
	}

	private static String flowInAir(final ClientGameTestContext context, final String name) {
		setSilently(context, BASE.up(4), BlockStates.of(name));
		pour(context, BASE.up(4));
		waitForServer(context, FLOW_TICKS);
		String flow = context.computeOnServer(server ->
				level(world(server), BASE.up(3)) + " below and " + level(world(server), BASE.up(4).north()) + " beside");
		clear(context);
		return flow;
	}

	/** The levels of the water above {@code name} and behind that, when it comes from a source on the other side. */
	private static String flowOnto(final ClientGameTestContext context, final String name) {
		floor(context);
		for (BlockPos pos : new BlockPos[] {BASE.west(), BASE.up().west(2), BASE.up().west().north(), BASE.up().west().south()}) {
			setSilently(context, pos, Blocks.stone.getDefaultState());
		}
		setSilently(context, BASE, BlockStates.of(name));
		pourAlone(context, BASE);
		setBlock(context, BASE.up().west(), Blocks.flowing_water.getDefaultState());
		waitForServer(context, FLOW_TICKS);
		String flow = context.computeOnServer(server -> level(world(server), BASE.up()) + " " + level(world(server), BASE.up().east()));
		clear(context);
		return flow;
	}

	/** The levels of the water that has come out of {@code name} after a while, going away from it. */
	private static String flow(final ClientGameTestContext context, final String name) {
		floor(context);
		setSilently(context, BASE, BlockStates.of(name));
		pour(context, BASE);
		waitForServer(context, FLOW_TICKS);
		String flow = context.computeOnServer(server -> {
			List<String> sides = new ArrayList<>();
			for (EnumFacing side : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST}) {
				String levels = level(world(server), BASE.offset(side)) + level(world(server), BASE.offset(side, 2));
				if (!levels.equals("--")) {
					sides.add(SIDES.charAt(side.getIndex()) + levels);
				}
			}
			return sides.isEmpty() ? "nowhere" : String.join(" ", sides);
		});
		clear(context);
		return flow;
	}

	/** Two sources make another one between them, also in blocks. */
	private static void checkSources(final ClientGameTestContext context) {
		movePlayerAway(context);
		compare(context, Features.WATERLOGGING, "between two sources in slabs there is, on a floor, in a dry slab, in one in the air, and without the game rule",
				test -> {
					String onFloor = between(test, Blocks.air.getDefaultState(), true);
					String inSlab = between(test, BlockStates.of("stone_slab[half=bottom]"), true);
					String inAir = between(test, BlockStates.of("stone_slab[half=bottom]"), false);
					GameRuleValues.set(test, NewerGameRule.WATER_SOURCE_CONVERSION, false);
					String withoutRule = between(test, BlockStates.of("stone_slab[half=bottom]"), true);
					GameRuleValues.reset(test, NewerGameRule.WATER_SOURCE_CONVERSION);
					return String.join(", ", onFloor, inSlab, inAir, withoutRule);
				}, "air, stone_slab, stone_slab, stone_slab", "water 0, stone_slab+water, stone_slab, stone_slab");
		movePlayerBack(context);
	}

	private static String between(final ClientGameTestContext context, final IBlockState middle, final boolean hasFloor) {
		if (hasFloor) {
			floor(context);
		}
		setSilently(context, BASE.west(), BlockStates.of("stone_slab[half=bottom]"));
		setSilently(context, BASE.east(), BlockStates.of("stone_slab[half=bottom]"));
		setSilently(context, BASE, middle);
		pour(context, BASE.west());
		pour(context, BASE.east());
		waitForServer(context, FLOW_TICKS);
		String there = look(context, BASE);
		clear(context);
		return there;
	}

	/** Uses buckets and a bottle on a fence in front of the eyes. */
	private static void checkBuckets(final ClientGameTestContext context) {
		compare(context, Features.WATERLOGGING, "a fence, and what is before it, after using a water bucket, and what becomes of the bucket", test -> {
			setBlock(test, BASE, Blocks.oak_fence.getDefaultState());
			String result = use(test, Items.water_bucket, false);
			clear(test);
			return result;
		}, "fence flowing_water bucket", "fence+water air bucket");
		compare(context, Features.WATERLOGGING, "the same while sneaking", test -> {
			setBlock(test, BASE, Blocks.oak_fence.getDefaultState());
			String result = use(test, Items.water_bucket, true);
			clear(test);
			return result;
		}, "fence flowing_water bucket", "fence flowing_water bucket");
		compare(context, Features.WATERLOGGING, "the same with a lava bucket", test -> {
			setBlock(test, BASE, Blocks.oak_fence.getDefaultState());
			String result = use(test, Items.lava_bucket, false);
			clear(test);
			return result;
		}, "fence flowing_lava bucket", "fence flowing_lava bucket");
		compare(context, Features.WATERLOGGING, "the same with an empty bucket, and with a bottle, once there is water in the fence", test -> {
			List<String> results = new ArrayList<>();
			for (Item item : new Item[] {Items.bucket, Items.glass_bottle}) {
				setSilently(test, BASE, Blocks.oak_fence.getDefaultState());
				pourAlone(test, BASE);
				results.add(use(test, item, false));
				clear(test);
			}
			return String.join(", ", results);
		}, "fence air bucket, fence air glass_bottle", "fence air water_bucket, fence+water air potion");
		compare(context, Features.WATERLOGGING, "a barrier after a water bucket in survival and in creative mode", test -> {
			List<String> results = new ArrayList<>();
			for (int mode : new int[] {0, 1}) {
				test.runCommand("gamemode " + mode + " @p");
				test.waitFor("the game mode", client -> client.playerController.isInCreativeMode() == (mode == 1));
				setBlock(test, BASE, Blocks.barrier.getDefaultState());
				results.add(use(test, Items.water_bucket, false));
				clear(test);
			}
			test.runCommand("gamemode 0 @p");
			test.waitFor("survival mode", client -> !client.playerController.isInCreativeMode());
			return String.join(", ", results);
		}, "barrier flowing_water bucket, barrier flowing_water water_bucket", "barrier flowing_water bucket, barrier+water air water_bucket");
	}

	/** Uses {@code item} looking at {@link #BASE}. */
	private static String use(final ClientGameTestContext context, final Item item, final boolean isSneaking) {
		if (isSneaking) {
			context.holdKey(settings -> settings.keyBindSneak);
			context.waitFor("the player to sneak", client -> client.thePlayer.isSneaking());
			waitForAnswer(context, 2);
		}
		setHeld(context, new ItemStack(item));
		context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
		waitForAnswer(context, 2);
		String held = context.computeOnServer(server -> Item.itemRegistry.getNameForObject(player(server).getHeldItem().getItem()).getResourcePath());
		String result = look(context, BASE) + " " + look(context, BASE.north()).split(" ")[0] + " " + held;
		if (isSneaking) {
			context.releaseKey(settings -> settings.keyBindSneak);
			context.waitFor("the player to stand", client -> !client.thePlayer.isSneaking());
		}
		return result;
	}

	private static void checkDispensers(final ClientGameTestContext context) {
		compare(context, Features.WATERLOGGING, "a fence before a dispenser after a water bucket and then an empty one, and what each becomes", test -> {
			setBlock(test, BASE.up(2), BlockStates.of("dispenser[facing=down]"));
			setBlock(test, BASE.up(), Blocks.oak_fence.getDefaultState());
			String filled = dispense(test, Items.water_bucket);
			String there = look(test, BASE.up());
			String emptied = dispense(test, Items.bucket);
			String after = look(test, BASE.up());
			clear(test);
			return there + " " + filled + ", " + after + " " + emptied;
		}, "fence water_bucket, fence bucket", "fence+water bucket, fence water_bucket");
	}

	private static String dispense(final ClientGameTestContext context, final Item item) {
		String left = context.computeOnServer(server -> {
			ItemStack stack = BlockDispenser.dispenseBehaviorRegistry.getObject(item).dispense(new BlockSourceImpl(world(server), BASE.up(2)), new ItemStack(item));
			return Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath();
		});
		waitForAnswer(context, 1);
		return left;
	}

	/** The player, a falling pig, and a boat. */
	private static void checkBeingInWater(final ClientGameTestContext context) {
		BlockPos feet = new BlockPos(0, GROUND, 0);
		compare(context, Features.WATERLOGGING, "a player in signs with water: in water, with the eyes in it, on the server and the client", test -> {
			for (BlockPos pos : new BlockPos[] {feet, feet.up()}) {
				setSilently(test, pos, Blocks.standing_sign.getDefaultState());
				pourAlone(test, pos);
			}
			waitForAnswer(test, 3);
			String result = test.computeOnServer(server -> wetness(player(server))) + " " + test.computeOnClient(client -> wetness(client.thePlayer));
			clear(test);
			return result;
		}, "dry dry dry dry", "wet wet wet wet");
		compare(context, Features.WATERLOGGING, "what a pig loses that falls ten blocks onto a sign with water", test -> {
			setSilently(test, BASE, Blocks.stone.getDefaultState());
			setSilently(test, BASE.up(), Blocks.standing_sign.getDefaultState());
			pourAlone(test, BASE.up());
			String lost = test.computeOnServer(server -> {
				EntityPig pig = new EntityPig(world(server));
				pig.setLocationAndAngles(BASE.getX() + 0.5, BASE.getY() + 11.0, BASE.getZ() + 0.5, 0.0F, 0.0F);
				for (int ticks = 0; ticks < 60 && !pig.onGround; ticks++) {
					pig.onUpdate();
				}
				return String.valueOf(pig.getMaxHealth() - pig.getHealth());
			});
			clear(test);
			return lost;
		}, "7.0", "0.0");
		compare(context, Features.WATERLOGGING, "whether a boat floats on a sign with water", test -> {
			setSilently(test, BASE, Blocks.standing_sign.getDefaultState());
			pourAlone(test, BASE);
			boolean floats = test.computeOnServer(server -> {
				EntityBoat boat = new EntityBoat(world(server), BASE.getX() + 0.5, BASE.getY() + 0.5, BASE.getZ() + 0.5);
				for (int ticks = 0; ticks < 20; ticks++) {
					boat.onUpdate();
				}
				return boat.posY > BASE.getY();
			});
			clear(test);
			return String.valueOf(floats);
		}, "false", "true");
	}

	private static String wetness(final EntityPlayer player) {
		return (player.isInWater() ? "wet" : "dry") + (player.isInsideOfMaterial(Material.water) ? " wet" : " dry");
	}

	/** What other blocks find in a fence with water. */
	private static void checkOtherBlocks(final ClientGameTestContext context) {
		compare(context, Features.WATERLOGGING, "next to a fence with water, sugar cane grows, farmland is wet, and a lily pad lies on it", test -> {
			setSilently(test, BASE, Blocks.oak_fence.getDefaultState());
			pourAlone(test, BASE);
			String result = test.computeOnServer(server -> {
				World world = world(server);
				world.setBlockState(BASE.east(), Blocks.sand.getDefaultState(), WITHOUT_NEIGHBORS);
				boolean grows = Blocks.reeds.canPlaceBlockAt(world, BASE.east().up());
				world.setBlockState(BASE.east(), Blocks.farmland.getDefaultState(), WITHOUT_NEIGHBORS);
				Blocks.farmland.updateTick(world, BASE.east(), world.getBlockState(BASE.east()), world.rand);
				boolean isWet = !world.getBlockState(BASE.east()).equals(Blocks.farmland.getDefaultState())
						&& world.getBlockState(BASE.east()).getBlock() == Blocks.farmland;
				return grows + " " + isWet + " " + ((BlockLilyPad) Blocks.waterlily).canBlockStay(world, BASE.up(), Blocks.waterlily.getDefaultState());
			});
			clear(test);
			return result;
		}, "false false false", "true true true");
		compare(context, Features.WATERLOGGING, "a fence with water burns, is blown up, dries beside a sponge, and hardens lava", test -> {
			List<String> results = new ArrayList<>();
			// So high that the explosion spares the ground.
			BlockPos high = BASE.up(5);
			setSilently(test, high, Blocks.oak_fence.getDefaultState());
			pourAlone(test, high);
			results.add(test.computeOnServer(server -> String.valueOf(Blocks.oak_fence.getFlammability(world(server), high, EnumFacing.UP) > 0
					|| Blocks.oak_fence.getFireSpreadSpeed(world(server), high, EnumFacing.UP) > 0)));
			test.runOnServer(server -> world(server).newExplosion(null, high.getX() + 0.5, high.getY() + 1.5, high.getZ() + 0.5, 3.0F, false, true));
			waitForAnswer(test, 1);
			results.add(look(test, high));
			clear(test);
			setSilently(test, BASE, Blocks.oak_fence.getDefaultState());
			pourAlone(test, BASE);
			setBlock(test, BASE.up(), Blocks.sponge.getDefaultState());
			results.add(look(test, BASE) + " " + test.computeOnServer(server -> world(server).getBlockState(BASE.up()).getValue(BlockSponge.WET)));
			clear(test);
			setSilently(test, BASE, Blocks.oak_fence.getDefaultState());
			pourAlone(test, BASE);
			setSilently(test, BASE.east(), Blocks.lava.getDefaultState());
			test.runOnServer(server -> ((BlockLiquid) Blocks.lava).checkForMixing(world(server), BASE.east(), Blocks.lava.getDefaultState()));
			waitForAnswer(test, 1);
			results.add(look(test, BASE.east()).split(" ")[0]);
			clear(test);
			return String.join(", ", results);
		}, "true, air, fence false, lava", "false, fence+water, fence true, obsidian");
	}

	/** What is there after the block is broken, removed by a command, moved, and replaced. */
	private static void checkRemoving(final ClientGameTestContext context) {
		compare(context, Features.WATERLOGGING, "where a slab with water was after a player breaks it, after a command removes it, and after a piston moves it, "
				+ "and what the piston has moved", test -> {
			List<String> results = new ArrayList<>();
			setSilently(test, BASE, Blocks.stone_slab.getDefaultState());
			pourAlone(test, BASE);
			test.runOnServer(server -> player(server).theItemInWorldManager.tryHarvestBlock(BASE));
			waitForAnswer(test, 1);
			results.add(look(test, BASE).split(" ")[0]);
			clear(test);
			setSilently(test, BASE, Blocks.stone_slab.getDefaultState());
			pourAlone(test, BASE);
			test.runCommand("setblock " + BASE.getX() + " " + BASE.getY() + " " + BASE.getZ() + " air");
			waitForAnswer(test, 1);
			results.add(look(test, BASE));
			clear(test);
			setSilently(test, BASE, Blocks.stone_slab.getDefaultState());
			pourAlone(test, BASE);
			setBlock(test, BASE.west(), BlockStates.of("piston[facing=east]"));
			setBlock(test, BASE.west(2), Blocks.redstone_block.getDefaultState());
			waitForAnswer(test, 8);
			results.add(look(test, BASE) + " " + look(test, BASE.east()));
			clear(test);
			return String.join(", ", results);
		}, "air, air, piston_head stone_slab", "flowing_water, air, piston_head stone_slab");
	}

	/** The sides of the water that a chunk draws where the slab is, how high it is, and those of a source next to it. */
	private static void checkDrawing(final ClientGameTestContext context) {
		movePlayerAway(context);
		compare(context, Features.WATERLOGGING, "the sides that are drawn of the water in a fence, in a slab, in a slab beside a source, and of that source", test -> {
			List<String> results = new ArrayList<>();
			for (String name : new String[] {"fence", "stone_slab[half=bottom]"}) {
				setSilently(test, BASE, BlockStates.of(name));
				pourAlone(test, BASE);
				results.add(drawn(test, BASE));
				clear(test);
			}
			setSilently(test, BASE, BlockStates.of("stone_slab[half=bottom]"));
			pourAlone(test, BASE);
			setSilently(test, BASE.east(), Blocks.water.getDefaultState());
			results.add(drawn(test, BASE));
			results.add(drawn(test, BASE.east()));
			clear(test);
			return String.join(", ", results);
		}, "nothing, nothing, nothing, dunswe", "dunswe, unswe, unsw, dunse");
		Settings.choose(context, Features.WATERLOGGING, GameVersion.V26_4_1);
		setSilently(context, BASE, Blocks.oak_fence.getDefaultState());
		pourAlone(context, BASE);
		Settings.choose(context, Features.WATERLOGGING, GameVersion.VANILLA);
		String older = drawn(context, BASE) + " " + look(context, BASE);
		Settings.choose(context, Features.WATERLOGGING, GameVersion.V26_4_1);
		String newer = drawn(context, BASE) + " " + look(context, BASE);
		check(older.equals("nothing fence") && newer.equals("dunswe fence+water"),
				"the water should be gone with 1.8.9 and back with 26.4.1, but there was " + older + " and then " + newer);
		movePlayerBack(context);
		setSilently(context, BASE.west(), BlockStates.of("stone_slab[half=bottom]"));
		setSilently(context, BASE.east(), BlockStates.of("oak_stairs[facing=south,half=bottom]"));
		pourAlone(context, BASE.west());
		pourAlone(context, BASE.east());
		drawn(context, BASE);
		check(context.computeOnClient(client -> WaterView.around(otherView(client.theWorld), BASE).getBlockState(BASE.west()).getBlock() == Blocks.water),
				"water next to a slab should know of the water in it when another mod shows the blocks");
		context.tryTakeScreenshot("version-waterlogging");
		Settings.choose(context, Features.WATERLOGGING, GameVersion.VANILLA);
		clear(context);
	}

	/** A view of the world that only its owner knows, as OptiFine has one. */
	private static IBlockAccess otherView(final World world) {
		return (IBlockAccess) Proxy.newProxyInstance(IBlockAccess.class.getClassLoader(), new Class<?>[] {IBlockAccess.class},
				(view, method, arguments) -> method.invoke(world, arguments));
	}

	private static String drawn(final ClientGameTestContext context, final BlockPos pos) {
		// The threads that draw chunks need a moment.
		waitForAnswer(context, 10);
		context.waitForFrames(5);
		return context.computeOnClient(client -> drawnSides(client, pos));
	}

	/** Which sides of the block at {@code pos} the layer for water has in the chunk's data. */
	private static String drawnSides(final Minecraft client, final BlockPos pos) {
		ViewFrustum chunks = (ViewFrustum) Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum");
		RenderChunk chunk = (RenderChunk) Internals.call(Internals.method(ViewFrustum.class, "getRenderChunk", BlockPos.class), chunks, pos);
		if (chunk.compiledChunk.isLayerEmpty(EnumWorldBlockLayer.TRANSLUCENT) || chunk.compiledChunk.getState() == null) {
			return "nothing";
		}
		WorldRenderer.State state = chunk.compiledChunk.getState();
		int size = state.getVertexFormat().getNextOffset() / 4;
		Set<Integer> sides = new TreeSet<>();
		for (int quad = 0; quad + 3 < state.getVertexCount(); quad += 4) {
			double[] low = {2.0, 2.0, 2.0};
			double[] high = {-2.0, -2.0, -2.0};
			for (int vertex = quad; vertex < quad + 4; vertex++) {
				int[] corner = {pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15};
				for (int axis = 0; axis < 3; axis++) {
					double value = Float.intBitsToFloat(state.getRawBuffer()[vertex * size + axis]) - corner[axis];
					low[axis] = Math.min(low[axis], value);
					high[axis] = Math.max(high[axis], value);
				}
			}
			if (Math.min(low[0], Math.min(low[1], low[2])) < -INSET / 2.0 || Math.max(high[0], Math.max(high[1], high[2])) > 1.0 + INSET / 2.0) {
				continue;
			}
			if (high[0] - low[0] < INSET) {
				sides.add(low[0] < 0.5 ? EnumFacing.WEST.getIndex() : EnumFacing.EAST.getIndex());
			} else if (high[2] - low[2] < INSET) {
				sides.add(low[2] < 0.5 ? EnumFacing.NORTH.getIndex() : EnumFacing.SOUTH.getIndex());
			} else {
				sides.add(high[1] < INSET ? EnumFacing.DOWN.getIndex() : EnumFacing.UP.getIndex());
			}
		}
		StringBuilder names = new StringBuilder();
		sides.forEach(side -> names.append(SIDES.charAt(side)));
		return names.length() == 0 ? "nothing" : names.toString();
	}

	private static void checkSaving(final ClientGameTestContext context) {
		Settings.choose(context, Features.WATERLOGGING, GameVersion.V26_4_1);
		movePlayerAway(context);
		floor(context);
		setSilently(context, BASE, Blocks.oak_fence.getDefaultState());
		// It has yet to flow when the world is saved.
		pourAlone(context, BASE);
		context.runOnServer(server -> world(server).notifyBlockOfStateChange(BASE, Blocks.stone));
		context.reopenWorld();
		context.waitFor("the fence", client -> client.theWorld != null && client.theWorld.getBlockState(BASE).getBlock() == Blocks.oak_fence);
		waitForAnswer(context, 3);
		String saved = look(context, BASE);
		waitForServer(context, FLOW_TICKS);
		String flown = look(context, BASE.west());
		LOGGER.info("Once the world is loaded again, there is {}, and beside it {}", saved, flown);
		check(saved.equals("fence+water") && flown.equals("water 1"),
				"the water should be saved with when it flows, but there is " + saved + " and beside it " + flown);
		Settings.choose(context, Features.WATERLOGGING, GameVersion.VANILLA);
		clear(context);
	}

	/** What is there on both sides, or both, and the level of water that is no block's. */
	private static String look(final ClientGameTestContext context, final BlockPos pos) {
		String onServer = context.computeOnServer(server -> name(world(server), pos));
		String onClient = context.computeOnClient(client -> name(client.theWorld, pos));
		return onServer.equals(onClient) ? onServer : onServer + "/" + onClient;
	}

	private static String name(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		String name = Block.blockRegistry.getNameForObject(state.getBlock()).getResourcePath();
		if (state.getBlock() instanceof BlockLiquid) {
			return name + " " + state.getValue(BlockLiquid.LEVEL);
		}
		// What vanilla finds.
		AxisAlignedBB box = new AxisAlignedBB(pos.getX() + 0.3, pos.getY() + 0.3, pos.getZ() + 0.3, pos.getX() + 0.7, pos.getY() + 0.7, pos.getZ() + 0.7);
		return world.isAnyLiquid(box) ? name + "+water" : name;
	}

	private static String level(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		return state.getBlock().getMaterial() == Material.water ? String.valueOf(state.getValue(BlockLiquid.LEVEL)) : "-";
	}

	private static void pour(final ClientGameTestContext context, final BlockPos pos) {
		context.runOnServer(server -> Waterlogging.add(world(server), pos));
		waitForAnswer(context, 1);
	}

	/** Pours water in that stays there until something next to it changes. */
	@SuppressWarnings("unchecked")
	private static void pourAlone(final ClientGameTestContext context, final BlockPos pos) {
		context.runOnServer(server -> {
			Waterlogging.add(world(server), pos);
			((Map<?, Map<?, ?>>) Internals.get(null, WaterTicks.class, "WAITING")).get(world(server)).remove(pos);
		});
		waitForAnswer(context, 1);
	}

	private static void setHeld(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).inventory.mainInventory[0] = stack;
		});
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitFor("the player to hold " + stack, client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), stack));
		waitForAnswer(context, 1);
	}

	private static void click(final ClientGameTestContext context, final BlockPos pos, final EnumFacing side) {
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem(),
				pos, side, new Vec3(pos).addVector(0.5, 0.5, 0.5)));
		waitForAnswer(context, 2);
	}

	private static void setBlock(final ClientGameTestContext context, final BlockPos pos, final IBlockState state) {
		context.runOnServer(server -> world(server).setBlockState(pos, state, WITH_NEIGHBORS));
		waitForAnswer(context, 1);
	}

	private static void setSilently(final ClientGameTestContext context, final BlockPos pos, final IBlockState state) {
		context.runOnServer(server -> world(server).setBlockState(pos, state, WITHOUT_NEIGHBORS));
		waitForAnswer(context, 1);
	}

	private static void floor(final ClientGameTestContext context) {
		context.runOnServer(server -> BlockPos.getAllInBox(BASE.add(-9, -1, -9), BASE.add(9, -1, 9))
				.forEach(pos -> world(server).setBlockState(pos, Blocks.stone.getDefaultState(), WITHOUT_NEIGHBORS)));
		waitForAnswer(context, 1);
	}

	private static void movePlayerAway(final ClientGameTestContext context) {
		context.runCommand("tp @p 0.5 " + GROUND + " -12.5 0 0");
		context.waitFor("the player to be away", client -> client.thePlayer.posZ < -11.0);
		waitForAnswer(context, 2);
	}

	private static void movePlayerBack(final ClientGameTestContext context) {
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the player to be back", client -> client.thePlayer.posZ > 0.0);
		waitForAnswer(context, 2);
	}

	private static void clear(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			World world = world(server);
			for (int pass = 0; pass < 2; pass++) {
				for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(-10, GROUND, -8), new BlockPos(10, GROUND + 8, 12))) {
					Waterlogging.note(world.getChunkFromBlockCoords(pos), pos, false);
					if (!world.isAirBlock(pos)) {
						world.setBlockState(pos, Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
					}
				}
			}
			world.getEntities(EntityItem.class, item -> true).forEach(EntityItem::setDead);
		});
		waitForAnswer(context, 1);
	}
}
