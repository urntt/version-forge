package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.world.ChangedBiomes;
import com.urntt.version.command.show.BossBars;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import com.urntt.version.gametest.DrawnVertices.Batch;
import com.urntt.version.mixin.client.sound.PlayingSoundsAccessor;
import com.urntt.version.mixin.client.sound.SoundManagerAccessor;
import com.urntt.version.network.BiomesPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.GuiIngameForge;

/** Uses the commands of newer versions for entities, the world, functions, teams, boss bars, and sounds. */
final class VersionNewerCommandsGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos ORIGIN = new BlockPos(0, GROUND, 0);
	private static final int FAR = 40;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		context.runCommand("gamerule doMobSpawning false");
		for (String command : new String[] {"attribute", "damage", "ride", "rotate", "spectate", "swing", "fillbiome", "forceload", "place",
				"function", "random", "return", "schedule", "team", "teammsg", "bossbar", "stopsound", "stopwatch"}) {
			expect(context, command, "0 Unknown command.*");
		}
		checkEntities(context);
		checkWorld(context);
		checkFunctions(context);
		checkTeams(context);
		checkBossBars(context);
		checkSounds(context);
		context.leaveWorld();
	}

	// Entities

	private static void checkEntities(final ClientGameTestContext context) {
		choose(context, Features.ENTITY_COMMANDS);
		context.runCommand("summon Pig 10.5 4 0.5 {NoAI:1b,CustomName:\"First\",Rotation:[90f,0f]}");
		context.runCommand("summon Boat 15.5 4 0.5 {CustomName:\"Boat\"}");
		String pig = "@e[name=First,limit=1]";
		expect(context, "attribute " + pig + " max_health get", "1 The value of attribute Max Health for entity First is 10\\.0");
		expect(context, "attribute " + pig + " minecraft:max_health base set 14", "1 The base value for attribute Max Health for entity First set to 14\\.0");
		expect(context, "attribute " + pig + " max_health modifier add test:more 0.5 add_multiplied_base",
				"1 Added modifier test:more to attribute .* for entity First");
		expect(context, "attribute " + pig + " max_health modifier add test:more 0.5 add_multiplied_base",
				"0 Modifier test:more is already present on attribute .* for entity First");
		expect(context, "attribute " + pig + " max_health get", "1 The value of attribute Max Health for entity First is 21\\.0");
		expect(context, "attribute " + pig + " max_health modifier value get test:more", "1 The value of modifier test:more on attribute Max Health for entity First is 0\\.5");
		expect(context, "attribute " + pig + " max_health modifier remove test:more", "1 Removed modifier test:more from attribute .* for entity First");
		expect(context, "attribute " + pig + " max_health get", "1 The value of attribute Max Health for entity First is 14\\.0");
		expect(context, "attribute " + pig + " max_health base reset", "1 The base value for attribute Max Health for entity First reset to default 10\\.0");
		expect(context, "attribute " + pig + " attack_damage get", "0 Entity First has no attribute .*");
		expect(context, "attribute " + pig + " luck get", "0 1\\.8\\.9 has no attribute luck, at: .*");

		expect(context, "damage " + pig + " 3", "1 Applied 3\\.0 damage to First");
		expectHealth(context, "First", 7.0F);
		expect(context, "damage " + pig + " 2 in_wall", "0 Target is invulnerable to the given damage type");
		context.waitTicks(25);
		expect(context, "damage " + pig + " 2.5 in_wall", "1 Applied 2\\.5 damage to First");
		expectHealth(context, "First", 4.5F);
		expect(context, "damage " + pig + " 1 sonic_boom", "0 1\\.8\\.9 has no damage of the kind sonic_boom, at: .*");
		expect(context, "damage @e[name=Boat,limit=1] 1000000000 out_of_world", "1 Applied 1\\.0E9 damage to Boat");

		context.runCommand("summon Boat 15.5 4 0.5 {CustomName:\"Boat\"}");
		expect(context, "ride " + pig + " mount @e[name=Boat,limit=1]", "1 First started riding Boat");
		expect(context, "ride " + pig + " mount @e[name=Boat,limit=1]", "0 First is already riding Boat");
		String ridden = context.computeOnServer(server -> find(server, "First").ridingEntity.getName());
		check(ridden.equals("Boat"), "the pig should ride the boat, not " + ridden);
		expect(context, "ride " + pig + " dismount", "1 First stopped riding Boat");
		expect(context, "ride " + pig + " dismount", "0 First is not riding any vehicle");
		expect(context, "ride " + pig + " mount @p", "0 Players can't be ridden");
		expect(context, "ride " + pig + " mount " + pig, "0 Can't mount entity on itself or any of its passengers");

		expect(context, "rotate " + pig + " 45 -10", "1 Rotated First");
		expectView(context, "First", 45.0F, -10.0F);
		expect(context, "rotate " + pig + " ~10 ~", "1 Rotated First");
		context.runCommand("tp " + pig + " 10.5 4 0.5");
		expect(context, "rotate " + pig + " facing 10.5 4 5.5", "1 Rotated First");
		expectView(context, "First", 0.0F, Float.NaN);
		expect(context, "rotate @p 180 0", "1 Rotated Player\\d+");
		context.waitFor("the client to turn", client -> Math.abs(client.thePlayer.rotationYaw) == 180.0F);

		waitForAnswer(context, 2);
		expect(context, "swing " + pig, "1 Made First swing an arm");
		float swing = context.computeOnServer(server -> ((EntityLivingBase) find(server, "First")).isSwingInProgress ? 1.0F : 0.0F);
		check(swing == 1.0F, "the pig should swing");
		expect(context, "swing @e[name=Boat,limit=1]", "0 No living entities were found to swing");

		expect(context, "spectate " + pig + " @p", "0 Player\\d+ is not in spectator mode");
		context.runCommand("gamemode 3 @p");
		expect(context, "spectate " + pig + " @p", "1 Now spectating First");
		context.waitFor("the view of the pig", client -> client.getRenderViewEntity() != client.thePlayer);
		String player = context.computeOnServer(server -> player(server).getName());
		String back = context.computeOnServer(server -> new TestSender(world(server), ORIGIN, 4, player(server)).use(server, "spectate"));
		LOGGER.info("/spectate as {}: {}", player, back);
		check(back.equals("1 No longer spectating an entity"), "/spectate should end it, but answers " + back);
		context.waitFor("the player's own view", client -> client.getRenderViewEntity() == client.thePlayer);
		context.runCommand("gamemode 0 @p");
		context.runCommand("kill @e[type=Pig]");
		context.runCommand("kill @e[type=Boat]");
	}

	private static Entity find(final MinecraftServer server, final String name) {
		for (Entity entity : world(server).loadedEntityList) {
			if (entity.getName().equals(name) && !entity.isDead) {
				return entity;
			}
		}
		throw new AssertionError("There is no " + name);
	}

	private static void expectHealth(final ClientGameTestContext context, final String name, final float expected) {
		float health = context.computeOnServer(server -> ((EntityLivingBase) find(server, name)).getHealth());
		check(health == expected, name + " should have a health of " + expected + ", not " + health);
	}

	private static void expectView(final ClientGameTestContext context, final String name, final float yaw, final float pitch) {
		String view = context.computeOnServer(server -> find(server, name).rotationYaw + " " + find(server, name).rotationPitch);
		LOGGER.info("{} looks to {}", name, view);
		String[] angles = view.split(" ");
		check(Math.abs(Float.parseFloat(angles[0]) - yaw) < 0.01F && (Float.isNaN(pitch) || Math.abs(Float.parseFloat(angles[1]) - pitch) < 0.01F),
				name + " should look to " + yaw + " " + pitch + ", not " + view);
	}

	// The world

	private static void checkWorld(final ClientGameTestContext context) {
		choose(context, Features.WORLD_COMMANDS);
		expect(context, "fillbiome 0 0 0 10 10 10 desert", "1 121 biome entry/entries set between 0, 0, 0 and 10, 10, 10");
		expect(context, "fillbiome 0 0 0 10 10 10 desert", "0 No biome entries were changed");
		expect(context, "fillbiome 0 0 0 20 10 3 minecraft:ice_plains replace desert", "0 1\\.8\\.9 has no biome ice_plains, at: .*");
		expect(context, "fillbiome 0 0 0 20 10 3 minecraft:snowy_plains replace desert", "1 44 biome entry/entries set between 0, 0, 0 and 20, 10, 3");
		expect(context, "fillbiome 0 0 0 1 1 1 lush_caves", "0 1\\.8\\.9 has no biome lush_caves, at: .*");
		waitForAnswer(context, 2);
		String biomes = context.computeOnClient(client -> biome(client, 0, 0) + " " + biome(client, 5, 5) + " " + biome(client, 10, 10) + " "
				+ biome(client, 11, 11));
		LOGGER.info("The client's biomes: {}", biomes);
		check(biomes.equals("Ice Plains Desert Desert Plains"), "the client should know the biomes, but has " + biomes);
		byte[] far = context.computeOnClient(client -> {
			byte[] desert = new byte[256];
			Arrays.fill(desert, (byte) BiomeGenBase.desert.biomeID);
			ChangedBiomes.onTold(new BiomesPayload(FAR, 0, desert));
			return client.theWorld.getChunkFromChunkCoords(FAR, 0).getBiomeArray();
		});
		check(IntStream.range(0, far.length).allMatch(column -> far[column] != BiomeGenBase.desert.biomeID),
				"the chunk that stands for all that are too far away should not get the biome, but has " + Arrays.toString(far));

		// Chunks far from every player.
		expect(context, "forceload query", "0 No force loaded chunks were found in .*overworld");
		expect(context, "forceload add 8000 8000", "1 Marked chunk \\[500, 500\\] in .*overworld to be force loaded");
		expect(context, "forceload add 8000 8000", "0 No chunks were marked for force loading");
		expect(context, "forceload add 8000 8000 8031 8000", "1 Marked chunk \\[501, 500\\] in .*overworld to be force loaded");
		expect(context, "forceload query 8000 8000", "1 Chunk at \\[500, 500\\] in .*overworld is marked for force loading");
		expect(context, "forceload query 0 0", "0 Chunk at \\[0, 0\\] in .*overworld is not marked for force loading");
		expect(context, "forceload query", "1 2 force loaded chunks were found in .*overworld at: \\[500, 500\\], \\[501, 500\\]");
		context.waitTicks(10);
		context.runCommand("summon Item 8005 200 8005 {Item:{id:stone,Count:1},CustomName:\"Kept\"}");
		waitForServer(context, 30);
		String kept = context.computeOnServer(server -> isLoaded(world(server)) + " " + (find(server, "Kept").posY < 200.0));
		LOGGER.info("The chunk stays loaded, and what is in it moves: {}", kept);
		check(kept.equals("true true"), "forced chunks should stay loaded and go on, but: " + kept);
		context.leaveWorld();
		context.reopenWorld();
		waitForServer(context, 5);
		expect(context, "forceload query 8000 8000", "1 .*");
		check(context.computeOnServer(server -> isLoaded(world(server))), "the chunk should be loaded again with the world");
		expect(context, "forceload remove all", "1 Unmarked all force loaded chunks in .*overworld");
		waitForServer(context, 200);
		check(!context.computeOnServer(server -> isLoaded(world(server))), "the chunk should be unloaded once nothing keeps it");

		expect(context, "place feature oak 30 4 30", "1 Placed \"oak\" at 30, 4, 30");
		check(context.computeOnServer(server -> world(server).getBlockState(new BlockPos(30, 6, 30)).getBlock()) == Blocks.log, "there should be a tree");
		expect(context, "place feature minecraft:cherry 30 4 30", "0 There is no feature .*cherry.*");
		expect(context, "place structure desert_pyramid 0 4 80", "1 Generated structure \"desert_pyramid\" at 0, 4, 80");
	}

	private static boolean isLoaded(final WorldServer world) {
		return world.theChunkProviderServer.chunkExists(500, 500);
	}

	private static String biome(final Minecraft client, final int x, final int z) {
		return client.theWorld.getBiomeGenForCoords(new BlockPos(x, 0, z)).biomeName;
	}

	// Functions

	private static void checkFunctions(final ClientGameTestContext context) {
		choose(context, Features.FUNCTION_COMMANDS);
		context.runCommand("scoreboard objectives add calls dummy");
		context.runOnServer(server -> {
			write(server, "pack.mcmeta", "{'pack': {'pack_format': 1, 'description': ''}}");
			write(server, "data/test/function/two.mcfunction", "# a comment\nscoreboard players add two calls 1\n\nscoreboard players add two \\\n  calls 1\n");
			write(server, "data/test/function/deep/early.mcfunction", "scoreboard players add early calls 1\nreturn 7\nscoreboard players add early calls 10");
			write(server, "data/test/function/fails.mcfunction", "return fail");
			write(server, "data/test/function/runs.mcfunction", "return run function test:deep/early");
			write(server, "data/test/function/filled.mcfunction", "$scoreboard players add $(who) calls $(count)");
			write(server, "data/test/function/self.mcfunction", "scoreboard players add self calls 1\nfunction test:self");
			write(server, "data/test/function/ticks.mcfunction", "scoreboard players add ticks calls 1");
			write(server, "data/test/function/later.mcfunction", "scoreboard players add later calls 1");
			write(server, "data/test/function/loads.mcfunction", "scoreboard players add loads calls 1");
			write(server, "data/test/tags/function/both.json", "{'values': ['test:two', 'test:deep/early']}");
			write(server, "data/minecraft/tags/function/tick.json", "{'values': ['test:ticks']}");
			write(server, "data/minecraft/tags/function/load.json", "{'values': ['test:loads']}");
		});
		expect(context, "function test:two", "0 There is no function test:two");
		expect(context, "reload", "\\d.*");
		waitForServer(context, 5);
		expectScore(context, "loads", 1, 1);
		int late = lateness(context);
		waitForServer(context, 5);
		check(lateness(context) == late, "the function for each tick should run once in each");
		expect(context, "function test:two", "0 Running function test:two");
		expectScore(context, "two", 2, 2);
		expect(context, "function test:deep/early", "1 Running function test:deep/early Function test:deep/early returned 7");
		expectScore(context, "early", 1, 1);
		expect(context, "function test:fails", "0 Running function test:fails.*");
		expect(context, "function test:runs", "1 Running function test:runs Function test:runs returned 7");
		expect(context, "function test:filled {who:\"named\",count:3}", "0 Running function test:filled");
		expectScore(context, "named", 3, 3);
		expect(context, "function test:filled {who:\"named\"}", "0 Running function test:filled The function test:filled needs an argument named count");
		expect(context, "function test:filled", "0 Running function test:filled The function test:filled needs arguments");
		expect(context, "function #test:both", "1 Running functions test:two, test:deep/early.*");
		expectScore(context, "two", 4, 4);
		choose(context, Features.EXECUTE_COMMAND);
		expect(context, "execute if function test:deep/early run testfor @p", "1 Found .*");
		expect(context, "execute if function test:fails run testfor @p", "0");
		expect(context, "execute unless function test:two run testfor @p", "1 Found .*");
		expect(context, "execute store result storage test:stored value int 1 run function test:deep/early", "1 .*");
		choose(context, Features.DATA_COMMANDS);
		expect(context, "data get storage test:stored", "1 Storage test:stored has the following contents: \\{value: 7\\}");
		expect(context, "function test:nothing", "0 There is no function test:nothing");
		expect(context, "function test:self", ".*");
		int self = context.computeOnServer(server -> score(server, "self"));
		LOGGER.info("A function that runs itself runs {} times", self);
		check(self > 100, "a function that runs itself should only end after many times, not after " + self);

		expect(context, "schedule function test:later 10t", "1 Scheduled function 'test:later' in 10 tick\\(s\\) at gametime \\d+");
		expect(context, "schedule function test:later 1s", "1 Scheduled function 'test:later' in 20 tick\\(s\\) at gametime \\d+");
		waitForServer(context, 14);
		expectScore(context, "later", 0, 0);
		waitForServer(context, 10);
		expectScore(context, "later", 1, 1);
		expect(context, "schedule function test:later 100t append", "1 .*");
		expect(context, "schedule function test:later 200t append", "1 .*");
		List<String> scheduled = context.computeOnServer(server -> server.getTabCompletions(new TestSender(world(server), ORIGIN, 4), "/schedule clear ", ORIGIN));
		check(scheduled.equals(Collections.singletonList("test:later")), "/schedule clear should be completed with test:later, not " + scheduled);
		expect(context, "schedule clear test:later", "1 Removed 2 schedule\\(s\\) with ID test:later");
		expect(context, "schedule clear test:later", "0 No schedules with ID test:later");

		expect(context, "random value 3..3", "0 The range of the random value must be at least 1");
		expect(context, "random value 5..1", "0 .+");
		expect(context, "random value 1..1000000 test:sequence", "1 Randomized value: \\d+");
		String first = context.computeOnServer(server -> roll(server) + " " + roll(server));
		context.runCommand("random reset test:sequence");
		expect(context, "random value 1..1000000 test:sequence", "1 Randomized value: \\d+");
		String second = context.computeOnServer(server -> roll(server) + " " + roll(server));
		LOGGER.info("A sequence and the same again: {}, {}", first, second);
		check(first.equals(second), "a sequence should start again, but " + first + " is followed by " + second);

		context.runOnServer(server -> write(server, "data/minecraft/tags/function/tick.json", "{'values': []}"));
		expect(context, "reload", "\\d.*");
		int ticks = context.computeOnServer(server -> score(server, "ticks"));
		waitForServer(context, 5);
		expectScore(context, "ticks", ticks, ticks);
	}

	private static String roll(final MinecraftServer server) {
		return new TestSender(world(server), ORIGIN, 4).use(server, "random value 1..1000000 test:sequence");
	}

	private static void write(final MinecraftServer server, final String name, final String text) {
		VersionTriggersGameTest.write(server, name, text);
	}

	private static int score(final MinecraftServer server, final String holder) {
		Scoreboard scores = world(server).getScoreboard();
		return scores.getValueFromObjective(holder, scores.getObjective("calls")).getScorePoints();
	}


	/** How many more ticks the server had than the function for each tick. */
	private static int lateness(final ClientGameTestContext context) {
		int lateness = context.computeOnServer(server -> server.getTickCounter() - score(server, "ticks"));
		LOGGER.info("The function for each tick has run {} times less than the server has ticked", lateness);
		return lateness;
	}

	private static void expectScore(final ClientGameTestContext context, final String holder, final int min, final int max) {
		int score = context.computeOnServer(server -> score(server, holder));
		LOGGER.info("The score of {}: {}", holder, score);
		check(score >= min && score <= max, "the score of " + holder + " should be from " + min + " to " + max + ", not " + score);
	}

	// Teams

	private static void checkTeams(final ClientGameTestContext context) {
		choose(context, Features.TEAM_COMMANDS);
		String name = context.computeOnServer(server -> player(server).getName());
		expect(context, "team list", "1 There are no teams");
		expect(context, "team add red \"Red Team\"", "1 Created team \\[Red Team\\]");
		expect(context, "team add red", "0 A team already exists by that name");
		expect(context, "team add blue {text:\"Blue\",color:\"blue\"}", "1 Created team \\[\u00A79Blue\\]");
		expect(context, "team list", "1 There are 2 team\\(s\\): \\[Red Team\\], \\[\u00A79Blue\\]");
		expect(context, "team join red @p", "1 Added " + name + " to team \\[Red Team\\]");
		expect(context, "team list red", "1 Team \\[Red Team\\] has 1 member\\(s\\): " + name);
		expect(context, "team modify red color red", "1 Updated the color for team \\[Red Team\\] to red");
		expect(context, "team modify red prefix \"[R] \"", "1 Team prefix set to \\[R\\] ");
		expect(context, "team modify red friendlyFire false", "1 Disabled friendly fire for team \\[Red Team\\]");
		expect(context, "team modify red friendlyFire false", "0 Nothing changed\\. Friendly fire is already disabled for that team");
		expect(context, "team modify red nametagVisibility hideForOtherTeams", "1 Nametag visibility for team \\[Red Team\\] is now \"Hide for other teams\"");
		expect(context, "team modify red collisionRule pushOwnTeam", "1 Collision rule for team \\[Red Team\\] is now \".*\"");
		expect(context, "team modify green color red", "0 Unknown team 'green', at: .*");
		expect(context, "team modify red prefix \"A very long prefix\"", "0 1\\.8\\.9 allows 16 characters here, including the colors, but these are 20");
		context.waitFor("the team on the client", client -> client.thePlayer.getTeam() != null
				&& client.thePlayer.getDisplayName().getFormattedText().contains("[R] " + name));
		String shown = context.computeOnClient(client -> client.thePlayer.getDisplayName().getFormattedText());
		LOGGER.info("The player's name with the team: {}", shown);

		// Private messages of the team.
		String said = context.computeOnServer(server -> new TestSender(world(server), ORIGIN, 0, player(server)).use(server, "teammsg hello there"));
		LOGGER.info("/teammsg: {}", said);
		check(said.startsWith("1"), "/teammsg should reach the team, but answers " + said);
		String lonely = context.computeOnServer(server -> new TestSender(world(server), ORIGIN, 0).use(server, "tm hello"));
		check(lonely.startsWith("0 "), "/tm should need an entity in a team, but answers " + lonely);

		checkCollisions(context);

		// Everything that 1.8.9 does not save.
		context.leaveWorld();
		context.reopenWorld();
		waitForServer(context, 5);
		expect(context, "team modify red collisionRule pushOwnTeam", "0 Nothing changed\\. Collision rule is already that value");
		expect(context, "team modify red color blue", "1 .*");
		context.waitFor("the prefix with its new color", client -> client.thePlayer.getTeam() != null
				&& client.thePlayer.getDisplayName().getFormattedText().contains("\u00A79[R] " + name));
		expect(context, "team leave @p", "1 Removed " + name + " from any team");
		expect(context, "team remove red", "1 Removed team \\[Red Team\\]");
		expect(context, "team empty blue", "0 Nothing changed\\. That team is already empty");
	}

	/** Two pigs in one place, whose teams have different rules. */
	private static void checkCollisions(final ClientGameTestContext context) {
		choose(context, Features.ENTITY_PUSH);
		List<String> pushed = new ArrayList<>();
		for (String rule : Arrays.asList("always", "never", "pushOwnTeam", "pushOtherTeams")) {
			context.runCommand("team add left");
			context.runCommand("team add right");
			// "always" is what it is already, which counts as a mistake.
			context.runOnServer(server -> server.getCommandManager().executeCommand(server, "team modify left collisionRule " + rule));
			pushed.add(rule + " " + isPushed(context, false) + " " + isPushed(context, true));
			context.runCommand("team remove left");
			context.runCommand("team remove right");
		}
		LOGGER.info("Whether pigs of two teams and of the same team push each other: {}", pushed);
		check(pushed.equals(Arrays.asList("always true true", "never false false", "pushOwnTeam true false", "pushOtherTeams false true")),
				"the rules should be as in 26.4.1, but are " + pushed);

		// The client moves its own player, and only knows the rules of the teams from the mod.
		context.runCommand("team modify red collisionRule never");
		choose(context, Features.BOATS);
		check(!isPlayerPushed(context, "Pig"), "a pig should not push a player whose team never collides");
		check(!isPlayerPushed(context, "Boat"), "a boat should not push a player whose team never collides");
		context.runCommand("team modify red collisionRule always");
		check(isPlayerPushed(context, "Pig"), "a pig should push the player again");
		check(isPlayerPushed(context, "Boat"), "a boat should push the player again");
		Settings.choose(context, Features.BOATS, GameVersion.VANILLA);
		context.runCommand("team modify red collisionRule pushOwnTeam");
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.VANILLA);
	}

	private static boolean isPushed(final ClientGameTestContext context, final boolean isSameTeam) {
		context.runCommand("summon Pig " + FAR + ".4 4 0.5 {NoAI:0b,CustomName:\"Left\"}");
		context.runCommand("summon Pig " + FAR + ".6 4 0.5 {NoAI:0b,CustomName:\"Right\"}");
		context.runCommand("team join left @e[name=Left]");
		context.runCommand("team join " + (isSameTeam ? "left" : "right") + " @e[name=Right]");
		return context.computeOnServer(server -> {
			Entity left = find(server, "Left");
			Entity right = find(server, "Right");
			left.motionX = 0.0;
			right.motionX = 0.0;
			Internals.call(Internals.method(EntityLivingBase.class, "collideWithNearbyEntities"), left);
			boolean isPushed = right.motionX != 0.0;
			left.setDead();
			right.setDead();
			world(server).removeEntity(left);
			world(server).removeEntity(right);
			return isPushed;
		});
	}

	private static boolean isPlayerPushed(final ClientGameTestContext context, final String pusher) {
		context.runCommand("tp @p 0.5 4 0.5");
		waitForAnswer(context, 3);
		context.waitFor("the player to stand", client -> client.thePlayer.onGround);
		double before = context.computeOnClient(client -> client.thePlayer.posX);
		context.runCommand("summon " + pusher + " 0.8 4 0.5 {NoAI:1b,CustomName:\"Pusher\"}");
		context.waitTicks(20);
		double moved = context.computeOnClient(client -> client.thePlayer.posX) - before;
		context.runOnServer(server -> find(server, "Pusher").setDead());
		context.waitTicks(3);
		LOGGER.info("A {} pushes the player by {}", pusher, moved);
		return Math.abs(moved) > 0.01;
	}

	// Boss bars

	private static void checkBossBars(final ClientGameTestContext context) {
		choose(context, Features.DISPLAY_COMMANDS);
		expect(context, "bossbar list", "1 There are no custom bossbars active");
		context.runOnServer(server -> BossBars.get().setDirty(false));
		expect(context, "bossbar add test:one \"One\"", "1 Created custom bossbar \\[One\\]");
		check(context.computeOnServer(server -> BossBars.get().isDirty()), "a new bar should be saved with the world");
		expect(context, "bossbar add test:one \"One\"", "0 A bossbar already exists with the ID 'test:one'");
		check(drawBars(context).isEmpty(), "nobody should see the bar yet");
		expect(context, "bossbar set test:one players @a", "1 Custom bossbar \\[One\\] now has 1 player\\(s\\): .*");
		expect(context, "bossbar set test:one value 25", "1 Custom bossbar \\[One\\] has changed value to 25");
		expect(context, "bossbar set test:one color red", "1 Custom bossbar \\[One\\] has changed color");
		expect(context, "bossbar set test:one style notched_10", "1 Custom bossbar \\[One\\] has changed style");
		expect(context, "bossbar set test:one style notched_10", "0 Nothing changed\\. That's already the style of this bossbar");
		expect(context, "bossbar add two \"Two\"", "1 .*");
		expect(context, "bossbar set two players @a", "1 .*");
		expect(context, "bossbar get test:one value", "1 Custom bossbar \\[One\\] has a value of 25");
		choose(context, Features.EXECUTE_COMMAND);
		expect(context, "execute store result bossbar test:one max run bossbar get test:one value", "1 .*");
		expect(context, "bossbar get test:one max", "1 Custom bossbar \\[One\\] has a maximum of 25");
		expect(context, "bossbar set test:one max 100", "1 Custom bossbar \\[One\\] has changed maximum to 100");
		expect(context, "bossbar get test:one max", "1 Custom bossbar \\[One\\] has a maximum of 100");
		expect(context, "bossbar list", "1 There are 2 custom bossbar\\(s\\) active: .*");
		waitForAnswer(context, 3);
		context.waitTicks(5);
		context.computeOnClient(VersionNewerCommandsGameTest::drawBars);
		context.waitTicks(5);
		List<String> expected = Arrays.asList("One at 3", "red_background 182 at 12", "notched_10_background 182 at 12", "red_progress 46 at 12",
				"notched_10_progress 46 at 12", "Two at 22", "white_background 182 at 31");
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.BOSS_BARS, version);
			List<String> drawn = drawBars(context);
			LOGGER.info("The bars of commands with {}'s boss bars: {}", version.id(), drawn);
			check(drawn.equals(expected), "there should be the bars " + expected + ", not " + drawn);
		}
		context.takeScreenshot("version-commanded-bars");
		Settings.choose(context, Features.BOSS_BARS, GameVersion.VANILLA);
		expect(context, "bossbar set test:one visible false", "1 Custom bossbar \\[One\\] is now hidden");
		waitForAnswer(context, 3);
		context.waitTicks(3);
		List<String> rest = drawBars(context);
		check(rest.equals(Arrays.asList("Two at 3", "white_background 182 at 12")), "only the second bar should be left, not " + rest);

		context.leaveWorld();
		context.waitTick();
		context.reopenWorld();
		waitForAnswer(context, 5);
		expect(context, "bossbar get test:one visible", "1 Custom bossbar \\[One\\] is currently hidden");
		context.waitFor("the bars after joining", client -> !drawBars(client).isEmpty());
		choose(context, Features.DISPLAY_COMMANDS, GameVersion.VANILLA);
		waitForAnswer(context, 3);
		context.waitTicks(3);
		check(drawBars(context).isEmpty(), "the bars should go with their commands");
		choose(context, Features.DISPLAY_COMMANDS);
		expect(context, "bossbar remove test:one", "1 Removed custom bossbar \\[One\\]");
		expect(context, "bossbar remove two", "1 Removed custom bossbar \\[Two\\]");
	}

	private static List<String> drawBars(final ClientGameTestContext context) {
		return context.computeOnClient(VersionNewerCommandsGameTest::drawBars);
	}

	/** The mod's bars with their widths, and the names that are written, from the top down. */
	private static List<String> drawBars(final Minecraft client) {
		List<String> bars = new ArrayList<>();
		List<DrawnText> texts = new ArrayList<>();
		for (Batch batch : DrawnVertices.batches(() -> texts.addAll(DrawnTexts.of(() -> Internals.call(
				Internals.method(GuiIngameForge.class, "renderBossHealth"), client.ingameGUI))))) {
			for (String name : new String[] {"red_background", "red_progress", "white_background", "white_progress", "notched_10_background",
					"notched_10_progress"}) {
				if (VersionToolsGameTest.isFrom(client, batch, "sprites/boss_bar/" + name)) {
					bars.add(name + " " + Math.round(VersionToolsGameTest.right(batch) - VersionToolsGameTest.left(batch)) + " at "
							+ Math.round(VersionToolsGameTest.top(batch)));
				}
			}
		}
		texts.forEach(text -> bars.add(text.text + " at " + Math.round(text.y)));
		bars.sort((bar, other) -> Integer.compare(height(bar), height(other)));
		return bars;
	}

	private static int height(final String bar) {
		return Integer.parseInt(bar.substring(bar.lastIndexOf(' ') + 1));
	}

	// Sounds and time

	private static void checkSounds(final ClientGameTestContext context) {
		List<String> left = new ArrayList<>();
		for (String command : new String[] {"stopsound @a * minecraft:records.cat", "stopsound @a record", "stopsound @a ambient", "stopsound @a"}) {
			context.runOnClient(client -> {
				client.getSoundHandler().stopSounds();
				client.getSoundHandler().playDelayedSound(sound("records.cat"), 1000);
				client.getSoundHandler().playDelayedSound(sound("records.blocks"), 1000);
				client.getSoundHandler().playDelayedSound(sound("ambient.weather.rain"), 1000);
			});
			expect(context, command, "1 Stopped .*");
			waitForAnswer(context, 3);
			left.add(context.computeOnClient(client -> delayed(client).stream().map(sound -> sound.getSoundLocation().getResourcePath()).sorted()
					.collect(Collectors.joining(" "))));
		}
		context.runOnClient(client -> client.getSoundHandler().stopSounds());
		LOGGER.info("What goes on to play after /stopsound: {}", left);
		check(left.equals(Arrays.asList("ambient.weather.rain records.blocks", "ambient.weather.rain", "ambient.weather.rain records.blocks records.cat",
				"")), "/stopsound should end what it names, but left " + left);

		expect(context, "stopwatch create test:watch", "1 Created stopwatch '?test:watch'?.*");
		expect(context, "stopwatch create test:watch", "0 Stopwatch '?test:watch'? already exists.*");
		context.waitTicks(5);
		expect(context, "stopwatch query test:watch", "1 Stopwatch 'test:watch' has run for \\d+\\.\\d+s");
		choose(context, Features.EXECUTE_COMMAND);
		expect(context, "execute if stopwatch test:watch 0.05..60", "1 Test passed");
		expect(context, "execute if stopwatch test:watch ..0.05", "0 Test failed");
		expect(context, "stopwatch restart test:watch", "1 .*");
		expect(context, "stopwatch remove test:watch", "1 .*");
		expect(context, "stopwatch query test:watch", "0 .+");
	}

	private static ISound sound(final String name) {
		return PositionedSoundRecord.create(new ResourceLocation(name), 1.0F);
	}

	private static Collection<ISound> delayed(final Minecraft client) {
		return ((PlayingSoundsAccessor) ((SoundManagerAccessor) client
				.getSoundHandler()).version$sounds()).version$delayed().keySet();
	}

	private static void choose(final ClientGameTestContext context, final Feature feature) {
		choose(context, feature, GameVersion.V26_4_1);
	}

	private static void choose(final ClientGameTestContext context, final Feature feature, final GameVersion version) {
		Settings.choose(context, feature, version);
	}

	/** What the command answers someone at the origin who is no entity. */
	private static void expect(final ClientGameTestContext context, final String command, final String expected) {
		String answer = context.computeOnServer(server -> new TestSender(world(server), ORIGIN, 4).use(server, command));
		LOGGER.info("/{}: {}", command, answer);
		check(answer.matches(expected), "/" + command + " should answer " + expected + ", but answers " + answer);
	}
}
