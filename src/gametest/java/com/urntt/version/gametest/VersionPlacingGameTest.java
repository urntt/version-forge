package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.items.VanillaDoubleChestItemHandler;

/** Where blocks can be placed. */
public final class VersionPlacingGameTest implements ClientGameTest {
	/** How often the test looks again when the client does not know yet what the server did. */
	private static final int TRIES = 10;
	private static final int GROUND = 4;
	/** In front of the player, with nothing around. */
	private static final BlockPos BASE = new BlockPos(0, GROUND + 2, 3);
	private static final int WITHOUT_NEIGHBORS = 2;
	private static final int WITH_NEIGHBORS = 3;

	/**
	 * What 26.4.1's {@code BlockState.isFaceSturdy} says of the top (whole, its middle, its rim) and of which other sides are
	 * whole (down, north, south, west, east), with 1.8.9's names.
	 */
	private static final String[][] FACES = {
			{"glass", "whole+middle+rim", "dnswe"},
			{"stained_glass", "whole+middle+rim", "dnswe"},
			{"ice", "whole+middle+rim", "dnswe"},
			{"glowstone", "whole+middle+rim", "dnswe"},
			{"sea_lantern", "whole+middle+rim", "dnswe"},
			{"tnt", "whole+middle+rim", "dnswe"},
			{"leaves", "none", "-"},
			{"slime", "whole+middle+rim", "dnswe"},
			{"beacon", "whole+middle+rim", "dnswe"},
			{"mob_spawner", "whole+middle+rim", "dnswe"},
			{"barrier", "whole+middle+rim", "dnswe"},
			{"redstone_block", "whole+middle+rim", "dnswe"},
			{"stone", "whole+middle+rim", "dnswe"},
			{"soul_sand", "whole+middle+rim", "dnswe"},
			{"farmland", "none", "d"},
			{"piston[facing=up,extended=false]", "whole+middle+rim", "dnswe"},
			{"piston[facing=up,extended=true]", "none", "d"},
			{"piston[facing=north,extended=true]", "middle", "s"},
			{"stone_slab[half=top]", "whole+middle+rim", "-"},
			{"stone_slab[half=bottom]", "none", "d"},
			{"oak_stairs[facing=north,half=bottom]", "none", "dn"},
			{"oak_stairs[facing=east,half=top]", "whole+middle+rim", "e"},
			{"chest", "none", "-"},
			{"hopper", "rim", "-"},
			{"cauldron", "rim", "-"},
			{"snow_layer[layers=8]", "whole+middle+rim", "dnswe"},
			{"snow_layer[layers=4]", "none", "d"},
			{"fence", "middle", "-"},
			{"cobblestone_wall", "middle", "-"},
			{"fence_gate[facing=north]", "middle", "-"},
			{"fence_gate[facing=north,open=true]", "none", "-"},
			{"glass_pane", "middle", "-"},
			{"bed", "none", "-"},
			{"enchanting_table", "none", "d"},
			{"end_portal_frame", "none", "d"},
			{"anvil", "middle", "-"},
			{"trapdoor[half=top]", "whole+middle+rim", "-"},
			{"trapdoor[half=bottom]", "none", "d"},
			{"trapdoor[facing=north,open=true]", "none", "s"},
			{"cactus", "none", "-"},
			{"carpet", "none", "d"},
			{"cake", "none", "-"},
			{"brewing_stand", "none", "-"},
			{"daylight_detector", "none", "d"},
			{"waterlily", "none", "-"},
			{"dragon_egg", "middle", "-"},
			{"flower_pot", "none", "-"},
			{"torch", "none", "-"},
			{"ladder[facing=north]", "none", "s"},
			{"web", "none", "-"},
			{"ender_chest", "none", "-"},
			{"stone_pressure_plate", "none", "-"},
			{"brown_mushroom_block", "whole+middle+rim", "dnswe"},
			{"dispenser", "whole+middle+rim", "dnswe"},
			{"melon_block", "whole+middle+rim", "dnswe"},
			{"packed_ice", "whole+middle+rim", "dnswe"},
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the player at the place", client -> client.thePlayer.posX < 1.0);
		checkFaces(context);
		checkAttaching(context);
		checkWire(context);
		checkFloating(context);
		checkChests(context);
		checkSavedChests(context);
		context.leaveWorld();
	}

