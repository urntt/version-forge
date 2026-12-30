package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.data.EntityNames;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

/** Runs {@code /execute}, selectors, places, and forms of 1.8.9's commands as newer versions have them, and commands for data. */
final class VersionExecuteGameTest implements ClientGameTest {
	private static final int GROUND = 4;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		setUp(context);
		checkOff(context);
		checkExecute(context);
		checkCompletions(context);
		checkSelectors(context);
		checkLocalCoordinates(context);
		checkForms(context);
		checkData(context);
		checkItems(context);
		// Last, as some of them attack.
		checkSummoned(context);
		context.leaveWorld();
	}

	/** A pig that looks to the west with two tags, a second one farther away, and a sheep. */
	private static void setUp(final ClientGameTestContext context) {
		context.runCommand("gamerule doMobSpawning false");
		context.runCommand("scoreboard objectives add points dummy");
		context.runCommand("summon Pig 10.5 4 0.5 {NoAI:1b,CustomName:\"First\",Rotation:[90f,0f]}");
		context.runCommand("summon Pig 20.5 4 0.5 {NoAI:1b,CustomName:\"Second\",Saddle:1b,Rotation:[0f,0f]}");
		context.runCommand("summon Sheep 0.5 4 10.5 {NoAI:1b,CustomName:\"Wool\",Rotation:[180f,0f]}");
		context.runOnServer(server -> player(server).setPositionAndRotation(0.5, GROUND, 0.5, 0.0F, 0.0F));
	}

	private static void checkOff(final ClientGameTestContext context) {
		expect(context, "execute as @a run say hi", "0 .+");
		expect(context, "testfor @s", "0 .*");
		expect(context, "setblock ^ ^ ^1 stone", "0 '\\^' is not a valid number");
		expect(context, "effect give @a speed", "0 .*");
		expect(context, "experience query @p levels", "0 Unknown command.*");
		expect(context, "data get entity @p Health", "0 Unknown command.*");
		expect(context, "item replace entity @p weapon with stone", "0 Unknown command.*");
		expect(context, "tag @p add seen", "0 Unknown command.*");
	}

	private static void checkExecute(final ClientGameTestContext context) {
		choose(context, Features.EXECUTE_COMMAND);
		String name = context.computeOnServer(server -> player(server).getName());
		// Conditions.
		expect(context, "execute if block 0 3 0 grass", "1 Test passed");
		expect(context, "execute if block 0 3 0 minecraft:stone", "0 Test failed");
		expect(context, "execute unless block 0 3 0 stone", "1 Test passed");
		expect(context, "execute if blocks 0 0 0 3 3 3 20 0 20 all", "1 Test passed, count: 64");
		expect(context, "execute if blocks 0 0 0 3 4 3 20 0 20 masked", "1 Test passed, count: 64");
		expect(context, "execute if entity @e[type=pig]", "1 Test passed, count: 2");
		expect(context, "execute if entity @e[type=cow]", "0 Test failed");
		expect(context, "execute if data entity @e[type=pig,limit=1,sort=nearest] CustomName", "1 Test passed, count: 1");
		expect(context, "execute if dimension overworld", "1 Test passed");
		expect(context, "execute in the_nether if dimension the_nether", "1 Test passed");
		expect(context, "execute if loaded 0 0 0", "1 Test passed");
		expect(context, "execute if loaded 100000 0 0", "0 Test failed");
		expect(context, "execute if biome 0 0 0 plains", "1 Test passed");
		context.runCommand("scoreboard players set one points 1");
		context.runCommand("scoreboard players set five points 5");
		expect(context, "execute if score one points < five points", "1 Test passed");
		expect(context, "execute if score five points matches 1..4", "0 Test failed");
		expect(context, "execute if score five points matches 5..", "1 Test passed");
		// Who, where, and in which direction.
		expect(context, "execute as @e[type=pig] at @s run setblock ~ ~3 ~ glass", "2 Block placed Block placed");
		expectBlock(context, new BlockPos(10, 7, 0), "glass");
		expectBlock(context, new BlockPos(20, 7, 0), "glass");
		expect(context, "execute positioned 5.7 4.2 5.7 align xz run summon ArmorStand ~ ~ ~ {CustomName:\"Aligned\",NoGravity:1b}",
				"1 Object successfully summoned");
		expectPlace(context, "Aligned", 5.0, 4.2, 5.0);
		expect(context, "execute as @e[type=sheep] at @s positioned ^ ^ ^2 run summon ArmorStand ~ ~ ~ {CustomName:\"Before\",NoGravity:1b}",
				"1 Object successfully summoned");
		expectPlace(context, "Before", 0.5, GROUND, 8.5);
		expect(context, "execute positioned 0 10 0 facing 10 10 0 positioned ^ ^1 ^3 run summon ArmorStand ~ ~ ~ {CustomName:\"Faced\",NoGravity:1b}",
				"1 Object successfully summoned");
		expectPlace(context, "Faced", 3.5, 11.0, 0.5);
		expect(context, "execute as @e[type=sheep] at @s anchored eyes positioned ^ ^ ^ run summon ArmorStand ~ ~ ~ {CustomName:\"Eyes\",NoGravity:1b}",
				"1 Object successfully summoned");
		expectPlace(context, "Eyes", 0.5, GROUND + 0.95 * 1.3, 10.5);
		expect(context, "execute rotated 90 0 positioned 0 12 0 positioned ^ ^ ^2 run summon ArmorStand ~ ~ ~ {CustomName:\"Turned\",NoGravity:1b}",
				"1 Object successfully summoned");
		expectPlace(context, "Turned", -1.5, 12.0, 0.5);
		expect(context, "execute positioned as @e[name=Wool] rotated as @e[name=First] positioned ^ ^ ^2 "
				+ "run summon ArmorStand ~ ~ ~ {CustomName:\"Borrowed\",NoGravity:1b}", "1 Object successfully summoned");
		expectPlace(context, "Borrowed", -1.5, GROUND, 10.5);
		expect(context, "execute positioned 0 4 10 facing entity @e[name=First] feet positioned ^ ^ ^5 "
				+ "run summon ArmorStand ~ ~ ~ {CustomName:\"Between\",NoGravity:1b}", "1 Object successfully summoned");
		expectPlace(context, "Between", 0.5 + 5.0 * Math.sqrt(0.5), GROUND, 10.5 - 5.0 * Math.sqrt(0.5));
		context.runCommand("summon Chicken 40.5 4 0.5 {CustomName:\"Rider\",Riding:{id:\"Pig\",NoAI:1b,CustomName:\"Ridden\"}}");
		expect(context, "execute as @e[name=Rider] on vehicle run testfor @s", "1 Found Ridden");
		expect(context, "execute as @e[name=Ridden] on passengers run testfor @s", "1 Found Rider");
		expect(context, "execute as @e[name=First] on passengers run testfor @s", "0");
		context.runOnServer(server -> world(server).loadedEntityList.stream().filter(entity -> entity.getName().matches("Ridden|Rider"))
				.forEach(Entity::setDead));
		waitForAnswer(context, 2);
		expect(context, "execute positioned over world_surface run testforblock ~ ~-1 ~ grass", "1 Successfully found the block at 0,3,0.");
		// What comes of a command.
		expect(context, "execute store result score count points if entity @e[type=pig]", "1 Test passed, count: 2");
		expectScore(context, "count", 2);
		expect(context, "execute store success score count points if entity @e[type=cow]", "0 Test failed");
		expectScore(context, "count", 0);
		expect(context, "execute store result entity @e[type=sheep,limit=1] Color byte 2 if entity @e[type=pig]", "1 Test passed, count: 2");
		String color = context.computeOnServer(server -> world(server).getEntities(EntitySheep.class, sheep -> true).get(0).getFleeceColor().getName());
		LOGGER.info("The sheep is {}", color);
		check(color.equals("yellow"), "the sheep should have color 4, yellow, not " + color);
		expect(context, "execute store success entity @e[type=sheep,limit=1] Color byte 14.5 if entity @e[type=pig]", "1 .*");
		color = context.computeOnServer(server -> world(server).getEntities(EntitySheep.class, sheep -> true).get(0).getFleeceColor().getName());
		check(color.equals("red"), "the sheep should have color 14, red, not " + color);
		expect(context, "execute store result score count points run fill 5 20 5 6 21 6 stone", "1 8 blocks filled");
		expectScore(context, "count", 8);
		expect(context, "execute as @e[type=pig] if entity @s[name=Second] run testfor @s", "1 Found Second");
		expect(context, "execute as " + name + " run testfor @s", "1 Found " + name);
		expect(context, "execute summon Creeper run entitydata @s {CustomName:\"New\"}", "1 Entity data updated.*|1 .*");
		expect(context, "kill @e[type=Creeper]", "1 Killed New");
		// Mistakes.
		expect(context, "execute if", "0 The command is incomplete, at: .*");
		expect(context, "execute as @e[type=pig]", "0 The command is incomplete, at: .*");
		expect(context, "execute as @e[type=cow] run say hi", "0");
		expect(context, "execute if entity @e[typ=pig]", "0 There is no selector option typ, at: .*<--\\[HERE\\]");
		// 1.8.9's own form.
		expect(context, "execute " + name + " ~ ~ ~ setblock ~ ~5 ~ stone", "1 Block placed");
		expectBlock(context, new BlockPos(0, GROUND + 5, 0), "stone");
	}

	/** Also for commands that have no completions, or do not exist. */
	private static void checkCompletions(final ClientGameTestContext context) {
		String found = "";
		for (String command : new String[] {"execute run gamemode cr", "execute run seed ", "execute run nothing ", "execute as @a run execute at @a run kil",
				"execute as @a "}) {
			found += context.computeOnServer(server -> server.getTabCompletions(new TestSender(world(server), BlockPos.ORIGIN, 4), "/" + command, BlockPos.ORIGIN));
		}
		LOGGER.info("What someone could type after /execute: {}", found);
		check(found.equals("[creative][][][kill][align, anchored, as, at, facing, if, in, on, positioned, rotated, run, store, summon, unless]"),
				"the completions are not right: " + found);
		// Which has nothing to do with that.
		expect(context, "seed", "1 .*");
	}

	/** Every kind of entity comes as itself, although 1.8.9 chooses some of them at random, and can be shown to players. */
	private static void checkSummoned(final ClientGameTestContext context) {
		context.runCommand("kill @e[type=!Player]");
		List<String> names = EntityNames.summonable();
		Map<String, List<String>> others = new TreeMap<>();
		int seen = 0;
		for (String name : names) {
			List<String> kinds = context.computeOnServer(server -> {
				List<Entity> before = everything(world(server));
				new TestSender(world(server), BlockPos.ORIGIN, 4).use(server, "execute positioned 0.5 100 40.5 summon " + name + " run testfor @s");
				List<Entity> made = everything(world(server));
				made.removeAll(before);
				return made.stream().map(entity -> entity instanceof EntityLightningBolt ? "lightning_bolt" : EntityNames.of(entity))
						.collect(Collectors.toList());
			});
			// Some bring others along.
			if (!kinds.contains(name)) {
				others.put(name, kinds);
			}
			context.waitTicks(2);
			seen += context.computeOnClient(client -> client.theWorld.loadedEntityList.stream().anyMatch(VersionExecuteGameTest::isMade)) ? 1 : 0;
			context.runOnServer(server -> world(server).loadedEntityList.stream().filter(VersionExecuteGameTest::isMade).forEach(Entity::setDead));
			context.waitTicks(1);
		}
		LOGGER.info("Of {} kinds, /execute summon makes others of {}; a player sees {}", names.size(), others, seen);
		check(names.size() > 60 && others.isEmpty(), "every kind should come as itself, but there is " + others + " of " + names);
		check(seen > names.size() * 3 / 4, "a player should see most kinds, not " + seen);
	}

	private static List<Entity> everything(final WorldServer world) {
		List<Entity> everything = new ArrayList<>(world.loadedEntityList);
		everything.addAll(world.weatherEffects);
		return everything;
	}

	private static boolean isMade(final Entity entity) {
		return entity.posY > 50.0;
	}

	private static void checkSelectors(final ClientGameTestContext context) {
		String name = context.computeOnServer(server -> player(server).getName());
		choose(context, Features.TARGET_SELECTORS);
		expectAs(context, "testfor @s", "1 Found " + name);
		expect(context, "testfor @e[type=pig, limit=1, sort=nearest]", "1 Found First");
		expect(context, "testfor @e[type=pig, limit=1, sort=furthest]", "1 Found Second");
		expect(context, "testfor @n[type=!pig,type=!player,type=!armor_stand,type=!item]", "1 Found Wool");
		expect(context, "testfor @e[type=pig,distance=..12]", "1 Found First");
		expect(context, "testfor @e[type=pig,distance=12..]", "1 Found Second");
		expect(context, "testfor @e[type=pig,nbt={Saddle:1b}]", "1 Found Second");
		expect(context, "testfor @e[type=pig,x_rotation=-5..5,y_rotation=80..100]", "1 Found First");
		expect(context, "testfor @e[type=pig,x=15,y=0,z=-5,dx=10,dy=10,dz=10]", "1 Found Second");
		expect(context, "testfor @a[gamemode=survival,level=0]", "1 Found " + name);
		expect(context, "testfor @a[gamemode=!survival]", "0");
		context.runCommand("scoreboard players set " + name + " points 7");
		expect(context, "testfor @a[scores={points=5..}]", "1 Found " + name);
		expect(context, "testfor @a[scores={points=..5}]", "0");
		expect(context, "testfor @e[type=pig,name=\"First\"]", "1 Found First");
		expect(context, "testfor @p[r=5]", "1 Found " + name);
		expect(context, "testfor @e[type=pig,limit=0]", "0 .*The number must not be less than 1, but is 0.*");
		choose(context, Features.DATA_COMMANDS);
		expect(context, "tag @e[type=pig] add animal", "1 Added tag 'animal' to 2 entities");
		expect(context, "tag @e[name=Second] add far", "1 Added tag 'far' to Second");
		expect(context, "tag @e[name=Second] add far", "0 Target either already has the tag or has too many tags");
		expect(context, "tag @e[name=Second] list", "1 Second has 2 tag\\(s\\): animal, far");
		expect(context, "testfor @e[tag=animal,tag=!far]", "1 Found First");
		expect(context, "tag @e[type=pig] remove far", "1 Removed tag 'far' from Second");
	}

	private static void checkLocalCoordinates(final ClientGameTestContext context) {
		choose(context, Features.LOCAL_COORDINATES);
		// Looks to the west, so its left is the south.
		context.runOnServer(server -> player(server).setPositionAndRotation(0.5, GROUND, 0.5, 90.0F, 0.0F));
		expectAs(context, "setblock ^1 ^ ^3 gold_block", "1 Block placed");
		expectBlock(context, new BlockPos(-3, GROUND, 1), "gold_block");
		expectAs(context, "setblock ^1 ~ ^3 gold_block", "0 .*");
		context.runOnServer(server -> {
			server.getConfigurationManager().setCommandsAllowedForAll(true);
			server.getCommandManager().executeCommand(player(server), "tp ^ ^ ^2");
		});
		Vec3 place = context.computeOnServer(server -> player(server).getPositionVector());
		LOGGER.info("Two blocks before the player: {}", place);
		check(place.distanceTo(new Vec3(-1.5, GROUND, 0.5)) < 1.0E-6, "/tp ^ ^ ^2 should move the player to -1.5 4.0 0.5, not to " + place);
	}

	private static void checkForms(final ClientGameTestContext context) {
		String name = context.computeOnServer(server -> player(server).getName());
		choose(context, Features.COMMAND_FORMS);
		expect(context, "effect give @a speed 10 1", "1 Applied effect Speed to " + name);
		expectEffect(context, "speed 200 1 true");
		expect(context, "effect give @a speed 5 0", "0 Unable to apply this effect \\(target is either immune to effects, or has something stronger\\)");
		expect(context, "effect give @a minecraft:speed infinite 2 true", "1 Applied effect Speed to " + name);
		expectEffect(context, "speed 2147483647 2 false");
		expect(context, "effect give @e[type=!player] slowness", "1 Applied effect Slowness to \\d+ targets");
		expect(context, "effect clear @a haste", "0 Target doesn't have the requested effect");
		expect(context, "effect clear @a speed", "1 Removed effect Speed from " + name);
		expect(context, "effect clear @a", "0 Target has no effects to remove");
		expect(context, "effect @a 1 10 1", "1 Given Speed \\(ID 1\\) \\* 1 to .* for 10 seconds");
		expect(context, "effect @a clear", "1 Took all effects from .*");
		expect(context, "experience add @a 5 levels", "1 Gave 5 experience levels to " + name);
		expect(context, "xp query @a[limit=1] levels", "1 " + name + " has 5 experience levels");
		expect(context, "experience set @a 10 points", "1 Set 10 experience points on " + name);
		expect(context, "experience query @p points", "1 " + name + " has 10 experience points");
		expect(context, "experience set @a 17", "0 Cannot set experience points above the maximum points for the player's current level");
		expect(context, "experience add @a -11 points", "1 Gave -11 experience points to " + name);
		expect(context, "experience query @p levels", "1 " + name + " has 4 experience levels");
		expect(context, "experience query @p points", "1 " + name + " has 14 experience points");
		expect(context, "xp -4L @a", "1 .*");
		expect(context, "setblock 2 10 2 wool[color=red]", "1 Changed the block at 2, 10, 2");
		expect(context, "testforblock 2 10 2 wool 14", "1 .*");
		expect(context, "testforblock 2 10 2 wool[color=red]", "1 Found the block at 2, 10, 2");
		expect(context, "testforblock 2 10 2 wool[color=blue]", "0 There is another block at 2, 10, 2");
		expect(context, "setblock 2 10 2 wool[color=red]", "0 Could not set the block");
		expect(context, "setblock 2 10 2 stone keep", "0 Could not set the block");
		expect(context, "setblock 2 10 2 chest[facing=west]{CustomName:\"Box\"}", "1 Changed the block at 2, 10, 2");
		expect(context, "testforblock 2 10 2 chest[facing=west]{CustomName:\"Box\"}", "1 Found the block at 2, 10, 2");
		expect(context, "setblock 2 10 2 wool[colour=red]", "0 The block wool has no property colour, at: .*");
		expect(context, "setblock 2 10 2 stone 3", "1 Block placed");
		expect(context, "fill 30 10 30 32 12 32 stone[variant=andesite] outline", "1 Successfully filled 26 block\\(s\\)");
		expect(context, "fill 30 10 30 32 12 32 glass replace stone[variant=andesite]", "1 Successfully filled 26 block\\(s\\)");
		expect(context, "fill 30 10 30 32 12 32 glass keep", "1 Successfully filled 1 block\\(s\\)");
		expect(context, "clone 30 10 30 32 12 32 40 10 30 filtered normal glass", "1 27 blocks cloned");
		expect(context, "fill 30 10 30 32 12 32 wool[color=red]", "1 Successfully filled 27 block\\(s\\)");
		expect(context, "clone 30 10 30 32 12 32 50 10 30 filtered normal wool[color=red]", "1 27 blocks cloned");
	}

	private static void checkData(final ClientGameTestContext context) {
		expect(context, "data get entity @e[name=First,limit=1] Pos[0]", "1 First has the following entity data: 10.5d");
		expect(context, "data get entity @e[name=First,limit=1] Pos[0] 2", "1 Pos\\[0\\] on First after scale factor of 2.00 is 21");
		expect(context, "data get entity @e[name=First,limit=1] Nothing", "0 Found no elements matching Nothing");
		expect(context, "data merge entity @e[name=First,limit=1] {Saddle:1b}", "1 Modified entity data of First");
		expect(context, "data merge entity @e[name=First,limit=1] {Saddle:1b}", "0 Nothing changed. The specified properties already have these values");
		expect(context, "data merge storage test:values {list:[1,2,3],text:\"hello\",inner:{a:1b}}", "1 Modified storage test:values");
		expect(context, "data modify storage test:values list append value 4", "1 Modified storage test:values");
		expect(context, "data modify storage test:values list prepend value 0", "1 Modified storage test:values");
		expect(context, "data modify storage test:values list insert 1 value 9", "1 Modified storage test:values");
		expect(context, "data get storage test:values list", "1 Storage test:values has the following contents: \\[0, 9, 1, 2, 3, 4\\]");
		expect(context, "data modify storage test:values text set string storage test:values text 1 3", "1 Modified storage test:values");
		expect(context, "data get storage test:values text", "1 Storage test:values has the following contents: \"el\"");
		expect(context, "data modify storage test:values inner.b set from entity @e[name=First,limit=1] CustomName", "1 Modified storage test:values");
		expect(context, "data get storage test:values inner{a:1b}.b", "1 Storage test:values has the following contents: \"First\"");
		expect(context, "data remove storage test:values list[2]", "1 Modified storage test:values");
		expect(context, "data get storage test:values list[-1]", "1 .* 4");
		expect(context, "data get storage test:values",
				"1 Storage test:values has the following contents: \\{inner: \\{a: 1b, b: \"First\"\\}, list: \\[0, 9, 2, 3, 4\\], text: \"el\"\\}");
		expect(context, "setblock 3 10 3 chest", "1 .*");
		expect(context, "data merge block 3 10 3 {Items:[{Slot:0b,id:\"minecraft:stone\",Count:5b}]}", "1 Modified block data of 3, 10, 3");
		expect(context, "data get block 3 10 3 Items[{Slot:0b}].Count", "1 3, 10, 3 has the following block data: 5b");
		expect(context, "data get block 3 11 3", "0 The target block is not a block entity");
		expect(context, "data get entity @p", "1 Player\\d+ has the following entity data: .*Health: 20s.*");
		expect(context, "data merge entity @p {Health:1f}", "0 Unable to modify player data");
	}

	private static void checkItems(final ClientGameTestContext context) {
		String name = context.computeOnServer(server -> player(server).getName());
		expect(context, "item replace entity @p weapon.mainhand with diamond_sword 1", "1 Replaced 1 slot\\(s\\) on " + name + " with \\[Diamond Sword\\]");
		expect(context, "item replace entity @p armor.chest with iron_chestplate", "1 Replaced 1 slot\\(s\\) on " + name + " with \\[Iron Chestplate\\]");
		expect(context, "execute if items entity @p armor.chest iron_chestplate", "1 Test passed, count: 1");
		check(context.computeOnServer(server -> player(server).inventory.armorInventory[2] != null), "the chestplate should be on the chest");
		expect(context, "item replace block 3 10 3 container.5 from entity @p weapon.mainhand", "1 Replaced 1 slot\\(s\\) at 3, 10, 3");
		expect(context, "item replace entity @p container.0 with wool 20 14", "1 Replaced 1 slot\\(s\\) on " + name + " with \\[Red Wool\\]");
		expect(context, "item replace entity @p container.99 with stone", "0 .*");
		expect(context, "execute if items entity @p container.* wool", "1 Test passed, count: 20");
		expect(context, "execute if items entity @p container.* stone", "0 Test failed");
		expect(context, "execute if slots entity @p armor.*", "1 Test passed, count: 4");
		expect(context, "execute store result block 3 10 3 Items[{Slot:5b}].Count byte 1 if items entity @p container.* wool", "1 .*");
		expect(context, "data get block 3 10 3 Items[{Slot:5b}].Count", "1 3, 10, 3 has the following block data: 20b");
		String held = context.computeOnServer(server -> {
			ItemStack stack = player(server).inventory.getStackInSlot(0);
			return stack.stackSize + " " + stack.getMetadata() + " " + player(server).inventory.armorInventory[2].getDisplayName();
		});
		LOGGER.info("After /item: {}", held);
		check(held.equals("20 14 Iron Chestplate"), "/item should put 20 14 Iron Chestplate there, not " + held);
	}

	private static void choose(final ClientGameTestContext context, final Feature feature) {
		Settings.choose(context, feature, GameVersion.V26_4_1);
	}

	/** What the command answers someone at the origin who is no entity. */
	private static void expect(final ClientGameTestContext context, final String command, final String expected) {
		compare(command, context.computeOnServer(server -> new TestSender(world(server), new BlockPos(0, GROUND, 0), 4).use(server, command)), expected);
	}

	/** What the command answers the player. */
	private static void expectAs(final ClientGameTestContext context, final String command, final String expected) {
		compare(command, context.computeOnServer(server -> new TestSender(world(server), BlockPos.ORIGIN, 4, player(server)).use(server, command)),
				expected);
	}

	private static void compare(final String command, final String answer, final String expected) {
		LOGGER.info("/{}: {}", command, answer);
		check(answer.matches(expected), "/" + command + " should answer " + expected + ", but answers " + answer);
	}

	private static void expectBlock(final ClientGameTestContext context, final BlockPos pos, final String expected) {
		String block = context.computeOnServer(server -> world(server).getBlockState(pos).getBlock().getRegistryName());
		check(block.equals("minecraft:" + expected), "there should be " + expected + " at " + pos + ", not " + block);
	}

	private static void expectScore(final ClientGameTestContext context, final String holder, final int expected) {
		int score = context.computeOnServer(server -> world(server).getScoreboard()
				.getValueFromObjective(holder, world(server).getScoreboard().getObjective("points")).getScorePoints());
		check(score == expected, "the score of " + holder + " should be " + expected + ", not " + score);
	}

	private static void expectPlace(final ClientGameTestContext context, final String name, final double x, final double y, final double z) {
		String place = context.computeOnServer(server -> {
			for (Entity entity : world(server).loadedEntityList) {
				if (entity.getName().equals(name)) {
					return String.format("%.3f %.3f %.3f", entity.posX, entity.posY, entity.posZ);
				}
			}
			return "nowhere";
		});
		String expected = String.format("%.3f %.3f %.3f", x, y, z);
		LOGGER.info("{} stands at {}", name, place);
		check(place.equals(expected), name + " should stand at " + expected + ", not at " + place);
	}

	private static void expectEffect(final ClientGameTestContext context, final String expected) {
		String effect = context.computeOnServer(server -> player(server).getActivePotionEffects().stream()
				.map(active -> Potion.potionTypes[active.getPotionID()].getName().replace("potion.moveSpeed", "speed") + " "
						+ active.getDuration() + " " + active.getAmplifier() + " " + active.getIsShowParticles()).findFirst().orElse("none"));
		LOGGER.info("The player's effect: {}", effect);
		check(effect.equals(expected), "the player should have the effect " + expected + ", not " + effect);
	}
}
