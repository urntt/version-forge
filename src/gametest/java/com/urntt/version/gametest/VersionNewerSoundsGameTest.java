package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.HeardSounds.Heard;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPressurePlateWeighted;
import net.minecraft.block.BlockSponge;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import paulscode.sound.Source;

/** {@link Features#SOUNDS} and {@link Features#BLOCK_SOUNDS}: which file the game plays, how loud, and how high. */
final class VersionNewerSoundsGameTest implements ClientGameTest {
	/** The download may fail for reasons outside the test. */
	private static final int DOWNLOAD_ATTEMPTS = 3;
	private static final int ANSWER_TICKS = 4;
	/** Close to the player, but further from them than the mod looks for a mob. */
	private static final int DISTANCE = 5;
	private static final int WITHER_SKELETON = 1;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("gamerule doMobSpawning false");
		context.runCommand("gamemode creative @a");
		context.runOnServer(server -> server.setDifficultyForAllWorlds(EnumDifficulty.EASY));
		checkWithoutFiles(context);
		download(context);
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			boolean isNewer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SOUNDS, version);
			checkAtBlocks(context, isNewer);
			checkMobs(context, isNewer);
			checkPlayers(context, isNewer);
			checkUse(context, isNewer);
			checkRange(context, isNewer);
			Settings.choose(context, Features.SOUNDS, GameVersion.VANILLA);
			Settings.choose(context, Features.BLOCK_SOUNDS, version);
			checkBlocks(context, isNewer);
			checkOwnBlocks(context, isNewer);
			Settings.choose(context, Features.BLOCK_SOUNDS, GameVersion.VANILLA);
		}
		checkBoth(context);
		context.leaveWorld();
	}

	/** Until the newer files are there, 1.8.9's sounds play. */
	private static void checkWithoutFiles(final ClientGameTestContext context) {
		if (context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty()) {
			LOGGER.warn("The newer files are already there, so what the game does without them is not tested");
			return;
		}
		Settings.choose(context, Features.SOUNDS, GameVersion.V26_4_1);
		Settings.choose(context, Features.BLOCK_SOUNDS, GameVersion.V26_4_1);
		expect(context, "a chest without the files", place(context), false, "random.chestopen 0.5 0.95 > block.chest.open 0.5 0.95");
		expect(context, "a slime without the files", place(context), false, "mob.attack 1 1 > entity.slime.attack 1 1");
		Settings.choose(context, Features.SOUNDS, GameVersion.VANILLA);
		Settings.choose(context, Features.BLOCK_SOUNDS, GameVersion.VANILLA);
	}

	private static void download(final ClientGameTestContext context) {
		for (int attempt = 1; !context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty(); attempt++) {
			check(attempt <= DOWNLOAD_ATTEMPTS, "the download should work, see the log for the reason");
			context.runOnClient(client -> NewerAssetsAccess.startDownload());
			context.waitFor("the download", client -> NewerAssetsAccess.isDownloadOver());
		}
		// The game reads the lists of sounds again when the player leaves the settings.
		context.runOnClient(client -> client.refreshResources());
	}

	/** Some blocks away from the player, on the ground. */
	private static BlockPos place(final ClientGameTestContext context) {
		return context.computeOnServer(server -> new BlockPos(player(server)).add(DISTANCE, 0, 0));
	}

	/**
	 * Lets the server play sounds of 1.8.9 at {@code pos} and checks what the player hears.
	 *
	 * @param rules a sound of 1.8.9 and one of the newer release, each with its volume and pitch; the second can be {@code =} for the
	 *              same or {@code -} for silence
	 */
	private static void expect(final ClientGameTestContext context, final String what, final BlockPos pos, final boolean isNewer, final String... rules) {
		HeardSounds.take(context);
		context.runOnServer(server -> {
			for (String rule : rules) {
				String[] words = rule.split(" ");
				world(server).playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, words[0], Float.parseFloat(words[1]),
						Float.parseFloat(words[2]));
			}
		});
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("The sounds of {} in {}: {}", what, isNewer ? "the newer release" : "1.8.9", heard);
		int index = 0;
		for (String rule : rules) {
			String[] sides = rule.split(" > ");
			String[] older = sides[0].split(" ");
			boolean hasOlder = context.computeOnClient(client -> client.getSoundHandler().getSound(HeardSounds.event("minecraft:" + older[0])) != null);
			String expected = isNewer ? sides[1] : hasOlder ? "=" : "-";
			if (expected.equals("-")) {
				check(index == heard.size() || !heard.get(index).sound().getSoundLocation().getResourcePath().equals(older[0]),
						what + ": " + rule + " should be silent, was " + heard);
				continue;
			}
			String[] newer = expected.equals("=") ? new String[] {"minecraft:" + older[0], older[1], older[2]} : expected.split(" ");
			check(index < heard.size(), what + ": " + rule + " should be heard, was " + heard);
			Heard next = heard.get(index++);
			check(context.computeOnClient(client -> next.is(newer[0], Float.parseFloat(newer[1]), Float.parseFloat(newer[2]))),
					what + ": " + rule + " should be heard, was " + next);
		}
		check(index == heard.size(), what + " should not play more than " + index + " sounds, was " + heard);
	}

	private static void set(final ClientGameTestContext context, final BlockPos pos, final IBlockState state) {
		context.runOnServer(server -> world(server).setBlockState(pos, state, 2));
		context.waitFor(state + " at " + pos, client -> client.theWorld.getBlockState(pos).getBlock() == state.getBlock());
	}

	private static void set(final ClientGameTestContext context, final BlockPos pos, final Block block) {
		set(context, pos, block.getDefaultState());
	}

	/** Which newer sound it is depends on the block at the place of the sound. */
	private static void checkAtBlocks(final ClientGameTestContext context, final boolean isNewer) {
		BlockPos pos = place(context).up();
		expect(context, "the weather and the world", pos, isNewer,
				"ambient.weather.rain 0.2 1 > weather.rain 0.2 1", "ambient.weather.rain 0.1 0.5 > weather.rain.above 0.1 0.5",
				"ambient.cave.cave 0.7 0.9 > ambient.cave 1 1", "ambient.weather.thunder 1 0.9 > =",
				"tile.piston.out 0.5 0.7 > block.piston.extend 0.5 0.7", "tile.piston.in 0.5 0.7 > block.piston.contract 0.5 0.7",
				"random.anvil_break 1 1 > block.anvil.destroy 1 1", "random.anvil_use 1 1 > block.anvil.use 1 1",
				"random.anvil_land 0.3 1 > block.anvil.land 0.3 1", "random.explode 1 1 > =", "random.fizz 0.5 1 > =",
				"dig.grass 1 0.8 > block.grass.break 1 0.8", "dig.gravel 1 0.8 > block.gravel.break 1 0.8", "dig.sand 1 0.8 > block.sand.break 1 0.8",
				"dig.stone 1 0.8 > =", "step.wood 0.15 1 > block.wood.step 0.15 1", "step.gravel 0.15 1 > block.gravel.step 0.15 1",
				"step.gravel 1 0.8 > item.hoe.till 1 1", "step.stone 0.15 1 > =");

		String[] opening = {"random.click 0.3 0.6 > ", "random.click 0.3 0.5 > "};
		click(context, pos, isNewer, Blocks.wooden_button, opening, "block.wooden_button.click_on 1 1", "block.wooden_button.click_off 1 1");
		click(context, pos, isNewer, Blocks.stone_button, opening, "block.lever.click 0.3 0.6", "block.lever.click 0.3 0.5");
		click(context, pos, isNewer, Blocks.lever, opening, "block.lever.click 0.3 0.6", "block.lever.click 0.3 0.5");
		context.runOnServer(server -> world(server).setBlockState(pos.down(), Blocks.stone.getDefaultState(), 2));
		click(context, pos, isNewer, Blocks.wooden_pressure_plate, opening, "block.wooden_pressure_plate.click_on 1 1",
				"block.wooden_pressure_plate.click_off 1 1");
		click(context, pos, isNewer, Blocks.stone_pressure_plate, opening, "block.lever.click 0.3 0.6", "block.lever.click 0.3 0.5");
		for (Block plate : new Block[] {Blocks.light_weighted_pressure_plate, Blocks.heavy_weighted_pressure_plate}) {
			check(plate instanceof BlockPressurePlateWeighted, "this is not the plate that was meant");
			click(context, pos, isNewer, plate, opening, "block.metal_pressure_plate.click_on 1 1", "block.metal_pressure_plate.click_off 1 1");
		}

		String[] chest = {"random.chestopen 0.5 0.95 > ", "random.chestclosed 0.5 0.95 > "};
		click(context, pos, isNewer, Blocks.chest, chest, "block.chest.open 0.5 0.95", "block.chest.close 0.5 0.95");
		click(context, pos, isNewer, Blocks.trapped_chest, chest, "block.chest.open 0.5 0.95", "block.chest.close 0.5 0.95");
		click(context, pos, isNewer, Blocks.ender_chest, chest, "block.ender_chest.open 0.5 0.95", "block.ender_chest.close 0.5 0.95");

		String[] door = {"random.door_open 1 0.95 > ", "random.door_close 1 0.95 > "};
		click(context, pos, isNewer, Blocks.birch_door, door, "block.wooden_door.open 1 0.95", "block.wooden_door.close 1 0.95");
		click(context, pos, isNewer, Blocks.iron_door, door, "block.iron_door.open 1 0.95", "block.iron_door.close 1 0.95");
		click(context, pos, isNewer, Blocks.trapdoor, door, "block.wooden_trapdoor.open 1 0.95", "block.wooden_trapdoor.close 1 0.95");
		click(context, pos, isNewer, Blocks.iron_trapdoor, door, "block.iron_trapdoor.open 1 0.95", "block.iron_trapdoor.close 1 0.95");
		click(context, pos, isNewer, Blocks.oak_fence_gate, door, "block.fence_gate.open 1 0.95", "block.fence_gate.close 1 0.95");
		set(context, pos, Blocks.air);

		Object[][] instruments = {{Blocks.wool, "guitar"}, {Blocks.gold_block, "bell"}, {Blocks.iron_block, "iron_xylophone"}, {Blocks.clay, "flute"},
				{Blocks.soul_sand, "cow_bell"}, {Blocks.glowstone, "pling"}, {Blocks.emerald_block, "bit"}, {Blocks.hay_block, "banjo"},
				{Blocks.packed_ice, "chime"}, {Blocks.pumpkin, "didgeridoo"}, {Blocks.dirt, "harp"}};
		for (Object[] instrument : instruments) {
			set(context, pos.down(), (Block) instrument[0]);
			playNote(context, pos, isNewer, instrument[0] + " below", "block.note_block." + instrument[1]);
		}
		set(context, pos.down(), Blocks.stone);
		playNote(context, pos, isNewer, "stone below", "minecraft:note.bd");
		set(context, pos, Blocks.air);
		set(context, pos.down(), Blocks.wool);
		expect(context, "a note without a note block", pos, isNewer, "note.harp 3 1 > block.note_block.harp 3 1", "note.snare 3 1 > =");
		set(context, pos.down(), Blocks.grass);
	}

	/** Plays both of a block's sounds. */
	private static void click(final ClientGameTestContext context, final BlockPos pos, final boolean isNewer, final Block block,
			final String[] older, final String first, final String second) {
		set(context, pos, block);
		expect(context, block.getUnlocalizedName(), pos, isNewer, older[0] + first, older[1] + second);
	}

	/** Lets the player use a note block at its lowest note, which plays the next one. */
	private static void playNote(final ClientGameTestContext context, final BlockPos pos, final boolean isNewer, final String what, final String newer) {
		// A new one has the lowest note.
		set(context, pos, Blocks.air);
		set(context, pos, Blocks.noteblock);
		HeardSounds.take(context);
		context.runOnServer(server -> Blocks.noteblock.onBlockActivated(world(server), pos, world(server).getBlockState(pos), player(server),
				EnumFacing.UP, 0.5F, 0.5F, 0.5F));
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("A note block with {}: {}", what, heard);
		check(heard.size() == 1, "a note block with " + what + " should play once, was " + heard);
		if (isNewer) {
			float pitch = (float) Math.pow(2.0, (1 - 12) / 12.0);
			check(context.computeOnClient(client -> heard.get(0).is(newer, 3.0F, pitch)), "a note block with " + what + " should play " + newer + ", was " + heard);
		} else {
			check(heard.get(0).file().getResourceDomain().equals("minecraft"), "a note block should play a sound of 1.8.9, was " + heard);
		}
	}

	private static <T extends EntityLiving> void at(final ClientGameTestContext context, final boolean isNewer, final String what,
			final Function<World, T> mob, final Consumer<T> prepare, final String... rules) {
		BlockPos pos = place(context);
		EntityLiving entity = context.computeOnServer(server -> {
			T created = mob.apply(world(server));
			created.setNoAI(true);
			// So that it only makes the sounds of the test.
			created.setSilent(true);
			prepare.accept(created);
			created.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			world(server).spawnEntityInWorld(created);
			return created;
		});
		context.waitFor(what, client -> client.theWorld.getEntityByID(entity.getEntityId()) != null);
		context.waitTicks(2);
		expect(context, what, pos, isNewer, rules);
		context.runOnServer(server -> world(server).removeEntity(entity));
		context.waitFor("the end of " + what, client -> client.theWorld.getEntityByID(entity.getEntityId()) == null);
	}

	private static <T extends EntityAgeable> Consumer<T> baby() {
		return entity -> entity.setGrowingAge(-24000);
	}

	/** Which newer sound it is depends on the mob at the place of the sound. */
	private static void checkMobs(final ClientGameTestContext context, final boolean isNewer) {
		at(context, isNewer, "a cat", EntityOcelot::new, cat -> cat.setTamed(true), "mob.cat.purr 0.4 1 > entity.cat.purr 1 1",
				"mob.cat.purreow 0.4 1 > entity.cat.purreow 1 1", "mob.cat.meow 0.4 1 > entity.cat.ambient 1 1", "mob.cat.hitt 0.4 1 > entity.cat.hurt 1 1");
		at(context, isNewer, "a kitten", EntityOcelot::new, cat -> {
			cat.setTamed(true);
			cat.setGrowingAge(-24000);
		}, "mob.cat.purreow 0.4 1.5 > entity.baby_cat.ambient 1 1.5", "mob.cat.meow 0.4 1.5 > entity.baby_cat.ambient 1 1.5",
				"mob.cat.hitt 0.4 1.5 > entity.baby_cat.hurt 1 1.5");
		at(context, isNewer, "an ocelot", EntityOcelot::new, cat -> { }, "mob.cat.hitt 0.4 1 > entity.ocelot.hurt 1 1");
		at(context, isNewer, "a chicken", EntityChicken::new, chicken -> { }, "mob.chicken.say 1 1 > entity.chicken.ambient 1 1",
				"mob.chicken.hurt 1 1 > =", "mob.chicken.step 0.15 1 > entity.chicken.step 0.15 1", "mob.chicken.plop 1 1 > =");
		at(context, isNewer, "a chick", EntityChicken::new, baby(), "mob.chicken.say 1 1.5 > entity.baby_chicken.ambient 1 1.5",
				"mob.chicken.hurt 1 1.5 > entity.baby_chicken.hurt 1 1.5", "mob.chicken.step 0.15 1 > entity.baby_chicken.step 0.15 1");
		at(context, isNewer, "a pig", EntityPig::new, pig -> { }, "mob.pig.say 1 1 > =", "mob.pig.death 1 1 > =", "mob.pig.step 0.15 1 > =");
		at(context, isNewer, "a piglet", EntityPig::new, baby(), "mob.pig.say 1 1.5 > entity.baby_pig.ambient 1 1.5",
				"mob.pig.death 1 1.5 > entity.baby_pig.death 1 1.5", "mob.pig.step 0.15 1 > entity.baby_pig.step 0.15 1");
		at(context, isNewer, "a wolf", EntityWolf::new, wolf -> { }, "mob.wolf.bark 0.4 1 > =", "mob.wolf.step 0.15 1 > =");
		at(context, isNewer, "a wolf puppy", EntityWolf::new, baby(), "mob.wolf.bark 0.4 1.5 > entity.baby_wolf.ambient 0.4 1.5",
				"mob.wolf.death 0.4 1.5 > entity.baby_wolf.death 0.4 1.5", "mob.wolf.growl 0.4 1.5 > entity.baby_wolf.growl 0.4 1.5",
				"mob.wolf.hurt 0.4 1.5 > entity.baby_wolf.hurt 0.4 1.5", "mob.wolf.panting 0.4 1.5 > entity.baby_wolf.pant 0.4 1.5",
				"mob.wolf.whine 0.4 1.5 > entity.baby_wolf.whine 0.4 1.5", "mob.wolf.step 0.15 1 > entity.baby_wolf.step 0.15 1");
		at(context, isNewer, "a horse", EntityHorse::new, horse -> { }, "mob.horse.idle 0.8 1 > =", "mob.horse.breathe 0.6 1 > entity.horse.breathe 0.6 1",
				"eating 1 1 > entity.horse.eat 1 1", "mob.horse.armor 0.5 1 > entity.horse.armor 0.5 1", "mob.horse.leather 0.5 1 > entity.horse.saddle 0.5 1",
				"mob.chickenplop 1 1 > entity.donkey.chest 1 1", "mob.horse.gallop 0.15 1 > =");
		at(context, isNewer, "a foal", EntityHorse::new, baby(), "mob.horse.idle 0.8 1.5 > entity.baby_horse.ambient 0.8 1.5",
				"mob.horse.angry 0.8 1.5 > entity.baby_horse.angry 0.8 1.5", "mob.horse.breathe 0.6 1 > entity.baby_horse.breathe 0.6 1",
				"mob.horse.death 0.8 1.5 > entity.baby_horse.death 0.8 1.5", "mob.horse.hit 0.8 1.5 > entity.baby_horse.hurt 0.8 1.5",
				"mob.horse.land 0.4 1 > entity.baby_horse.land 0.4 1", "mob.horse.soft 0.15 1 > entity.baby_horse.step 0.15 1",
				"eating 1 1.5 > entity.baby_horse.eat 1 1.5");
		at(context, isNewer, "a guardian", EntityGuardian::new, guardian -> { }, "mob.guardian.idle 1 1 > entity.guardian.ambient 1 1");
		at(context, isNewer, "a zombie", EntityZombie::new, zombie -> { }, "mob.zombie.say 1 1 > =", "mob.zombie.hurt 1 1 > =");
		at(context, isNewer, "a zombie villager", EntityZombie::new, zombie -> zombie.setVillager(true),
				"mob.zombie.say 1 1 > entity.zombie_villager.ambient 1 1", "mob.zombie.hurt 1 1 > entity.zombie_villager.hurt 1 1",
				"mob.zombie.death 1 1 > entity.zombie_villager.death 1 1", "mob.zombie.step 0.15 1 > =");
		at(context, isNewer, "a skeleton", EntitySkeleton::new, skeleton -> { }, "mob.skeleton.say 1 1 > =", "mob.skeleton.step 0.15 1 > =");
		at(context, isNewer, "a wither skeleton", EntitySkeleton::new, skeleton -> skeleton.setSkeletonType(WITHER_SKELETON),
				"mob.skeleton.say 1 1 > entity.wither_skeleton.ambient 1 1", "mob.skeleton.hurt 1 1 > entity.wither_skeleton.hurt 1 1",
				"mob.skeleton.death 1 1 > entity.wither_skeleton.death 1 1", "mob.skeleton.step 0.15 1 > entity.wither_skeleton.step 0.15 1");
		at(context, isNewer, "a slime", EntitySlime::new, slime -> { }, "mob.attack 1 1 > entity.slime.attack 1 1");
		at(context, isNewer, "a rabbit", EntityRabbit::new, rabbit -> { }, "mob.attack 1 1 > entity.rabbit.attack 1 1");
		checkPigletHurt(context, isNewer);
	}

	/** 1.8.9's pigs say the same when they are hurt. */
	private static void checkPigletHurt(final ClientGameTestContext context, final boolean isNewer) {
		// In the ground, it would suffocate.
		BlockPos ground = place(context);
		BlockPos pos = context.computeOnServer(server -> {
			BlockPos air = ground;
			while (!world(server).isAirBlock(air)) {
				air = air.up();
			}
			return air;
		});
		EntityPig pig = context.computeOnServer(server -> {
			EntityPig created = new EntityPig(world(server));
			created.setNoAI(true);
			created.setGrowingAge(-24000);
			created.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			// It cannot say anything else for a while.
			created.livingSoundTime = -1000;
			world(server).spawnEntityInWorld(created);
			return created;
		});
		context.waitFor("the piglet", client -> client.theWorld.getEntityByID(pig.getEntityId()) != null);
		context.waitTicks(2);
		HeardSounds.take(context);
		String before = context.computeOnServer(server -> pig.getHealth() + " health, not hurt for " + pig.hurtResistantTime + " ticks, at "
				+ pig.getPositionVector() + " in " + world(server).getBlockState(new BlockPos(pig)) + ", dead: " + pig.isDead);
		check(context.computeOnServer(server -> pig.attackEntityFrom(DamageSource.generic, 1.0F)), "the piglet should be hurt, had " + before);
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("A piglet that is hurt in {}: {}", isNewer ? "the newer release" : "1.8.9", heard);
		String expected = isNewer ? "entity.baby_pig.hurt" : "minecraft:mob.pig.say";
		check(heard.size() == 1 && context.computeOnClient(client -> HeardSounds.choices(expected).stream()
				.anyMatch(choice -> choice.getSoundPoolEntryLocation().equals(heard.get(0).file()))), "a hurt piglet should play " + expected + ", was " + heard);
		context.runOnServer(server -> world(server).removeEntity(pig));
	}

	private static void checkPlayers(final ClientGameTestContext context, final boolean isNewer) {
		BlockPos here = context.computeOnServer(server -> new BlockPos(player(server)));
		hold(context, null);
		expect(context, "a player", here, isNewer, "game.player.swim 0.3 1 > entity.player.swim 0.3 1",
				"game.player.swim.splash 0.1 1 > entity.player.splash 0.1 1", "game.player.swim.splash 0.5 1 > entity.player.splash.high_speed 0.5 1",
				"damage.thorns 0.5 1 > enchant.thorns.hit 0.5 1", "random.bow 1 1 > =");
		hold(context, Items.fishing_rod);
		expect(context, "a player with a fishing rod", here, isNewer, "random.bow 0.5 0.4 > entity.fishing_bobber.throw 0.5 0.4", "random.bow 1 1 > =");
		hold(context, Items.ender_eye);
		expect(context, "a player with an eye of ender", here, isNewer, "random.bow 0.5 0.4 > entity.ender_eye.launch 1 0.4", "random.bow 1 1.2 > -");
		hold(context, Items.snowball);
		expect(context, "a player with a snowball", here, isNewer, "random.bow 0.5 0.4 > =");
		hold(context, null);
	}

	private static void hold(final ClientGameTestContext context, final Item item) {
		ItemStack stack = item == null ? null : new ItemStack(item, 4);
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(player(server).inventory.currentItem, stack));
		context.waitFor("the player to hold " + stack, client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), stack));
	}

	/** What the player does themselves, whose sounds the client can play without the server. */
	private static void checkUse(final ClientGameTestContext context, final boolean isNewer) {
		BlockPos pos = context.computeOnServer(server -> new BlockPos(player(server)).add(2, 0, 0));
		set(context, pos, Blocks.oak_fence_gate);
		hold(context, null);
		checkClick(context, pos, isNewer, "block.fence_gate.open", "minecraft:random.door_open");
		checkClick(context, pos, isNewer, "block.fence_gate.close", "minecraft:random.door_close");
		set(context, pos, Blocks.air);
		hold(context, Items.iron_hoe);
		set(context, pos.down(), Blocks.dirt);
		checkClick(context, pos.down(), isNewer, "item.hoe.till", "minecraft:step.gravel");
		hold(context, null);
		set(context, pos.down(), Blocks.grass);
	}

	private static void checkClick(final ClientGameTestContext context, final BlockPos pos, final boolean isNewer, final String newer, final String older) {
		HeardSounds.take(context);
		rightClick(context, pos);
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("The player uses {}: {}", newer, heard);
		check(heard.size() == 1 && isFrom(context, heard.get(0), isNewer ? newer : older),
				"using it should play " + (isNewer ? newer : older) + ", was " + heard);
	}

	private static boolean isFrom(final ClientGameTestContext context, final Heard heard, final String event) {
		return context.computeOnClient(client -> HeardSounds.choices(event).stream().anyMatch(choice -> choice.getSoundPoolEntryLocation().equals(heard.file())));
	}

	private static void rightClick(final ClientGameTestContext context, final BlockPos pos) {
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem(), pos,
				EnumFacing.UP, new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5)));
	}

	/** How far away a sound is heard. */
	private static void checkRange(final ClientGameTestContext context, final boolean isNewer) {
		checkRange(context, "mob.ghast.scream", 10.0F, isNewer ? 80.0F : 160.0F);
		checkRange(context, "mob.zombie.say", 1.0F, 16.0F);
		checkRange(context, "random.chestopen", 0.5F, isNewer ? 12.0F : 16.0F);
		checkRange(context, "tile.piston.out", 0.5F, isNewer ? 8.0F : 16.0F);
		checkRange(context, "note.harp", 3.0F, 48.0F);
	}

	private static void checkRange(final ClientGameTestContext context, final String event, final float volume, final float expected) {
		HeardSounds.take(context);
		context.runOnClient(client -> client.theWorld.playSound(client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ, event, volume, 1.0F, false));
		List<Heard> heard = HeardSounds.take(context);
		check(heard.size() == 1, event + " should play once, was " + heard);
		// The engine has a thread of its own.
		context.waitFor("the engine to know " + event, client -> HeardSounds.source(heard.get(0).sound()) != null);
		float range = context.computeOnClient(client -> {
			Source source = HeardSounds.source(heard.get(0).sound());
			return source.distOrRoll;
		});
		LOGGER.info("{} is heard up to {} blocks away", event, range);
		check(Math.abs(range - expected) < 0.01F, event + " should be heard up to " + expected + " blocks away, was " + range);
	}

	/** Which sounds a block makes: when it breaks, when somebody walks on it, places it, hits it, and falls on it. */
	private static void checkBlocks(final ClientGameTestContext context, final boolean isNewer) {
		checkBlock(context, isNewer, Blocks.netherrack, "netherrack.break netherrack.step netherrack.break netherrack.hit netherrack.step");
		checkBlock(context, isNewer, Blocks.soul_sand, "soul_sand.break soul_sand.step soul_sand.break soul_sand.hit soul_sand.step");
		checkBlock(context, isNewer, Blocks.nether_brick, "nether_bricks.break nether_bricks.step nether_bricks.break nether_bricks.step nether_bricks.step");
		checkBlock(context, isNewer, Blocks.quartz_ore, "nether_ore.break nether_ore.step nether_ore.break nether_ore.step nether_ore.step");
		checkBlock(context, isNewer, Blocks.ice, "ice.break ice.step ice.place ice.hit ice.hit");
		checkBlock(context, isNewer, Blocks.packed_ice, "packed_ice.break packed_ice.step packed_ice.place packed_ice.hit packed_ice.hit");
		checkBlock(context, isNewer, Blocks.web, "cobweb.break cobweb.step cobweb.break cobweb.step cobweb.step");
		checkBlock(context, isNewer, Blocks.sponge, "sponge.break sponge.step sponge.break sponge.hit sponge.step");
		IBlockState wet = Blocks.sponge.getDefaultState().withProperty(BlockSponge.WET, true);
		checkBlock(context, isNewer, wet, "wet_sponge.break wet_sponge.step wet_sponge.break wet_sponge.step wet_sponge.step");
		checkBlock(context, isNewer, Blocks.iron_block, "iron.break iron.step iron.break iron.step iron.step");
		checkBlock(context, isNewer, Blocks.mob_spawner, "spawner.break spawner.step spawner.break spawner.step spawner.step");
		IBlockState slab = Blocks.stone_slab.getDefaultState();
		checkBlock(context, isNewer, slab.withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.NETHERBRICK),
				"nether_bricks.break nether_bricks.step nether_bricks.break nether_bricks.step nether_bricks.step");
		String same = "minecraft:dig.stone minecraft:step.stone minecraft:dig.stone minecraft:step.stone minecraft:step.stone";
		checkBlock(context, isNewer, slab.withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.BRICK), same);
		checkBlock(context, isNewer, Blocks.stone, same);
		// Nobody hears steps on something as flat as a repeater.
		checkBlock(context, isNewer, Blocks.unpowered_repeater, "minecraft:dig.stone - minecraft:dig.stone minecraft:step.stone -");
		checkBlock(context, isNewer, Blocks.noteblock,
				"minecraft:dig.wood minecraft:step.wood minecraft:dig.wood minecraft:step.wood minecraft:step.wood");
		checkBlock(context, isNewer, Blocks.gold_block, same);
	}

	private static void checkBlock(final ClientGameTestContext context, final boolean isNewer, final Block block, final String newer) {
		checkBlock(context, isNewer, block.getDefaultState(), newer);
	}

	/** Makes the sounds as 1.8.9 does for other players, and compares them with {@code newer} in the order of {@link #checkBlocks}. */
	private static void checkBlock(final ClientGameTestContext context, final boolean isNewer, final IBlockState state, final String newer) {
		BlockPos pos = place(context);
		Block.SoundType type = state.getBlock().stepSound;
		HeardSounds.take(context);
		context.runOnServer(server -> {
			// As in ItemBlock: the sound first, and then the client hears of the block.
			world(server).setBlockState(pos, state, 2);
			world(server).playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, type.getPlaceSound(), (type.getVolume() + 1.0F) / 2.0F,
					type.getFrequency() * 0.8F);
		});
		waitForAnswer(context, ANSWER_TICKS);
		context.runOnServer(server -> {
			double top = pos.getY() + state.getBlock().getBlockBoundsMaxY();
			world(server).playSoundEffect(pos.getX() + 0.5, top, pos.getZ() + 0.5, type.getStepSound(), type.getVolume() * 0.15F, type.getFrequency());
			world(server).playSoundEffect(pos.getX() + 0.5, top, pos.getZ() + 0.5, type.getStepSound(), type.getVolume() * 0.5F, type.getFrequency() * 0.75F);
		});
		waitForAnswer(context, ANSWER_TICKS);
		context.runOnClient(client -> client.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(type.getStepSound()),
				(type.getVolume() + 1.0F) / 8.0F, type.getFrequency() * 0.5F, pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F)));
		context.runOnServer(server -> world(server).destroyBlock(pos, false));
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> heard = HeardSounds.take(context);
		LOGGER.info("{} in {}: {}", state, isNewer ? "the newer release" : "1.8.9", heard);
		check(heard.size() == 5, state + " should make five sounds, was " + heard);
		String[] names = newer.split(" ");
		String[] older = {type.getBreakSound(), type.getStepSound(), type.getPlaceSound(), type.getStepSound(), type.getStepSound()};
		// The order in which they were made above.
		int[] order = {2, 1, 4, 3, 0};
		float[] volumes = {1.0F, 0.15F, 1.0F, 0.25F, 0.5F};
		float[] pitches = {0.8F, 1.0F, 0.8F, 0.5F, 0.75F};
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < order.length; i++) {
			int kind = order[i];
			Heard one = heard.get(i);
			if (names[kind].equals("-")) {
				continue;
			}
			boolean isOlder = !isNewer || names[kind].startsWith("minecraft:");
			String expected = !isNewer ? "minecraft:" + older[kind] : isOlder ? names[kind] : "block." + names[kind];
			// Of the newer materials, only metal is higher, as in 1.8.9.
			float pitch = pitches[kind] * (isOlder ? type.getFrequency() : 1.0F);
			if (!context.computeOnClient(client -> one.is(expected, volumes[kind], pitch))) {
				wrong.add(one + " instead of " + expected);
			}
		}
		check(wrong.isEmpty(), state + " should not play " + wrong);
	}

	/** The blocks that the player places, hits, breaks, and walks on themselves. */
	private static void checkOwnBlocks(final ClientGameTestContext context, final boolean isNewer) {
		BlockPos ground = context.computeOnServer(server -> new BlockPos(player(server)).add(2, -1, 0));
		hold(context, Item.getItemFromBlock(Blocks.netherrack));
		HeardSounds.take(context);
		rightClick(context, ground);
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> placed = HeardSounds.take(context);
		check(placed.size() == 1 && isFrom(context, placed.get(0), isNewer ? "block.netherrack.break" : "minecraft:dig.stone"),
				"placing netherrack should be heard once, was " + placed);
		hold(context, null);
		context.runOnClient(client -> client.playerController.clickBlock(ground.up(), EnumFacing.UP));
		waitForAnswer(context, ANSWER_TICKS);
		List<Heard> broken = HeardSounds.take(context);
		LOGGER.info("The player places and breaks netherrack in {}: {}, {}", isNewer ? "the newer release" : "1.8.9", placed, broken);
		check(broken.size() == 1 && isFrom(context, broken.get(0), isNewer ? "block.netherrack.break" : "minecraft:dig.stone"),
				"breaking netherrack should be heard once, was " + broken);
		context.runOnServer(server -> BlockPos.getAllInBox(ground.add(-8, 0, -8), ground.add(4, 0, 8))
				.forEach(pos -> world(server).setBlockState(pos, Blocks.soul_sand.getDefaultState(), 2)));
		context.waitFor("the soul sand", client -> client.theWorld.getBlockState(ground).getBlock() == Blocks.soul_sand);
		HeardSounds.take(context);
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(40);
		context.releaseKey(settings -> settings.keyBindForward);
		List<Heard> steps = HeardSounds.take(context);
		LOGGER.info("The player walks on soul sand in {}: {}", isNewer ? "the newer release" : "1.8.9", steps);
		check(!steps.isEmpty() && steps.stream().allMatch(step -> isFrom(context, step, isNewer ? "block.soul_sand.step" : "minecraft:step.sand")),
				"the player should be heard walking on soul sand, was " + steps);
		context.runOnServer(server -> BlockPos.getAllInBox(ground.add(-8, 0, -8), ground.add(4, 0, 8))
				.forEach(pos -> world(server).setBlockState(pos, Blocks.grass.getDefaultState(), 2)));
		context.waitFor("the grass", client -> client.theWorld.getBlockState(ground).getBlock() == Blocks.grass);
	}

	/** A note block sounds like wood now, and wood's steps have newer recordings, which belong to the other feature. */
	private static void checkBoth(final ClientGameTestContext context) {
		for (Feature feature : new Feature[] {Features.SOUNDS, Features.BLOCK_SOUNDS}) {
			Settings.choose(context, feature, GameVersion.V26_4_1);
		}
		BlockPos pos = place(context);
		set(context, pos, Blocks.noteblock);
		expect(context, "a note block that the player hits", pos, true, "step.stone 0.25 0.5 > block.wood.step 0.25 0.5");
		set(context, pos, Blocks.air);
		for (Feature feature : new Feature[] {Features.SOUNDS, Features.BLOCK_SOUNDS}) {
			Settings.choose(context, feature, GameVersion.VANILLA);
		}
	}
}
