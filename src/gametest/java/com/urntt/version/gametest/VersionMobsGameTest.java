package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;
import static com.urntt.version.gametest.VersionDamageGameTest.format;

import com.urntt.version.feature.Features;
import com.urntt.version.mixin.survival.RespawnedPlayerAccessor;
import com.urntt.version.mob.Footing;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Measures skeletons, baby zombies, farmland below falling mobs, and what makes and keeps players hungry and safe. */
final class VersionMobsGameTest implements ClientGameTest {
	private static final BlockPos ARENA = new BlockPos(30, Course.GROUND, 30);
	private static final BlockPos FIELD = ARENA.add(0, -1, 12);
	private static final int FIGHT_TICKS = 220;
	/** So long, a grown zombie has caught fire at noon, as each tick has a chance of 4%. */
	private static final int SUN_TICKS = 300;
	private static final double HEALTH = 1000.0;
	/** A bit less than half of the reach of a skeleton, from where on it does not always back off. */
	private static final double AWAY = 6.5;
	/** An arrow of a skeleton with full power has twice as much and a bit for the difficulty, give or take. */
	private static final double FULL_DAMAGE = 1.7;
	private static final long NOON = 6000L;
	private static final long MIDNIGHT = 18000L;
	private static final Field EXHAUSTION = field(FoodStats.class, "foodExhaustionLevel");
	private static final Field IN_WATER = field(net.minecraft.entity.Entity.class, "inWater");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		waitForServer(context, 60);
		compare(context, Features.EXHAUSTION, "what a jump and one while sprinting cost", test -> exhaust(test, (server, player) -> {
			player.setSprinting(false);
			player.jump();
		}, (server, player) -> {
			player.setSprinting(true);
			player.jump();
			player.setSprinting(false);
		}), "0.2 0.8", "0.05 0.2");
		compare(context, Features.EXHAUSTION, "what 10 blocks of walking, sprinting, swimming, and diving cost",
				test -> exhaust(test, (server, player) -> go(player, false, 0), (server, player) -> go(player, true, 0),
						(server, player) -> go(player, false, 1), (server, player) -> go(player, false, 2)), "0.1 1 0.15 0.15", "0 1 0.1 0.1");
		compare(context, Features.EXHAUSTION, "what mining stone and ice cost", test -> exhaust(test, (server, player) ->
				Blocks.stone.harvestBlock(world(server), player, FIELD, Blocks.stone.getDefaultState(), null), (server, player) ->
				Blocks.ice.harvestBlock(world(server), player, FIELD, Blocks.ice.getDefaultState(), null)), "0.025 0.025", "0.005 0.005");
		compare(context, Features.EXHAUSTION, "what a cactus, magic, and 10 ticks of Hunger II cost", test -> exhaust(test, (server, player) ->
				hurt(player, DamageSource.cactus), (server, player) -> hurt(player, DamageSource.magic), (server, player) -> {
					for (int i = 0; i < 10; i++) {
						Potion.hunger.performEffect(player, 1);
					}
				}), "0.3 0 0.5", "0.1 0 0.1");
		course.fill(FIELD, FIELD, Blocks.farmland.getDefaultState());
		compare(context, Features.TRAMPLING, "what a chicken, a pig, and a player leave of farmland, and a pig without the rule for griefing, and how that hurts it",
				test -> test.computeOnServer(VersionMobsGameTest::trample), "dirt, dirt, dirt, farmland 0", "farmland, dirt, dirt, farmland 7");
		context.runCommand("gamemode 1 @a");
		context.runCommand("gamerule doDaylightCycle false");
		context.runCommand("gamerule doMobSpawning false");
		checkSkeletons(context, course);
		context.runOnServer(server -> world(server).setWorldTime(NOON));
		compare(context, Features.BABY_ZOMBIE_SUN, "whether a grown zombie and a baby burn at noon", VersionMobsGameTest::burn, "true false", "true true");
		context.runCommand("gamemode 0 @a");
		compare(context, Features.RESPAWN_PROTECTION, "whether a cactus hurts 10 ticks after a respawn", VersionMobsGameTest::hurtAfterRespawn, "false", "true");
		compare(context, Features.RESPAWN_PROTECTION, "whether a cactus hurts before and after the client has said where it is",
				VersionMobsGameTest::hurtWhileLoading, "false false", "false true");
		context.leaveWorld();
	}

	/** What the player has on the server after each of the {@code actions}. */
	private static String exhaust(final ClientGameTestContext context, final Action... actions) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			List<String> costs = new ArrayList<>();
			try {
				for (Action action : actions) {
					EXHAUSTION.setFloat(player.getFoodStats(), 0.0F);
					action.run(server, player);
					costs.add(format(EXHAUSTION.getFloat(player.getFoodStats())));
				}
				EXHAUSTION.setFloat(player.getFoodStats(), 0.0F);
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
			player.motionY = 0.0;
			player.setHealth(player.getMaxHealth());
			return String.join(" ", costs);
		});
	}

	/** Lets the player go 10 blocks on the ground, with their feet in water, or with their head in it. */
	private static void go(final EntityPlayerMP player, final boolean isSprinting, final int water) {
		World world = player.worldObj;
		BlockPos head = new BlockPos(player.posX, player.posY + player.getEyeHeight(), player.posZ);
		boolean wasInWater = player.isInWater();
		boolean wasOnGround = player.onGround;
		player.setSprinting(isSprinting);
		player.onGround = true;
		try {
			IN_WATER.setBoolean(player, water > 0);
			if (water == 2) {
				world.setBlockState(head, Blocks.water.getDefaultState(), 2);
			}
			player.addMovementStat(10.0, 0.0, 0.0);
			IN_WATER.setBoolean(player, wasInWater);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		} finally {
			world.setBlockState(head, Blocks.air.getDefaultState(), 2);
			player.setSprinting(false);
			player.onGround = wasOnGround;
		}
	}

	private static void hurt(final EntityPlayerMP player, final DamageSource source) {
		player.hurtResistantTime = 0;
		check(player.attackEntityFrom(source, 1.0F), "the player should be hurt");
	}

	private static String trample(final MinecraftServer server) {
		WorldServer world = world(server);
		List<String> results = new ArrayList<>();
		results.add(trample(world, new EntityChicken(world)));
		results.add(trample(world, new EntityPig(world)));
		results.add(trample(world, player(server)));
		world.getGameRules().setOrCreateGameRule("mobGriefing", "false");
		EntityPig pig = new EntityPig(world);
		results.add(trample(world, pig) + " " + format(pig.getMaxHealth() - pig.getHealth()));
		world.getGameRules().setOrCreateGameRule("mobGriefing", "true");
		return String.join(", ", results);
	}

	/** What a fall of 10 blocks makes of farmland. */
	private static String trample(final World world, final EntityLivingBase entity) {
		world.setBlockState(FIELD, Blocks.farmland.getDefaultState(), 2);
		boolean isPlayer = entity instanceof EntityPlayer;
		if (isPlayer) {
			((EntityPlayer) entity).capabilities.allowFlying = true;
		} else {
			entity.setPosition(FIELD.getX() + 0.5, FIELD.getY() + 1.0, FIELD.getZ() + 0.5);
		}
		Blocks.farmland.onFallenUpon(world, FIELD, entity, 10.0F);
		if (isPlayer) {
			((EntityPlayer) entity).capabilities.allowFlying = false;
		}
		return world.getBlockState(FIELD).getBlock() == Blocks.farmland ? "farmland" : "dirt";
	}

	private static void checkSkeletons(final ClientGameTestContext context, final Course course) {
		course.stand(ARENA.getX() + 0.5, ARENA.getY(), ARENA.getZ() + 25.5, 180.0F);
		context.runOnServer(server -> world(server).setWorldTime(MIDNIGHT));
		compare(context, Features.SKELETON_FIGHT, "how a skeleton fights with someone 9 blocks away", test -> fight(test, 9.0),
				"stands, shoots every 40 ticks, weakly", "walks, shoots every 60 ticks, at full power");
		context.runCommand("difficulty 3");
		compare(context, Features.SKELETON_FIGHT, "how a skeleton fights with someone 4 blocks away on hard difficulty", test -> fight(test, 4.0),
				"stands, shoots every 20 ticks, weakly", "backs off, shoots every 40 ticks, at full power");
		context.runCommand("difficulty 2");
		String places = context.computeOnServer(server -> {
			WorldServer world = world(server);
			BlockPos pos = ARENA.add(5, 0, 5);
			List<String> safe = new ArrayList<>();
			safe.add("floor " + Footing.isSafe(world, pos));
			safe.add("wall " + Footing.isSafe(world, pos.down()));
			safe.add("air " + Footing.isSafe(world, pos.up()));
			world.setBlockState(pos.add(1, -1, 1), Blocks.water.getDefaultState(), 2);
			safe.add("at water " + Footing.isSafe(world, pos));
			safe.add("2 from water " + Footing.isSafe(world, pos.west()));
			world.setBlockState(pos.add(1, -1, 1), Blocks.grass.getDefaultState(), 2);
			world.setBlockState(pos, Blocks.oak_fence.getDefaultState(), 2);
			safe.add("fence " + Footing.isSafe(world, pos));
			safe.add("on a fence " + Footing.isSafe(world, pos.up()));
			world.setBlockToAir(pos);
			return String.join(", ", safe);
		});
		LOGGER.info("Where a skeleton walks without a second thought: {}", places);
		check(places.equals("floor true, wall false, air false, at water false, 2 from water true, fence false, on a fence true"),
				"a skeleton should only walk where it is safe, but: " + places);
	}

	/** Lets a skeleton fight with a cow that cannot move. */
	private static String fight(final ClientGameTestContext context, final double distance) {
		Shots shots = new Shots();
		context.runOnServer(server -> {
			WorldServer world = world(server);
			EntityCow cow = new EntityCow(world);
			cow.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
			cow.setHealth((float) HEALTH);
			cow.setNoAI(true);
			VersionDamageGameTest.spawn(server, cow, ARENA.getX() + 0.5, ARENA.getY(), ARENA.getZ() + 0.5);
			EntitySkeleton skeleton = new EntitySkeleton(world);
			skeleton.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
			skeleton.setCombatTask();
			VersionDamageGameTest.spawn(server, skeleton, ARENA.getX() + 0.5 + distance, ARENA.getY(), ARENA.getZ() + 0.5);
			skeleton.setAttackTarget(cow);
			shots.skeleton = skeleton;
			shots.target = cow;
			MinecraftForge.EVENT_BUS.register(shots);
		});
		for (int tick = 0; tick < FIGHT_TICKS / 10; tick++) {
			waitForServer(context, 10);
			context.runOnServer(server -> shots.note());
		}
		return context.computeOnServer(server -> {
			MinecraftForge.EVENT_BUS.unregister(shots);
			world(server).removeEntity(shots.skeleton);
			world(server).removeEntity(shots.target);
			LOGGER.info("The skeleton went {} blocks, is {} blocks away, and shot at {} with {}", shots.way, shots.skeleton.getDistanceToEntity(shots.target),
					shots.ticks, shots.damages);
			boolean isAway = distance < AWAY && shots.skeleton.getDistanceToEntity(shots.target) > AWAY;
			String move = shots.way < 2.0 ? "stands" : isAway ? "backs off" : "walks";
			double damage = shots.damages.stream().mapToDouble(value -> value).average().orElse(0.0);
			check(shots.ticks.size() > 2, "the skeleton should shoot more often than " + shots.ticks.size() + " times");
			// It comes closer until it has seen its target for a while, so the last shots tell.
			int interval = shots.ticks.get(shots.ticks.size() - 1) - shots.ticks.get(shots.ticks.size() - 2);
			return move + ", shoots every " + Math.round(interval / 10.0F) * 10 + " ticks, " + (damage > FULL_DAMAGE ? "at full power" : "weakly");
		});
	}

	private static String burn(final ClientGameTestContext context) {
		List<EntityZombie> zombies = context.computeOnServer(server -> {
			List<EntityZombie> spawned = new ArrayList<>();
			for (boolean isChild : new boolean[] {false, true}) {
				EntityZombie zombie = new EntityZombie(world(server));
				zombie.setChild(isChild);
				zombie.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
				zombie.setHealth((float) HEALTH);
				spawned.add(VersionDamageGameTest.spawn(server, zombie, ARENA.getX() + 0.5 + spawned.size() * 3, ARENA.getY(), ARENA.getZ() + 0.5));
			}
			return spawned;
		});
		waitForServer(context, SUN_TICKS);
		return context.computeOnServer(server -> {
			List<String> burning = new ArrayList<>();
			for (EntityZombie zombie : zombies) {
				// The fire may be out again by now, but it has hurt.
				burning.add(String.valueOf(zombie.getHealth() < HEALTH));
				world(server).removeEntity(zombie);
			}
			return String.join(" ", burning);
		});
	}

	private static String hurtAfterRespawn(final ClientGameTestContext context) {
		context.runCommand("kill @a");
		context.waitFor("the player to die", client -> client.thePlayer.getHealth() <= 0.0F);
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("a new life", client -> client.thePlayer.getHealth() > 0.0F && client.currentScreen == null);
		waitForServer(context, 10);
		return context.computeOnServer(server -> String.valueOf(player(server).attackEntityFrom(DamageSource.cactus, 1.0F)));
	}

	private static String hurtWhileLoading(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.playerNetServerHandler.setPlayerLocation(player.posX, player.posY, player.posZ, player.rotationYaw, player.rotationPitch);
			((RespawnedPlayerAccessor) player).version$setProtection(60);
			player.playerNetServerHandler.processPlayer(new C03PacketPlayer(true));
			boolean isHurtBefore = isHurt(player);
			player.playerNetServerHandler.processPlayer(new C03PacketPlayer.C04PacketPlayerPosition(player.posX, player.posY, player.posZ, true));
			boolean isHurtAfter = isHurt(player);
			((RespawnedPlayerAccessor) player).version$setProtection(0);
			return isHurtBefore + " " + isHurtAfter;
		});
	}

	private static boolean isHurt(final EntityPlayerMP player) {
		player.hurtResistantTime = 0;
		return player.attackEntityFrom(DamageSource.cactus, 1.0F);
	}

	/** Something that a player does. */
	private interface Action {
		void run(MinecraftServer server, EntityPlayerMP player);
	}

	/** Notes where a skeleton goes and how it shoots. */
	public static final class Shots {
		private final List<Integer> ticks = new ArrayList<>();
		private final List<Double> damages = new ArrayList<>();
		private EntitySkeleton skeleton;
		private EntityCow target;
		private Vec3 last;
		private double way;

		@SubscribeEvent
		public void onJoin(final EntityJoinWorldEvent event) {
			if (!event.world.isRemote && event.entity instanceof EntityArrow && ((EntityArrow) event.entity).shootingEntity == this.skeleton) {
				this.ticks.add(this.skeleton.ticksExisted);
				this.damages.add(((EntityArrow) event.entity).getDamage());
			}
		}

		private void note() {
			Vec3 now = this.skeleton.getPositionVector();
			this.way += this.last == null ? 0.0 : now.distanceTo(this.last);
			this.last = now;
		}
	}
}