	private static void checkFaces(final ClientGameTestContext context) {
		List<String> wrong = new ArrayList<>();
		for (String[] face : FACES) {
			String found = context.computeOnServer(server -> {
				World world = world(server);
				IBlockState state = BlockStates.of(face[0]);
				// Keeps a piston extended, and a torch from falling.
				Block below = state.getBlock() instanceof BlockPistonBase ? Blocks.redstone_block : Blocks.stone;
				world.setBlockState(BASE.down(), below.getDefaultState(), WITHOUT_NEIGHBORS);
				world.setBlockState(BASE, state, WITHOUT_NEIGHBORS);
				String all = world.getBlockState(BASE).getBlock() == state.getBlock() ? faces(world, BASE) : "become " + world.getBlockState(BASE);
				world.setBlockState(BASE.down(), Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
				world.setBlockState(BASE, Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
				return all;
			});
			if (!found.equals(face[1] + " " + face[2])) {
				wrong.add(face[0] + " has " + found + " instead of " + face[1] + " " + face[2]);
			}
		}
		LOGGER.info("{} blocks hold with the faces of 26.4.1, except {}", FACES.length - wrong.size(), wrong);
		check(wrong.isEmpty(), "blocks should hold with the faces of 26.4.1, but " + wrong);
	}

	private static String faces(final World world, final BlockPos pos) {
		List<String> top = new ArrayList<>();
		String[] names = {"whole", "middle", "rim"};
		for (Supports needed : Supports.values()) {
			if (needed.isGivenBy(world, pos, EnumFacing.UP)) {
				top.add(names[needed.ordinal()]);
			}
		}
		StringBuilder others = new StringBuilder();
		for (EnumFacing side : EnumFacing.values()) {
			if (side != EnumFacing.UP && Supports.FULL.isGivenBy(world, pos, side)) {
				others.append(side.getName().charAt(0));
			}
		}
		return (top.isEmpty() ? "none" : String.join("+", top)) + " " + (others.length() == 0 ? "-" : others);
	}

	private static void checkAttaching(final ClientGameTestContext context) {
		Item[] atSide = {Item.getItemFromBlock(Blocks.torch), Item.getItemFromBlock(Blocks.lever), Item.getItemFromBlock(Blocks.stone_button),
				Item.getItemFromBlock(Blocks.ladder), Item.getItemFromBlock(Blocks.tripwire_hook)};
		Item[] onTop = {Item.getItemFromBlock(Blocks.lever), Item.getItemFromBlock(Blocks.wooden_button), Item.getItemFromBlock(Blocks.rail),
				Item.getItemFromBlock(Blocks.golden_rail), Items.redstone, Items.repeater, Items.comparator,
				Item.getItemFromBlock(Blocks.stone_pressure_plate), Items.oak_door};
		String[] sides = {"torch", "lever", "stone_button", "ladder", "tripwire_hook"};
		String[] tops = {"lever", "wooden_button", "rail", "golden_rail", "redstone_wire", "unpowered_repeater", "unpowered_comparator",
				"stone_pressure_plate", "wooden_door"};
		compare(context, Features.ATTACHING, "what a player attaches to the side of a block of glass, and what stays without it",
				test -> attach(test, Blocks.glass, EnumFacing.NORTH, atSide), "nothing", String.join(" ", sides) + ", then nothing");
		compare(context, Features.ATTACHING, "what a player puts on a block of ice, and what stays without it",
				test -> attach(test, Blocks.packed_ice, EnumFacing.UP, onTop) + ", " + attach(test, Blocks.ice, EnumFacing.UP, onTop),
				String.join(" ", tops) + ", then nothing, nothing", String.join(" ", tops) + ", then nothing, " + String.join(" ", tops) + ", then nothing");
		compare(context, Features.ATTACHING, "what a player attaches below glass, to leaves, and to a hopper",
				test -> attach(test, Blocks.glass, EnumFacing.DOWN, Item.getItemFromBlock(Blocks.lever), Item.getItemFromBlock(Blocks.stone_button)) + ", "
						+ attach(test, Blocks.leaves, EnumFacing.NORTH, atSide) + ", " + attach(test, Blocks.hopper, EnumFacing.UP, onTop),
				"nothing, nothing, " + String.join(" ", tops) + ", then nothing",
				"lever stone_button, then nothing, nothing, rail golden_rail redstone_wire unpowered_repeater unpowered_comparator stone_pressure_plate, "
						+ "then nothing");
	}

	/** Places each of {@code items} at {@code side} of a {@code block}, and then takes the block away. */
	private static String attach(final ClientGameTestContext context, final Block block, final EnumFacing side, final Item... items) {
		List<String> placed = new ArrayList<>();
		List<String> left = new ArrayList<>();
		BlockPos beside = BASE.offset(side);
		// A click opens a hopper.
		look(context, 0.0F, true);
		for (Item item : items) {
			setBlock(context, BASE, block.getDefaultState());
			setHeld(context, new ItemStack(item, 16));
			click(context, BASE, side);
			add(placed, blockAt(context, beside));
			setBlock(context, BASE, Blocks.air.getDefaultState());
			add(left, blockAt(context, beside));
			clear(context);
		}
		look(context, 0.0F, false);
		return placed.isEmpty() ? "nothing" : String.join(" ", placed) + ", then " + (left.isEmpty() ? "nothing" : String.join(" ", left));
	}

	private static void add(final List<String> names, final String name) {
		if (!name.equals("air")) {
			names.add(name);
		}
	}

	private static void checkWire(final ClientGameTestContext context) {
		compare(context, Features.ATTACHING, "how wire looks next to wire on a slab, stairs, stone, and glass, and below glass", test -> {
			List<String> looks = new ArrayList<>();
			for (String beside : new String[] {"stone_slab[half=top]", "oak_stairs[facing=west,half=top]", "oak_stairs[facing=east,half=top]", "stone", "glass"}) {
				looks.add(wire(test, BlockStates.of(beside), Blocks.air));
			}
			looks.add(wire(test, Blocks.stone.getDefaultState(), Blocks.glass));
			return String.join(" ", looks);
		}, "none none none up none up", "side side up up up up");
	}

	/** How a wire at the base connects to one on {@code beside} it, below {@code above}. */
	private static String wire(final ClientGameTestContext context, final IBlockState beside, final Block above) {
		context.runOnServer(server -> {
			World world = world(server);
			world.setBlockState(BASE.down(), Blocks.stone.getDefaultState(), WITHOUT_NEIGHBORS);
			world.setBlockState(BASE.west(), beside, WITHOUT_NEIGHBORS);
			world.setBlockState(BASE.up(), above.getDefaultState(), WITHOUT_NEIGHBORS);
			world.setBlockState(BASE, Blocks.redstone_wire.getDefaultState(), WITHOUT_NEIGHBORS);
			world.setBlockState(BASE.west().up(), Blocks.redstone_wire.getDefaultState(), WITHOUT_NEIGHBORS);
		});
		waitForAnswer(context, 2);
		String look = context.computeOnClient(client -> {
			IBlockState state = client.theWorld.getBlockState(BASE);
			IBlockState actual = state.getBlock().getActualState(state, client.theWorld, BASE);
			return actual.getProperties().entrySet().stream().filter(entry -> entry.getKey().getName().equals("west"))
					.map(entry -> entry.getValue().toString()).findFirst().orElse("no wire");
		});
		clear(context);
		return look;
	}

	private static void checkFloating(final ClientGameTestContext context) {
		Item[] items = {Item.getItemFromBlock(Blocks.oak_fence_gate), Item.getItemFromBlock(Blocks.pumpkin), Item.getItemFromBlock(Blocks.lit_pumpkin),
				Items.flower_pot};
		compare(context, Features.FREE_PLACING, "what a player places in the air next to a block, and what stays once it is alone", test -> {
			String placed = attach(test, Blocks.stone, EnumFacing.NORTH, items);
			// Beds lie on what is clicked, or in place of it.
			setBlock(test, BASE.down(), Blocks.grass.getDefaultState());
			setBlock(test, BASE, BlockStates.of("tallgrass[type=tall_grass]"));
			setHeld(test, new ItemStack(Items.bed));
			click(test, BASE, EnumFacing.UP);
			String bed = blockAt(test, BASE) + " " + blockAt(test, BASE.south());
			clear(test);
			return placed + ", " + bed;
		}, "nothing, tallgrass air", "fence_gate pumpkin lit_pumpkin flower_pot, then fence_gate pumpkin lit_pumpkin flower_pot, bed bed");
		compare(context, Features.FREE_PLACING, "whether a bed and a door go to the ground next to a block whose side is clicked", test -> {
			List<String> placed = new ArrayList<>();
			for (Item item : new Item[] {Items.bed, Items.oak_door}) {
				setBlock(test, BASE, Blocks.stone.getDefaultState());
				setBlock(test, BASE.east().down(), Blocks.stone.getDefaultState());
				setBlock(test, BASE.east().south().down(), Blocks.stone.getDefaultState());
				setHeld(test, new ItemStack(item));
				click(test, BASE, EnumFacing.EAST);
				placed.add(blockAt(test, BASE.east()));
				clear(test);
			}
			return String.join(" ", placed);
		}, "air air", "bed wooden_door");
		compare(context, Features.FREE_PLACING, "whether a flower pot stays without the block below it", test -> {
			setBlock(test, BASE, Blocks.stone.getDefaultState());
			setBlock(test, BASE.up(), Blocks.flower_pot.getDefaultState());
			setBlock(test, BASE, Blocks.air.getDefaultState());
			String left = blockAt(test, BASE.up());
			clear(test);
			return left;
		}, "air", "flower_pot");
	}

	private static void checkChests(final ClientGameTestContext context) {
		BlockPos west = BASE.west();
		BlockPos east = BASE.east();
		compare(context, Features.CHEST_PAIRS, "what chests in a row become: three that a player puts there, three with the last while sneaking, "
				+ "one to the side of a single one, one to its front, and one of another direction", test -> String.join(", ",
						chests(test, () -> {
							place(test, west, false, 0.0F);
							place(test, BASE, false, 0.0F);
							place(test, east, false, 0.0F);
						}, west, BASE, east),
						chests(test, () -> {
							place(test, west, false, 0.0F);
							place(test, BASE, true, 0.0F);
							place(test, east, false, 0.0F);
						}, west, BASE, east),
						chests(test, () -> {
							place(test, west, true, 0.0F);
							clickSneaking(test, west, EnumFacing.EAST);
						}, west, BASE),
						chests(test, () -> {
							place(test, BASE.south(), true, 0.0F);
							clickSneaking(test, BASE.south(), EnumFacing.NORTH);
						}, BASE.south(), BASE),
						chests(test, () -> {
							place(test, west, false, 0.0F);
							place(test, BASE, false, 90.0F);
						}, west, BASE)),
				"north+east north+west none, north+east north+west none, north+east north+west, east+north east+south, north+east north+west",
				"north+east north+west north, north north+east north+west, north+east north+west, north north, north east");
		compare(context, Features.CHEST_PAIRS, "what is left of two after one is broken, and of that one with a new one next to it", test -> chests(test, () -> {
			place(test, west, false, 0.0F);
			place(test, BASE, false, 0.0F);
			setBlock(test, BASE, Blocks.air.getDefaultState());
			place(test, BASE, true, 0.0F);
		}, west, BASE) + ", " + chests(test, () -> {
			place(test, west, false, 0.0F);
			place(test, BASE, false, 0.0F);
			setBlock(test, BASE, Blocks.air.getDefaultState());
			place(test, BASE, false, 0.0F);
		}, west, BASE), "north+east north+west, north+east north+west", "north north, north+east north+west");
		compare(context, Features.CHEST_PAIRS, "what two chests that a command puts next to each other become", test -> chests(test, () -> {
			setBlock(test, west, Blocks.chest.getDefaultState());
			setBlock(test, BASE, Blocks.chest.getDefaultState());
		}, west, BASE), "north+east north+west", "north+east north+west");
		context.runOnClient(client -> client.thePlayer.rotationYaw = 0.0F);
	}

	/** Chests that are not together stay apart when the world is loaded again, for the client, too. */
	private static void checkSavedChests(final ClientGameTestContext context) {
		Settings.choose(context, Features.CHEST_PAIRS, GameVersion.V26_4_1);
		place(context, BASE.west(), false, 0.0F);
		place(context, BASE, true, 0.0F);
		place(context, BASE.east(), false, 0.0F);
		String expected = "north north+east north+west";
		String before = looks(context, BASE.west(), BASE, BASE.east());
		context.tryTakeScreenshot("version-chests");
		context.reopenWorld();
		context.waitFor("the chests", client -> client.theWorld != null && client.theWorld.getBlockState(BASE.east()).getBlock() == Blocks.chest);
		waitForAnswer(context, 3);
		String after = looks(context, BASE.west(), BASE, BASE.east());
		LOGGER.info("Three chests in a row are {}, and {} once the world is loaded again", before, after);
		check(before.equals(expected) && after.equals(expected), "chests should stay as they are, " + expected + ", but are " + before + " and then " + after);
		Settings.choose(context, Features.CHEST_PAIRS, GameVersion.VANILLA);
		waitForAnswer(context, 2);
		String older = looks(context, BASE.west(), BASE, BASE.east());
		check(older.contains("north+"), "1.8.9 should put chests next to each other together again, but they are " + older);
		clear(context);
	}

	private static String chests(final ClientGameTestContext context, final Runnable placing, final BlockPos... places) {
		placing.run();
		String looks = looks(context, places);
		clear(context);
		return looks;
	}

	/** Where each chest looks and where its other half is, for its window, its drawing, its shape, and on both sides. */
	private static String looks(final ClientGameTestContext context, final BlockPos... places) {
		List<String> looks = new ArrayList<>();
		for (BlockPos pos : places) {
			String onServer = context.computeOnServer(server -> chest(world(server), pos));
			String onClient = context.computeOnClient(client -> chest(client.theWorld, pos));
			looks.add(onServer.equals(onClient) ? onServer : onServer + "/" + onClient);
		}
		return String.join(" ", looks);
	}

	private static String chest(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		if (state.getBlock() != Blocks.chest) {
			return "none";
		}
		TileEntityChest chest = (TileEntityChest) world.getTileEntity(pos);
		chest.checkForAdjacentChests();
		List<EnumFacing> drawn = new ArrayList<>();
		if (chest.adjacentChestZNeg != null) {
			drawn.add(EnumFacing.NORTH);
		}
		if (chest.adjacentChestZPos != null) {
			drawn.add(EnumFacing.SOUTH);
		}
		if (chest.adjacentChestXNeg != null) {
			drawn.add(EnumFacing.WEST);
		}
		if (chest.adjacentChestXPos != null) {
			drawn.add(EnumFacing.EAST);
		}
		Blocks.chest.setBlockBoundsBasedOnState(world, pos);
		boolean isWide = Blocks.chest.getBlockBoundsMaxX() - Blocks.chest.getBlockBoundsMinX() > 0.9
				|| Blocks.chest.getBlockBoundsMaxZ() - Blocks.chest.getBlockBoundsMinZ() > 0.9;
		// Only the server opens chests.
		boolean isLarge = world.isRemote ? isWide : Blocks.chest.getLockableContainer(world, pos).getSizeInventory() == 54;
		boolean hasPartner = VanillaDoubleChestItemHandler.get(chest) != VanillaDoubleChestItemHandler.NO_ADJACENT_CHESTS_INSTANCE;
		StringBuilder look = new StringBuilder(state.getValue(BlockChest.FACING).getName());
		drawn.forEach(side -> look.append('+').append(side.getName()));
		if (isLarge == drawn.isEmpty() || isWide == drawn.isEmpty() || hasPartner == drawn.isEmpty()) {
			look.append("(large ").append(isLarge).append(", wide ").append(isWide).append(", for machines ").append(hasPartner).append(')');
		}
		return look.toString();
	}

	/** Puts a chest at {@code pos} by a click at the block below it, which is there only for that. */
	private static void place(final ClientGameTestContext context, final BlockPos pos, final boolean isSneaking, final float yaw) {
		context.runOnServer(server -> world(server).setBlockState(pos.down(), Blocks.stone.getDefaultState(), WITHOUT_NEIGHBORS));
		waitForAnswer(context, 1);
		look(context, yaw, isSneaking);
		setHeld(context, new ItemStack(Blocks.chest, 16));
		click(context, pos.down(), EnumFacing.UP);
		look(context, yaw, false);
	}

	private static void clickSneaking(final ClientGameTestContext context, final BlockPos pos, final EnumFacing side) {
		look(context, 0.0F, true);
		setHeld(context, new ItemStack(Blocks.chest, 16));
		click(context, pos, side);
		look(context, 0.0F, false);
	}

	private static void look(final ClientGameTestContext context, final float yaw, final boolean isSneaking) {
		context.runOnClient(client -> client.thePlayer.rotationYaw = yaw);
		if (isSneaking) {
			context.holdKey(settings -> settings.keyBindSneak);
		} else {
			context.releaseKey(settings -> settings.keyBindSneak);
		}
		context.waitFor("the player to sneak or not", client -> client.thePlayer.isSneaking() == isSneaking);
		waitForAnswer(context, 2);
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

	/** What is there on both sides, or both if they still differ after a while. */
	private static String blockAt(final ClientGameTestContext context, final BlockPos pos) {
		String onServer = "";
		String onClient = "";
		for (int i = 0; i < TRIES; i++) {
			onServer = context.computeOnServer(server -> name(world(server), pos));
			onClient = context.computeOnClient(client -> name(client.theWorld, pos));
			if (onServer.equals(onClient)) {
				return onServer;
			}
			waitForAnswer(context, 1);
		}
		return onServer + "/" + onClient;
	}

	private static String name(final World world, final BlockPos pos) {
		return Block.blockRegistry.getNameForObject(world.getBlockState(pos).getBlock()).getResourcePath();
	}

	private static void clear(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int pass = 0; pass < 2; pass++) {
				for (BlockPos pos : BlockPos.getAllInBox(BASE.add(-2, -2, -2), BASE.add(2, 2, 2))) {
					world(server).setBlockState(pos, Blocks.air.getDefaultState(), WITHOUT_NEIGHBORS);
				}
			}
			world(server).getEntities(EntityItem.class, item -> true).forEach(EntityItem::setDead);
		});
		waitForAnswer(context, 1);
	}
}
