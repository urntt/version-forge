package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.reset;
import static com.urntt.version.gametest.GameRuleValues.set;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.mojang.authlib.GameProfile;
import com.urntt.version.gamerule.NewerGameRule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.FakePlayer;

/** Measures the newer game rules about players. */
final class VersionPlayerRulesGameTest implements ClientGameTest {
	/** For this long, nothing hurts a player who just appeared. */
	private static final int PROTECTED_TICKS = 60;
	private static final long NIGHT = 18000L;
	private static final long DAY = 1000L;
	private static final int WITHER_SOUND = 1013;
	/** The pearl falls for longer than a respawned player is protected. */
	private static final int PEARL_HEIGHT = 100;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		GameRuleValues.waitForServer(context, PROTECTED_TICKS);
		checkDamage(context);
		checkPvp(context);
		checkSleeping(context);
		checkRespawn(context);
		checkPearls(context);
		checkPortalDelays(context);
		checkSpawnRadius(context);
		checkSounds(context);
		context.leaveWorld();
	}

	/** Each rule protects from its own kind of damage only. */
	private static void checkDamage(final ClientGameTestContext context) {
		List<DamageSource> sources = Arrays.asList(DamageSource.drown, DamageSource.fall, DamageSource.lava, DamageSource.onFire,
				DamageSource.cactus);
		checkHarmful(context, sources, "[true, true, true, true, true]");
		set(context, NewerGameRule.DROWNING_DAMAGE, false);
		checkHarmful(context, sources, "[false, true, true, true, true]");
		reset(context, NewerGameRule.DROWNING_DAMAGE);
		set(context, NewerGameRule.FALL_DAMAGE, false);
		checkHarmful(context, sources, "[true, false, true, true, true]");
		reset(context, NewerGameRule.FALL_DAMAGE);
		set(context, NewerGameRule.FIRE_DAMAGE, false);
		checkHarmful(context, sources, "[true, true, false, false, true]");
		check(context.computeOnServer(server -> new EntityPig(world(server)).attackEntityFrom(DamageSource.lava, 1.0F)),
				"the rule should only protect players");
		reset(context, NewerGameRule.FIRE_DAMAGE);
	}

	private static void checkHarmful(final ClientGameTestContext context, final List<DamageSource> sources, final String expected) {
		String harmful = context.computeOnServer(server -> {
			List<Boolean> harms = new ArrayList<>();
			for (DamageSource source : sources) {
				harms.add(isHurtBy(player(server), source));
			}
			return harms.toString();
		});
		LOGGER.info("Drowning, falling, lava, burning, and a cactus hurt: {}", harmful);
		check(harmful.equals(expected), "drowning, falling, lava, burning, and a cactus should hurt " + expected + ", was " + harmful);
	}

	private static boolean isHurtBy(final EntityPlayerMP player, final DamageSource source) {
		player.setHealth(player.getMaxHealth());
		player.hurtResistantTime = 0;
		return player.attackEntityFrom(source, 1.0F);
	}

	private static void checkPvp(final ClientGameTestContext context) {
		check(context.computeOnServer(server -> isHurtBy(player(server), DamageSource.causePlayerDamage(other(world(server))))),
				"players should hurt each other by default");
		set(context, NewerGameRule.PVP, false);
		check(!context.computeOnServer(server -> isHurtBy(player(server), DamageSource.causePlayerDamage(other(world(server))))),
				"players should not hurt each other without PvP");
		check(context.computeOnServer(server -> isHurtBy(player(server), DamageSource.causeMobDamage(new EntityZombie(world(server))))),
				"mobs should still hurt players without PvP");
		reset(context, NewerGameRule.PVP);
	}

	private static FakePlayer other(final WorldServer world) {
		return new FakePlayer(world, new GameProfile(new UUID(0L, 1L), "Other"));
	}

	/** One of two players in bed only skips the night with a lower percentage, and a spectator does not count. */
	private static void checkSleeping(final ClientGameTestContext context) {
		FakePlayer other = context.computeOnServer(server -> other(world(server)));
		try (ChatRecorder chat = new ChatRecorder()) {
			context.runOnServer(server -> world(server).playerEntities.add(other));
			goToBed(context);
			GameRuleValues.waitForServer(context, 110);
			check(isNight(context), "by default, everyone has to sleep");
			set(context, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, 51);
			GameRuleValues.waitForServer(context, 5);
			check(isNight(context), "one of two players is less than 51%");
			set(context, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, 50);
			GameRuleValues.waitForServer(context, 5);
			check(!isNight(context), "one of two players is 50%, so the night should be over");
			check(!context.computeOnServer(server -> player(server).isPlayerSleeping()), "the morning should wake the player");

			set(context, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, 99);
			context.runOnServer(server -> other.theItemInWorldManager.setGameType(WorldSettings.GameType.SPECTATOR));
			goToBed(context);
			GameRuleValues.waitForServer(context, 110);
			check(!isNight(context), "a spectator should not keep the others awake");
			context.runOnServer(server -> world(server).playerEntities.remove(other));

			check(!chat.contains("No amount of rest"), "the night could be skipped so far");
			set(context, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, 101);
			goToBed(context);
			context.waitFor("the message above the hotbar", client -> chat.contains("No amount of rest can pass this night"));
			GameRuleValues.waitForServer(context, 110);
			check(isNight(context), "nobody should skip the night with more than 100%");
			reset(context, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE);
			GameRuleValues.waitForServer(context, 5);
			check(!isNight(context), "alone, the player should skip the night by default");
		}
		context.runCommand("time set " + DAY);
	}

	private static void goToBed(final ClientGameTestContext context) {
		context.runCommand("gamerule doDaylightCycle true");
		context.runOnServer(server -> {
			World world = world(server);
			world.setWorldTime(NIGHT);
			world.calculateInitialSkylight();
			EntityPlayerMP player = player(server);
			BlockPos foot = new BlockPos(player).east();
			IBlockState bed = Blocks.bed.getDefaultState().withProperty(BlockBed.FACING, EnumFacing.EAST);
			world.setBlockState(foot, bed.withProperty(BlockBed.PART, BlockBed.EnumPartType.FOOT), 2);
			world.setBlockState(foot.east(), bed.withProperty(BlockBed.PART, BlockBed.EnumPartType.HEAD), 2);
			EntityPlayer.EnumStatus status = player.trySleep(foot.east());
			check(status == EntityPlayer.EnumStatus.OK, "the player should be able to sleep, was " + status);
		});
	}

	private static boolean isNight(final ClientGameTestContext context) {
		return context.computeOnServer(server -> world(server).getWorldTime() % 24000L >= NIGHT);
	}

	/** A player who suffocates between pigs dies with the newer message, and respawns without a click with the rule. */
	private static void checkRespawn(final ClientGameTestContext context) {
		try (ChatRecorder chat = new ChatRecorder()) {
			// The server only updates the player when the client says something. The pigs must still be there after a client that is slow.
			context.runOnServer(server -> PigPit.fill(world(server), 3, 1000.0F));
			set(context, NewerGameRule.MAX_ENTITY_CRAMMING, 1);
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				player.setPositionAndUpdate(PigPit.FLOOR.getX() + 0.5, PigPit.FLOOR.getY(), PigPit.FLOOR.getZ() + 0.5);
				player.setHealth(1.0F);
			});
			context.waitFor("the player's death", client -> client.currentScreen instanceof GuiGameOver);
			reset(context, NewerGameRule.MAX_ENTITY_CRAMMING);
			String name = context.computeOnClient(client -> client.thePlayer.getName());
			context.waitFor("the message", client -> chat.contains(name + " was squished too much"));
			context.runCommand("kill @e[type=Pig]");
		}
		GameRuleValues.waitForServer(context, 40);
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiGameOver && client.thePlayer.getHealth() <= 0.0F),
				"by default, the player should stay dead until they click");
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		waitForRespawn(context);

		set(context, NewerGameRule.DO_IMMEDIATE_RESPAWN, true);
		EntityPlayerSP before = context.computeOnClient(client -> client.thePlayer);
		context.runOnServer(server -> {
			world(server).getWorldInfo().setHardcore(true);
			player(server).attackEntityFrom(DamageSource.outOfWorld, 1000.0F);
		});
		GameRuleValues.waitForServer(context, 10);
		context.runOnServer(server -> {
			check(!player(server).isEntityAlive(), "nobody should respawn at once in hardcore");
			world(server).getWorldInfo().setHardcore(false);
		});
		context.waitFor("the player's new entity", client -> client.thePlayer != before);
		waitForRespawn(context);
		reset(context, NewerGameRule.DO_IMMEDIATE_RESPAWN);
	}

	private static void waitForRespawn(final ClientGameTestContext context) {
		context.waitFor("the player to respawn", client -> client.thePlayer.getHealth() > 0.0F && client.currentScreen == null
				&& client.thePlayer.onGround);
	}

	/** A pearl in the air takes the player along even after they died and respawned, but only without the rule. */
	private static void checkPearls(final ClientGameTestContext context) {
		set(context, NewerGameRule.DO_IMMEDIATE_RESPAWN, true);
		check(!pearlArrives(context, new BlockPos(-20, PEARL_HEIGHT, -20)), "by default, a pearl should vanish when its thrower dies");
		set(context, NewerGameRule.ENDER_PEARLS_VANISH_ON_DEATH, false);
		check(pearlArrives(context, new BlockPos(-20, PEARL_HEIGHT, 20)), "without the rule, the pearl should take the player along");
		reset(context, NewerGameRule.ENDER_PEARLS_VANISH_ON_DEATH);
		reset(context, NewerGameRule.DO_IMMEDIATE_RESPAWN);
	}

	/** Drops a pearl of the player from {@code from}, kills the player, and returns whether they end up below it. */
	private static boolean pearlArrives(final ClientGameTestContext context, final BlockPos from) {
		EntityEnderPearl pearl = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			EntityEnderPearl thrown = new EntityEnderPearl(world(server), player);
			thrown.setPosition(from.getX() + 0.5, from.getY(), from.getZ() + 0.5);
			thrown.motionX = 0.0;
			thrown.motionY = 0.0;
			thrown.motionZ = 0.0;
			world(server).spawnEntityInWorld(thrown);
			return thrown;
		});
		context.runOnServer(server -> player(server).attackEntityFrom(DamageSource.outOfWorld, 1000.0F));
		GameRuleValues.waitForServer(context, 5);
		boolean flies = context.computeOnServer(server -> !pearl.isDead);
		check(context.computeOnServer(server -> player(server).isEntityAlive()), "the player should have respawned");
		context.waitFor("the pearl to land", client -> pearl.isDead);
		GameRuleValues.waitForServer(context, 5);
		double distance = context.computeOnServer(server -> Math.hypot(player(server).posX - from.getX() - 0.5,
				player(server).posZ - from.getZ() - 0.5));
		LOGGER.info("The pearl flew on: {}; the player ended up {} blocks from where it fell", flies, distance);
		check(flies == distance < 2.0, "the pearl should only take the player along if it flew on");
		// Vanilla would move the new player as well, but hurt the dead one.
		check(!flies || context.computeOnServer(server -> player(server).getHealth() < player(server).getMaxHealth()),
				"the landing should hurt the player");
		return flies;
	}

	private static void checkPortalDelays(final ClientGameTestContext context) {
		checkPortalDelays(context, 80, 0);
		set(context, NewerGameRule.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY, 7);
		set(context, NewerGameRule.PLAYERS_NETHER_PORTAL_CREATIVE_DELAY, 30);
		checkPortalDelays(context, 7, 30);
		reset(context, NewerGameRule.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY);
		reset(context, NewerGameRule.PLAYERS_NETHER_PORTAL_CREATIVE_DELAY);
	}

	private static void checkPortalDelays(final ClientGameTestContext context, final int survival, final int creative) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			int inSurvival = player.getMaxInPortalTime();
			player.capabilities.disableDamage = true;
			int inCreative = player.getMaxInPortalTime();
			player.capabilities.disableDamage = false;
			LOGGER.info("A portal takes a player after {} ticks, and after {} in creative mode", inSurvival, inCreative);
			check(inSurvival == survival && inCreative == creative, "a portal should take " + survival + " and " + creative
					+ " ticks, took " + inSurvival + " and " + inCreative);
		});
	}

	/** Forge picks a place beside the world's spawn point, the rule one around it. */
	private static void checkSpawnRadius(final ClientGameTestContext context) {
		check(context.computeOnServer(server -> spawnReach(world(server))).equals("-10 to -6"), "by default, Forge's area should remain");
		set(context, NewerGameRule.SPAWN_RADIUS, 3);
		check(context.computeOnServer(server -> spawnReach(world(server))).equals("-3 to 3"), "players should appear within 3 blocks");
		set(context, NewerGameRule.SPAWN_RADIUS, 0);
		check(context.computeOnServer(server -> spawnReach(world(server))).equals("0 to 0"), "players should appear at the spawn point");
		reset(context, NewerGameRule.SPAWN_RADIUS);
	}

	private static String spawnReach(final World world) {
		BlockPos center = world.getSpawnPoint();
		int from = Integer.MAX_VALUE;
		int to = Integer.MIN_VALUE;
		for (int i = 0; i < 500; i++) {
			BlockPos pos = world.provider.getRandomizedSpawnPoint();
			from = Math.min(from, Math.min(pos.getX() - center.getX(), pos.getZ() - center.getZ()));
			to = Math.max(to, Math.max(pos.getX() - center.getX(), pos.getZ() - center.getZ()));
		}
		LOGGER.info("Players appear from {} to {} blocks beside the spawn point", from, to);
		return from + " to " + to;
	}

	private static void checkSounds(final ClientGameTestContext context) {
		List<Integer> heard = Collections.synchronizedList(new ArrayList<>());
		context.runOnClient(client -> client.theWorld.addWorldAccess(new SoundListener(heard)));
		set(context, NewerGameRule.GLOBAL_SOUND_EVENTS, false);
		context.runOnServer(server -> world(server).playBroadcastSound(WITHER_SOUND + 5, BlockPos.ORIGIN, 0));
		reset(context, NewerGameRule.GLOBAL_SOUND_EVENTS);
		context.runOnServer(server -> world(server).playBroadcastSound(WITHER_SOUND, BlockPos.ORIGIN, 0));
		context.waitFor("the wither's sound", client -> heard.contains(WITHER_SOUND));
		check(heard.equals(Collections.singletonList(WITHER_SOUND)), "nobody should hear the dragon die without the rule, heard " + heard);
	}
}
