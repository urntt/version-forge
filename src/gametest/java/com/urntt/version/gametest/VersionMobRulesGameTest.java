package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.reset;
import static com.urntt.version.gametest.GameRuleValues.set;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.gamerule.NewerGameRule;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.village.VillageSiege;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event;

/** Measures the newer game rules about mobs. */
final class VersionMobRulesGameTest implements ClientGameTest {
	private static final int PIGS = 6;
	private static final long NIGHT = 18000L;
	private static final long DAY = 1000L;
	private static final int NETHER = -1;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		checkCramming(context);
		checkNether(context);
		checkMonsters(context);
		context.leaveWorld();
	}

	/** In a pit one block wide, pigs only suffocate with the rule, and only until few enough are left. */
	private static void checkCramming(final ClientGameTestContext context) {
		context.runOnServer(server -> PigPit.fill(world(server), PIGS));
		GameRuleValues.waitForServer(context, 60);
		int unharmed = context.computeOnServer(server -> PigPit.count(world(server)));
		check(unharmed == PIGS, "pigs should not suffocate by default, but " + unharmed + " of " + PIGS + " are left");
		set(context, NewerGameRule.MAX_ENTITY_CRAMMING, 3);
		GameRuleValues.waitForServer(context, 200);
		int left = context.computeOnServer(server -> PigPit.count(world(server)));
		LOGGER.info("Of {} pigs, {} are left with a limit of 3", PIGS, left);
		check(left == 3, "an entity that touches 3 others should suffocate, so 3 pigs should be left, but " + left + " are");
		reset(context, NewerGameRule.MAX_ENTITY_CRAMMING);
	}

	private static void checkNether(final ClientGameTestContext context) {
		set(context, NewerGameRule.ALLOW_ENTERING_NETHER_USING_PORTALS, false);
		check(!context.computeOnServer(server -> entersNether(world(server))), "nobody should enter the nether without the rule");
		reset(context, NewerGameRule.ALLOW_ENTERING_NETHER_USING_PORTALS);
		check(context.computeOnServer(server -> entersNether(world(server))), "a pig should enter the nether by default");
	}

	private static boolean entersNether(final World world) {
		EntityPig pig = new EntityPig(world);
		pig.setPosition(PigPit.FLOOR.getX() + 5.5, PigPit.FLOOR.getY(), PigPit.FLOOR.getZ() + 0.5);
		world.spawnEntityInWorld(pig);
		pig.setPortal(new BlockPos(pig));
		pig.travelToDimension(NETHER);
		boolean left = pig.isDead;
		pig.setDead();
		return left;
	}

	/** The rule stops monsters of every origin, and leaves animals alone. */
	private static void checkMonsters(final ClientGameTestContext context) {
		set(context, NewerGameRule.SPAWN_MONSTERS, false);
		context.runCommand("gamerule doMobSpawning true");
		context.runCommand("gamerule doDaylightCycle false");
		context.runCommand("difficulty hard");
		context.runCommand("gamemode creative @a");
		context.runOnServer(server -> world(server).setWorldTime(NIGHT));
		GameRuleValues.waitForServer(context, 200);
		int without = context.computeOnServer(server -> monsters(world(server)));
		check(without == 0, "no monsters should appear without the rule, but " + without + " did");
		check(context.computeOnServer(server -> pigmen(world(server))) == 0, "no pigmen should come out of portals");
		check(context.computeOnServer(server -> endermites(world(server), player(server))) == 0, "no endermites should appear");
		check(context.computeOnServer(server -> reinforcements(world(server))) == Event.Result.DENY, "zombies should call nobody");
		check(!context.computeOnServer(server -> siegeRuns(world(server))), "no village should be besieged");

		reset(context, NewerGameRule.SPAWN_MONSTERS);
		check(context.computeOnServer(server -> pigmen(world(server))) > 0, "pigmen should come out of portals by default");
		check(context.computeOnServer(server -> endermites(world(server), player(server))) > 0, "endermites should appear by default");
		check(context.computeOnServer(server -> reinforcements(world(server))) == Event.Result.DEFAULT, "zombies should call by default");
		check(context.computeOnServer(server -> siegeRuns(world(server))), "villages should be besieged by default");
		GameRuleValues.waitForServer(context, 200);
		int with = context.computeOnServer(server -> monsters(world(server)));
		LOGGER.info("{} monsters appeared without the rule, and {} by default", without, with);
		check(with > 0, "monsters should appear by default");
	}

	private static int monsters(final World world) {
		int monsters = 0;
		for (Entity entity : world.loadedEntityList) {
			if (entity instanceof IMob) {
				monsters++;
			}
		}
		return monsters;
	}

	private static int pigmen(final World world) {
		BlockPos pos = PigPit.FLOOR.add(8, 0, 0);
		for (int i = 0; i < 20000; i++) {
			Blocks.portal.updateTick(world, pos, Blocks.portal.getDefaultState(), world.rand);
		}
		return removeAll(world, EntityPigZombie.class);
	}

	/** Lets 200 pearls land, each of which has a chance of 5% for an endermite. */
	private static int endermites(final World world, final EntityPlayerMP player) {
		for (int i = 0; i < 200; i++) {
			EntityEnderPearl pearl = new EntityEnderPearl(world, player);
			pearl.setPosition(PigPit.FLOOR.getX() + 5.5, PigPit.FLOOR.getY() + 0.5, PigPit.FLOOR.getZ() + 0.5);
			pearl.motionX = 0.0;
			pearl.motionY = -2.0;
			pearl.motionZ = 0.0;
			pearl.onUpdate();
			check(pearl.isDead, "the pearl should land");
		}
		return removeAll(world, EntityEndermite.class);
	}

	private static <T extends EntityLiving> int removeAll(final World world, final Class<T> type) {
		List<T> entities = world.getEntities(type, entity -> true);
		for (T entity : entities) {
			entity.setDead();
			world.removeEntity(entity);
		}
		return entities.size();
	}

	private static Event.Result reinforcements(final World world) {
		return ForgeEventFactory.fireZombieSummonAid(new EntityZombie(world), world, 0, 0, 0, null, 1.0).getResult();
	}

	/** A siege resets its state in a tick at day, if it gets a tick. */
	private static boolean siegeRuns(final WorldServer world) {
		try {
			Object siege = field(WorldServer.class, "villageSiege").get(world);
			Field state = field(VillageSiege.class, "field_75536_c");
			state.setInt(siege, 2);
			world.setWorldTime(DAY);
			world.calculateInitialSkylight();
			world.tick();
			world.setWorldTime(NIGHT);
			world.calculateInitialSkylight();
			return state.getInt(siege) == 0;
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}
}
