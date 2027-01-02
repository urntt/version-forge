package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.SoundChecks.FLOOR;
import static com.urntt.version.gametest.SoundChecks.GROUND;
import static com.urntt.version.gametest.SoundChecks.PLACE;
import static com.urntt.version.gametest.SoundChecks.middle;
import static com.urntt.version.gametest.SoundChecks.stack;

import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.gametest.HeardSounds.Heard;
import com.urntt.version.sound.MoreSounds;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.audio.ISound;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import paulscode.sound.Source;

/** {@link Features#MORE_SOUNDS}: items and blocks. */
final class VersionMoreSoundsGameTest implements ClientGameTest {
	private static final Consumer<WorldServer> NOTHING = world -> { };
	private static final int SEND = 2;
	private static final int ANSWER_TICKS = 10;
	private static final int BEACON_TICKS = 80;
	private static final int SOUND_RANGE = 16;
	private static final int TRIES = 2000;
	/** Where the player stands. */
	private static final Vec3 PLAYER = new Vec3(0.5, GROUND, 0.5);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		SoundChecks.goThere(context);
		checkWithoutFiles(context);
		NewerAssetsDownload.run(context);
		// The game reads the lists of sounds again when the player leaves the settings.
		context.runOnClient(client -> client.refreshResources());
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.MORE_SOUNDS, version);
			SoundChecks checks = new SoundChecks(context, version == GameVersion.V26_4_1);
			checkBuckets(context, checks);
			checkPlacing(checks);
			checkPlants(checks);
			checkTools(context, checks);
			checkPortal(context, checks);
			checkStations(context, checks);
			checkBeacon(context, checks);
			checkFurnace(context, checks);
			checkDiving(context, checks);
			checkDistance(checks);
			checks.clear();
		}
		checkRange(context);
		Settings.choose(context, Features.MORE_SOUNDS, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** Until the newer files are there, similar sounds of 1.8.9 play. */
	private static void checkWithoutFiles(final ClientGameTestContext context) {
		if (context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty()) {
			LOGGER.warn("The newer files are already there, so what the game does without them is not tested");
			return;
		}
		Settings.choose(context, Features.MORE_SOUNDS, GameVersion.V26_4_1);
		HeardSounds.take(context);
		context.runOnServer(server -> MoreSounds.play(world(server), PLACE, MoreSounds.BUCKET_FILL));
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("Without the newer files, a bucket sounds like {}", heard);
		check(heard.size() == 1 && heard.get(0).file().toString().startsWith("minecraft:sounds/liquid/swim"),
				"a bucket should sound like water of 1.8.9 without the newer files, was " + heard);
	}

	private static void checkBuckets(final ClientGameTestContext context, final SoundChecks checks) {
		Consumer<WorldServer> water = world -> world.setBlockState(FLOOR, Blocks.water.getDefaultState(), SEND);
		checks.use("filling a bucket with water", water, stack(Items.bucket), PLAYER, "item.bucket.fill 1 1");
		checks.use("filling a bucket with lava", world -> world.setBlockState(FLOOR, Blocks.lava.getDefaultState(), SEND), stack(Items.bucket), PLAYER,
				"item.bucket.fill_lava 1 1");
		checks.use("emptying a bucket of water", NOTHING, stack(Items.water_bucket), middle(PLACE), "item.bucket.empty 1 1");
		checks.use("emptying a bucket of lava", NOTHING, stack(Items.lava_bucket), middle(PLACE), "item.bucket.empty_lava 1 1");
		checks.use("filling a bottle", water, stack(Items.glass_bottle), PLAYER, "item.bottle.fill 1 1");

		Consumer<WorldServer> cauldron = world -> world.setBlockState(PLACE, Blocks.cauldron.getDefaultState(), SEND);
		Consumer<WorldServer> full = world -> world.setBlockState(PLACE, Blocks.cauldron.getDefaultState().withProperty(BlockCauldron.LEVEL, 3), SEND);
		checks.click("filling a cauldron", cauldron, stack(Items.water_bucket), PLACE, EnumFacing.UP, middle(PLACE), "item.bucket.empty 1 1");
		checks.click("filling a bottle at a cauldron", full, stack(Items.glass_bottle), PLACE, EnumFacing.UP, middle(PLACE), "item.bottle.fill 1 1");

		for (Item bucket : new Item[] {Items.water_bucket, Items.lava_bucket}) {
			checks.clear();
			IBlockState dispenser = Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.UP);
			checks.prepare(world -> {
				world.setBlockState(PLACE, dispenser, SEND);
				((TileEntityDispenser) world.getTileEntity(PLACE)).setInventorySlotContents(0, stack(bucket));
			});
			checks.onServer("a dispenser with " + bucket.getUnlocalizedName(), middle(PLACE.up()),
					world -> Blocks.dispenser.updateTick(world, PLACE, dispenser, world.rand),
					bucket == Items.water_bucket ? "item.bucket.empty 1 1" : "item.bucket.empty_lava 1 1");
			checks.onServer("a dispenser that fills a bucket", null, world -> Blocks.dispenser.updateTick(world, PLACE, dispenser, world.rand));
		}

		Settings.choose(context, Features.WATERLOGGING, GameVersion.V26_4_1);
		checks.use("water in a fence", world -> world.setBlockState(PLACE, Blocks.oak_fence.getDefaultState(), SEND), stack(Items.water_bucket),
				middle(PLACE), "item.bucket.empty 1 1");
		Settings.choose(context, Features.WATERLOGGING, GameVersion.VANILLA);
	}

	/** What is placed with an item of its own. */
	private static void checkPlacing(final SoundChecks checks) {
		Vec3 place = middle(PLACE);
		checks.click("a door", NOTHING, stack(Items.birch_door), FLOOR, EnumFacing.UP, place, "minecraft:dig.wood 1 0.8");
		checks.click("an iron door", NOTHING, stack(Items.iron_door), FLOOR, EnumFacing.UP, place, "minecraft:dig.stone 1 1.2");
		checks.click("a sign", NOTHING, stack(Items.sign), FLOOR, EnumFacing.UP, place, "minecraft:dig.wood 1 0.8");
		checks.click("a banner", NOTHING, stack(Items.banner), FLOOR, EnumFacing.UP, place, "minecraft:dig.wood 1 0.8");
		checks.click("a skull", NOTHING, stack(Items.skull), FLOOR, EnumFacing.UP, place, "minecraft:dig.stone 1 0.8");
		checks.click("a bed", NOTHING, stack(Items.bed), FLOOR, EnumFacing.UP, place, "minecraft:dig.wood 1 0.8");
		checks.click("redstone", NOTHING, stack(Items.redstone), FLOOR, EnumFacing.UP, place, "minecraft:dig.stone 1 0.8");
		Consumer<WorldServer> wall = world -> world.setBlockState(PLACE.south(), Blocks.stone.getDefaultState(), SEND);
		checks.click("a sign at a wall", wall, stack(Items.sign), PLACE.south(), EnumFacing.NORTH, place, "minecraft:dig.wood 1 0.8");
		checks.click("a skull at a wall", wall, stack(Items.skull), PLACE.south(), EnumFacing.NORTH, place, "minecraft:dig.stone 1 0.8");
		checks.click("a sign where it does not fit", world -> world.setBlockState(PLACE, Blocks.stone.getDefaultState(), SEND), stack(Items.sign), FLOOR,
				EnumFacing.UP, null);
	}

	private static void checkPlants(final SoundChecks checks) {
		Vec3 place = middle(PLACE);
		Consumer<WorldServer> farmland = world -> world.setBlockState(FLOOR, Blocks.farmland.getDefaultState(), SEND);
		checks.click("seeds", farmland, stack(Items.wheat_seeds), FLOOR, EnumFacing.UP, place, "item.crop.plant 1 0.8");
		checks.click("a carrot", farmland, stack(Items.carrot), FLOOR, EnumFacing.UP, place, "item.crop.plant 1 0.8");
		checks.click("nether wart", world -> world.setBlockState(FLOOR, Blocks.soul_sand.getDefaultState(), SEND), stack(Items.nether_wart), FLOOR,
				EnumFacing.UP, place, "item.nether_wart.plant 1 0.8");
		checks.use("a lily pad", world -> world.setBlockState(FLOOR, Blocks.water.getDefaultState(), SEND), stack(Item.getItemFromBlock(Blocks.waterlily)),
				place, "block.lily_pad.place 1 0.8");
		IBlockState jungle = Blocks.log.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
		checks.click("cocoa beans", world -> world.setBlockState(PLACE.south(), jungle, SEND), new ItemStack(Items.dye, 1, 3), PLACE.south(),
				EnumFacing.NORTH, place, "minecraft:dig.wood 1 0.8");
		ItemStack boneMeal = new ItemStack(Items.dye, 1, 15);
		checks.click("bone meal", world -> {
			world.setBlockState(FLOOR, Blocks.farmland.getDefaultState(), SEND);
			world.setBlockState(PLACE, Blocks.wheat.getDefaultState().withProperty(BlockCrops.AGE, 1), SEND);
		}, boneMeal, PLACE, EnumFacing.UP, place, "item.bone_meal.use 1 1");
		checks.click("bone meal on cocoa", world -> {
			world.setBlockState(PLACE.south(), jungle, SEND);
			world.setBlockState(PLACE, Blocks.cocoa.getDefaultState().withProperty(BlockCocoa.FACING, EnumFacing.SOUTH), SEND);
		}, boneMeal, PLACE, EnumFacing.UP, place, "item.bone_meal.use 1 1");
	}

	private static void checkTools(final ClientGameTestContext context, final SoundChecks checks) {
		checks.use("an empty map", NOTHING, stack(Items.map), PLAYER, "ui.cartography_table.take_result 1 1");

		checks.clear();
		checks.hold(stack(Items.fishing_rod));
		HeardSounds.take(context);
		for (int clicks = 0; clicks < 2; clicks++) {
			context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
			checks.waitForClient();
			checks.waitForClient();
			if (clicks == 0) {
				checks.expect("casting a fishing rod", null);
			}
		}
		checks.expect("a fishing line that comes back", PLAYER, "entity.fishing_bobber.retrieve 1 0.333 0.5");
		checks.hold(null);
	}

	private static void frame(final World world, final BlockPos pos, final EnumFacing facing, final boolean hasEye) {
		world.setBlockState(pos, Blocks.end_portal_frame.getDefaultState().withProperty(BlockEndPortalFrame.FACING, facing)
				.withProperty(BlockEndPortalFrame.EYE, hasEye), SEND);
	}

	/** The frame of a portal around the block south of {@link SoundChecks#PLACE} that lacks one eye, in {@code PLACE}. */
	private static void frames(final World world) {
		for (int i = -1; i <= 1; i++) {
			frame(world, PLACE.add(i, 0, 0), EnumFacing.SOUTH, i != 0);
			frame(world, PLACE.add(i, 0, 4), EnumFacing.NORTH, true);
			frame(world, PLACE.add(-2, 0, 2 + i), EnumFacing.EAST, true);
			frame(world, PLACE.add(2, 0, 2 + i), EnumFacing.WEST, true);
		}
	}

	private static void checkPortal(final ClientGameTestContext context, final SoundChecks checks) {
		checks.click("an eye in a frame", world -> frame(world, PLACE, EnumFacing.SOUTH, false), stack(Items.ender_eye), PLACE, EnumFacing.UP, middle(PLACE),
				"block.end_portal_frame.fill 1 1");
		GameRuleValues.set(context, NewerGameRule.GLOBAL_SOUND_EVENTS, false);
		checks.click("the last eye without sounds for all", VersionMoreSoundsGameTest::frames, stack(Items.ender_eye), PLACE, EnumFacing.UP, middle(PLACE),
				"block.end_portal_frame.fill 1 1");
		GameRuleValues.reset(context, NewerGameRule.GLOBAL_SOUND_EVENTS);
		checks.click("the last eye", VersionMoreSoundsGameTest::frames, stack(Items.ender_eye), PLACE, EnumFacing.UP, null,
				"block.end_portal_frame.fill 1 1", "block.end_portal.spawn 1 1");
		check(context.computeOnServer(server -> world(server).getBlockState(PLACE.south(2)).getBlock() == Blocks.end_portal), "the portal should open");

		// From wherever it is, it sounds as if it were two blocks away.
		checks.clear();
		checks.prepare(VersionMoreSoundsGameTest::frames);
		checks.hold(stack(Items.ender_eye));
		HeardSounds.take(context);
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem(), PLACE,
				EnumFacing.UP, middle(PLACE)));
		checks.waitForClient();
		Vec3 eyes = new Vec3(0.5, GROUND + 1.62, 0.5);
		Vec3 direction = middle(PLACE.south(2)).subtract(eyes).normalize();
		Vec3 expected = eyes.addVector(direction.xCoord * 2.0, direction.yCoord * 2.0, direction.zCoord * 2.0);
		for (Heard heard : HeardSounds.take(context)) {
			if (heard.sound().getSoundLocation().getResourcePath().equals("block.end_portal.spawn")) {
				Vec3 from = new Vec3(heard.sound().getXPosF(), heard.sound().getYPosF(), heard.sound().getZPosF());
				LOGGER.info("The portal opens at {}, and should at {}", from, expected);
				check(from.distanceTo(expected) < 0.25, "the portal should sound at " + expected + ", was at " + from);
			}
		}
		checks.hold(null);
	}

	private static void checkStations(final ClientGameTestContext context, final SoundChecks checks) {
		checks.clear();
		checks.prepare(world -> world.setBlockState(PLACE, Blocks.enchanting_table.getDefaultState(), SEND));
		checks.onServer("enchanting a sword", middle(PLACE), world -> {
			EntityPlayerMP player = player(world.getMinecraftServer());
			player.experienceLevel = 30;
			ContainerEnchantment container = new ContainerEnchantment(player.inventory, world, PLACE);
			container.tableInventory.setInventorySlotContents(0, stack(Items.iron_sword));
			container.tableInventory.setInventorySlotContents(1, new ItemStack(Items.dye, 3, 4));
			container.onCraftMatrixChanged(container.tableInventory);
			check(container.enchantItem(player, 0) && container.tableInventory.getStackInSlot(0).isItemEnchanted(), "the sword should be enchanted");
			player.experienceLevel = 0;
		}, "block.enchantment_table.use 1 0.9 1");

		checks.clear();
		checks.prepare(world -> world.setBlockState(PLACE, Blocks.brewing_stand.getDefaultState(), SEND));
		checks.onServer("a brewing stand", middle(PLACE), world -> {
			TileEntityBrewingStand stand = (TileEntityBrewingStand) world.getTileEntity(PLACE);
			stand.setInventorySlotContents(0, stack(Items.potionitem));
			stand.setInventorySlotContents(3, stack(Items.nether_wart));
			// This starts it.
			stand.update();
			stand.setField(0, 1);
			stand.update();
			check(stand.getStackInSlot(0).getMetadata() != 0, "the potion should be ready");
		}, "block.brewing_stand.brew 1 1");
	}

	/** Lets the server reach the tick in which beacons look around. */
	private static void waitForBeacon(final ClientGameTestContext context, final SoundChecks checks) {
		GameRuleValues.waitForServer(context, context.computeOnServer(
				server -> BEACON_TICKS - (int) (world(server).getTotalWorldTime() % BEACON_TICKS)));
		checks.waitForClient();
	}

	private static void base(final World world, final Block block) {
		for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-1, 0, 0), PLACE.add(1, 0, 2))) {
			world.setBlockState(pos, block.getDefaultState(), SEND);
		}
	}

	private static void checkBeacon(final ClientGameTestContext context, final SoundChecks checks) {
		BlockPos beacon = PLACE.add(0, 1, 1);
		Vec3 place = middle(beacon);
		checks.clear();
		checks.prepare(world -> base(world, Blocks.iron_block));
		waitForBeacon(context, checks);
		HeardSounds.take(context);
		context.runOnServer(server -> world(server).setBlockState(beacon, Blocks.beacon.getDefaultState(), SEND));
		waitForBeacon(context, checks);
		checks.expect("a beacon that turns on", place, "block.beacon.activate 1 1", "block.beacon.ambient 1 1");
		waitForBeacon(context, checks);
		checks.expect("a beacon", place, "block.beacon.ambient 1 1");
		checks.onServer("the choice of a power", place,
				world -> ((TileEntityBeacon) world.getTileEntity(beacon)).setField(1, Potion.moveSpeed.id), "block.beacon.power_select 1 1");
		checks.prepare(world -> world.setBlockState(PLACE, Blocks.stone.getDefaultState(), SEND));
		HeardSounds.take(context);
		waitForBeacon(context, checks);
		checks.expect("a beacon without its base", place, "block.beacon.deactivate 1 1");
		waitForBeacon(context, checks);
		checks.expect("a beacon that stays off", place);
		checks.prepare(world -> base(world, Blocks.iron_block));
		waitForBeacon(context, checks);
		checks.expect("a beacon that is repaired", place, "block.beacon.activate 1 1", "block.beacon.ambient 1 1");
		checks.onServer("a beacon that is broken", place, world -> world.setBlockToAir(beacon), "block.beacon.deactivate 1 1");
	}

	private static void checkFurnace(final ClientGameTestContext context, final SoundChecks checks) {
		for (Block furnace : new Block[] {Blocks.furnace, Blocks.lit_furnace}) {
			checks.clear();
			checks.prepare(world -> world.setBlockState(PLACE, furnace.getDefaultState(), SEND));
			HeardSounds.take(context);
			context.runOnClient(client -> {
				Random random = new Random(5L);
				for (int i = 0; i < TRIES; i++) {
					furnace.randomDisplayTick(client.theWorld, PLACE, client.theWorld.getBlockState(PLACE), random);
				}
			});
			int crackles = 0;
			for (Heard heard : HeardSounds.take(context)) {
				ISound sound = heard.sound();
				if (sound.getSoundLocation().getResourcePath().equals("block.furnace.fire_crackle")) {
					crackles++;
					check(sound.getVolume() == 1.0F && sound.getPitch() == 1.0F && sound.getXPosF() == PLACE.getX() + 0.5F && sound.getYPosF() == PLACE.getY()
							&& sound.getZPosF() == PLACE.getZ() + 0.5F, "a furnace should crackle at the bottom of its middle, was " + heard);
				}
			}
			LOGGER.info("{} crackles {} times in {} ticks", furnace, crackles, TRIES);
			boolean crackling = checks.isNewer() && furnace == Blocks.lit_furnace;
			check(crackling ? crackles > TRIES / 10 * 0.8 && crackles < TRIES / 10 * 1.2 : crackles == 0,
					furnace + " should crackle " + (crackling ? "every tenth time" : "never") + ", did " + crackles + " times");
		}
	}

	/** The player's head gets under water and out of it. */
	private static void checkDiving(final ClientGameTestContext context, final SoundChecks checks) {
		checks.clear();
		BlockPos feet = new BlockPos(PLAYER);
		for (boolean isUnder : new boolean[] {true, false}) {
			HeardSounds.take(context);
			context.runOnServer(server -> world(server).setBlockState(feet.up(), (isUnder ? Blocks.water : Blocks.air).getDefaultState(), SEND));
			context.waitFor("the player's head", client -> client.thePlayer.isInsideOfMaterial(Material.water) == isUnder);
			context.waitTicks(1);
			checks.expect(isUnder ? "getting under water" : "getting out of water", null,
					isUnder ? "ambient.underwater.enter 1 1" : "ambient.underwater.exit 1 1");
		}
	}

	/** Only those who are close enough hear it. */
	private static void checkDistance(final SoundChecks checks) {
		for (double distance : new double[] {SOUND_RANGE - 0.5, SOUND_RANGE + 0.5}) {
			String[] sounds = distance < SOUND_RANGE ? new String[] {"item.bucket.fill 1 1"} : new String[0];
			checks.onServer("a bucket " + distance + " blocks away", new Vec3(PLAYER.xCoord + distance, PLAYER.yCoord, PLAYER.zCoord),
					world -> MoreSounds.play(world, PLAYER.xCoord + distance, PLAYER.yCoord, PLAYER.zCoord, MoreSounds.BUCKET_FILL, 1.0F, 1.0F), sounds);
		}
	}

	/** How far the engine lets a sound be heard. */
	private static void checkRange(final ClientGameTestContext context) {
		String[] events = {"block.beacon.ambient", "particle.soul_escape", "item.bucket.fill"};
		float[] ranges = {7.0F, 12.0F, 16.0F};
		for (int i = 0; i < events.length; i++) {
			String event = events[i];
			HeardSounds.take(context);
			context.runOnClient(client -> NewerSounds.play(event, client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ, 1.0F, 1.0F));
			Heard heard = HeardSounds.take(context).get(0);
			// The engine has a thread of its own.
			context.waitFor("the engine to know " + event, client -> HeardSounds.source(heard.sound()) != null);
			float range = context.computeOnClient(client -> {
				Source source = HeardSounds.source(heard.sound());
				return source.distOrRoll;
			});
			LOGGER.info("{} is heard up to {} blocks away", event, range);
			check(range == ranges[i], event + " should be heard up to " + ranges[i] + " blocks away, was " + range);
		}
	}
}
