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
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Measures arrows, what players throw, splash potions, and where fish and treasure bite. */
final class VersionProjectilesGameTest implements ClientGameTest {
	private static final int SHOTS = 20000;
	private static final int CATCHES = 4000;
	/** The most that a projectile of 26.4.1 misses along one axis with an inaccuracy of 1. */
	private static final double MOST = 0.0172275;
	/** What 20000 shots come close to at least once. */
	private static final double NEARLY_MOST = 0.016;
	private static final int SPLASH_SPEED = 16386;
	private static final int SPLASH = 16384;
	private static final int DRINKABLE = 8192;
	private static final int[] CHANGED = {4, 36, 68, 1, 33, 65};
	private static final BlockPos PLACE = new BlockPos(30, Course.GROUND, 30);
	private static final BlockPos LAKE = PLACE.add(12, -1, 0);
	private static final int LAKE_REACH = 4;
	private static final Field IN_TILE_TICKS = field(EntityFishHook.class, "ticksCatchableDelay");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		waitForServer(context, 60);
		compare(context, Features.PROJECTILE_SPREAD, "how far arrows and snowballs miss at most, and on average", VersionProjectilesGameTest::spread,
				"far 0.006, far 0.006", "limited 0.006, limited 0.006");
		compare(context, Features.SHOOTER_MOTION, "the speed of an arrow and a snowball from someone who moves by 6 and up by 3, off the ground and on it",
				VersionProjectilesGameTest::shooterMotion, "0 0, 0 0; 0 0, 0 0", "6 3, 6 3; 6 0, 6 0");
		course.stand(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 0.5, 0.0F);
		compare(context, Features.SHOOTER_MOTION, "the sideways speed of a snowball that a player throws while walking to the left", test -> throwWalking(test, course),
				"0", "0.2");
		checkSplash(context);
		checkTimes(context);
		checkOpenWater(context, course);
		context.leaveWorld();
	}

	private static String spread(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityArrow arrow = new EntityArrow(world(server));
			EntitySnowball snowball = new EntitySnowball(world(server));
			return misses(arrow, entity -> arrow.setThrowableHeading(1.0, 0.0, 0.0, 1.0F, 1.0F)) + ", "
					+ misses(snowball, entity -> snowball.setThrowableHeading(1.0, 0.0, 0.0, 1.0F, 1.0F));
		});
	}

	private static String misses(final Entity projectile, final Consumer<Entity> shot) {
		double most = 0.0;
		double sum = 0.0;
		for (int i = 0; i < SHOTS; i++) {
			shot.accept(projectile);
			double miss = Math.abs(projectile.motionY);
			most = Math.max(most, miss);
			sum += miss;
		}
		LOGGER.info("{} misses by at most {}, and by {} on average", projectile.getName(), most, sum / SHOTS);
		String limit = most > MOST + 1.0E-6 ? "far" : most > NEARLY_MOST ? "limited" : "less";
		return limit + " " + format(sum / SHOTS);
	}

	private static String shooterMotion(final ClientGameTestContext context) {
		return context.computeOnServer(server -> shooterMotion(server, false) + "; " + shooterMotion(server, true));
	}

	private static String shooterMotion(final MinecraftServer server, final boolean isOnGround) {
		EntityPlayerMP player = player(server);
		boolean wasOnGround = player.onGround;
		float yaw = player.rotationYaw;
		float pitch = player.rotationPitch;
		try {
			// Towards the south, so that the bow and the hand give no speed to the east.
			player.rotationYaw = 0.0F;
			player.rotationPitch = 0.0F;
			player.onGround = isOnGround;
			field(NetHandlerPlayServer.class, "lastPosX").setDouble(player.playerNetServerHandler, player.posX - 6.0);
			field(NetHandlerPlayServer.class, "lastPosY").setDouble(player.playerNetServerHandler, player.posY - 3.0);
			field(NetHandlerPlayServer.class, "lastPosZ").setDouble(player.playerNetServerHandler, player.posZ);
			return motion(new EntityArrow(world(server), player, 1.0F)) + ", " + motion(new EntitySnowball(world(server), player));
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		} finally {
			player.rotationYaw = yaw;
			player.rotationPitch = pitch;
			player.onGround = wasOnGround;
		}
	}

	private static String motion(final Entity projectile) {
		return Math.round(projectile.motionX) + " " + Math.round(projectile.motionY);
	}

	/** With the real keys, whose packets the server gets in the order that the client sends them in. */
	private static String throwWalking(final ClientGameTestContext context, final Course course) {
		course.stand(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 0.5, 0.0F);
		VersionDamageGameTest.hold(context, new ItemStack(Items.snowball));
		Thrown thrown = new Thrown();
		MinecraftForge.EVENT_BUS.register(thrown);
		context.holdKey(settings -> settings.keyBindLeft);
		context.waitTicks(10);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(2);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(2);
		context.releaseKey(settings -> settings.keyBindLeft);
		waitForServer(context, 5);
		MinecraftForge.EVENT_BUS.unregister(thrown);
		VersionDamageGameTest.hold(context, null);
		check(!Double.isNaN(thrown.motionX), "the player should throw a snowball");
		LOGGER.info("The snowball flies to the side by {}", thrown.motionX);
		return format(Math.round(Math.abs(thrown.motionX) * 10.0) / 10.0);
	}

	private static void checkSplash(final ClientGameTestContext context) {
		compare(context, Features.SPLASH_POTIONS, "for how many ticks a bottle that breaks on the ground works about 1, 2, 3.5, and 4.4 blocks away, and 1.5 above",
				test -> test.computeOnServer(server -> splash(server, new double[] {1.005, 0.0}, new double[] {2.005, 0.0}, new double[] {3.505, 0.0},
						new double[] {4.405, 0.0}, new double[] {0.0, 1.51})),
				"1744 1188 240 - 2357", "3393 2493 1143 333 2646");
		compare(context, Features.SPLASH_POTIONS, "for how many ticks a bottle that hits a pig works on it, and on another one behind it",
				test -> test.computeOnServer(VersionProjectilesGameTest::directHit), "2701 319", "3600 2268");
		compare(context, Features.SPLASH_POTIONS, "whether an armor stand gets the effect", test -> test.computeOnServer(server -> {
			WorldServer world = world(server);
			EntityArmorStand stand = VersionDamageGameTest.spawn(server, new EntityArmorStand(world), PLACE.getX() + 1.5, PLACE.getY(), PLACE.getZ() + 0.5);
			throwBottle(world, PLACE.getX() + 0.5, PLACE.getY() + 1.0, PLACE.getZ() + 0.5, 0.0, -2.0);
			String result = String.valueOf(!stand.getActivePotionEffects().isEmpty());
			world.removeEntity(stand);
			return result;
		}), "true", "false");
	}

	/** Lets a bottle of Swiftness fall next to pigs, whose places are given from where it lands, and tells what they got. */
	private static String splash(final MinecraftServer server, final double[]... places) {
		WorldServer world = world(server);
		List<EntityPig> pigs = new ArrayList<>();
		for (double[] place : places) {
			pigs.add(VersionDamageGameTest.spawn(server, new EntityPig(world), PLACE.getX() + 0.5 + place[0], PLACE.getY() + place[1], PLACE.getZ() + 0.5));
		}
		throwBottle(world, PLACE.getX() + 0.5, PLACE.getY() + 1.0, PLACE.getZ() + 0.5, 0.0, -2.0);
		return durations(world, pigs);
	}

	/** Throws a bottle to the east at a pig, with another one behind it. */
	private static String directHit(final MinecraftServer server) {
		WorldServer world = world(server);
		List<EntityPig> pigs = new ArrayList<>();
		pigs.add(VersionDamageGameTest.spawn(server, new EntityPig(world), PLACE.getX() + 1.5, PLACE.getY(), PLACE.getZ() + 0.5));
		pigs.add(VersionDamageGameTest.spawn(server, new EntityPig(world), PLACE.getX() + 3.005, PLACE.getY(), PLACE.getZ() + 0.5));
		throwBottle(world, PLACE.getX() - 0.5, PLACE.getY() + 0.4, PLACE.getZ() + 0.5, 2.0, 0.0);
		return durations(world, pigs);
	}

	/** Lets a bottle of Swiftness, which has flown for six ticks, break in its next one. */
	private static void throwBottle(final World world, final double x, final double y, final double z, final double motionX, final double motionY) {
		EntityPotion potion = new EntityPotion(world, x, y, z, new ItemStack(Items.potionitem, 1, SPLASH_SPEED));
		potion.ticksExisted = 6;
		potion.motionX = motionX;
		potion.motionY = motionY;
		potion.motionZ = 0.0;
		potion.onUpdate();
		check(potion.isDead, "the bottle should break");
	}

	private static String durations(final World world, final List<EntityPig> pigs) {
		List<String> durations = new ArrayList<>();
		for (EntityPig pig : pigs) {
			PotionEffect effect = pig.getActivePotionEffect(Potion.moveSpeed);
			durations.add(effect == null ? "-" : String.valueOf(effect.getDuration()));
			world.removeEntity(pig);
		}
		return String.join(" ", durations);
	}

	/** Poison and Regeneration: plain, strong, and long, to drink and to throw. */
	private static void checkTimes(final ClientGameTestContext context) {
		compare(context, Features.POTION_TIMES, "how long Poison and Regeneration last when they are drunk", test -> times(test, DRINKABLE),
				"900 450 2400 900 450 2400", "900 432 1800 900 450 1800");
		compare(context, Features.POTION_TIMES, "how long they last when they are thrown", test -> times(test, SPLASH),
				"676 338 1801 676 338 1801", "676 325 1351 676 338 1351");
		Settings.choose(context, Features.SPLASH_POTIONS, GameVersion.V26_4_1);
		compare(context, Features.POTION_TIMES, "how long they last when they are thrown, and splash potions last as long as others", test -> times(test, SPLASH),
				"900 450 2400 900 450 2400", "900 432 1800 900 450 1800");
		compare(context, Features.POTION_TIMES, "what the tooltip of a splash potion of long Poison tells", test -> test.computeOnClient(client ->
				tooltip(new ItemStack(Items.potionitem, 1, SPLASH + 68).getTooltip(client.thePlayer, false))), "2:00", "1:30");
		Settings.choose(context, Features.SPLASH_POTIONS, GameVersion.VANILLA);

		TreeMap<Integer, String> older = allTimes(context);
		Settings.choose(context, Features.POTION_TIMES, GameVersion.V26_4_1);
		TreeMap<Integer, String> newer = allTimes(context);
		Settings.choose(context, Features.POTION_TIMES, GameVersion.VANILLA);
		check(older.size() > 40, "the creative inventory should have more potions than " + older.size());
		List<Integer> changed = new ArrayList<>();
		older.forEach((number, effects) -> {
			if (!effects.equals(newer.get(number))) {
				changed.add(number & 127);
			}
		});
		Collections.sort(changed);
		LOGGER.info("Of {} potions, these change: {}", older.size(), changed);
		check(changed.toString().equals("[36, 36, 65, 65, 68, 68]"), "only strong Poison and long Poison and Regeneration should change, but " + changed + " do");
	}

	private static String times(final ClientGameTestContext context, final int form) {
		return context.computeOnServer(server -> {
			List<String> times = new ArrayList<>();
			for (int number : CHANGED) {
				List<PotionEffect> effects = Items.potionitem.getEffects(new ItemStack(Items.potionitem, 1, form + number));
				check(effects.equals(Items.potionitem.getEffects(form + number)), "a stack and its number should have the same effects");
				check(effects.get(0).getAmplifier() == ((number & 32) != 0 ? 1 : 0), "the level should stay");
				times.add(String.valueOf(effects.get(0).getDuration()));
			}
			return String.join(" ", times);
		});
	}

	private static TreeMap<Integer, String> allTimes(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<ItemStack> stacks = new ArrayList<>();
			Item item = Items.potionitem;
			item.getSubItems(item, item.getCreativeTab(), stacks);
			TreeMap<Integer, String> times = new TreeMap<>();
			for (ItemStack stack : stacks) {
				times.put(stack.getMetadata(), String.valueOf(((ItemPotion) item).getEffects(stack)));
			}
			return times;
		});
	}

	private static String tooltip(final List<String> lines) {
		return lines.get(1).replaceAll(".*\\((.*)\\).*", "$1");
	}

	private static void checkOpenWater(final ClientGameTestContext context, final Course course) {
		IBlockState water = Blocks.water.getDefaultState();
		BlockPos surface = LAKE;
		course.fill(surface.add(-LAKE_REACH, -1, -LAKE_REACH), surface.add(LAKE_REACH, 0, LAKE_REACH), water);
		compare(context, Features.OPEN_WATER, "whether there is treasure in a lake", VersionProjectilesGameTest::hasTreasure, "true", "true");
		course.place(surface.add(1, 1, 1), Blocks.waterlily.getDefaultState());
		compare(context, Features.OPEN_WATER, "whether there is treasure next to a lily pad", VersionProjectilesGameTest::hasTreasure, "true", "true");
		course.place(surface.add(1, 1, 1), Blocks.air.getDefaultState());
		course.place(surface.add(2, 2, 2), Blocks.stone.getDefaultState());
		compare(context, Features.OPEN_WATER, "whether there is treasure below a stone", VersionProjectilesGameTest::hasTreasure, "true", "false");
		course.place(surface.add(2, 2, 2), Blocks.air.getDefaultState());
		course.place(surface.add(2, 0, 0), Blocks.stone.getDefaultState());
		compare(context, Features.OPEN_WATER, "whether there is treasure next to a stone in the water", VersionProjectilesGameTest::hasTreasure, "true", "false");
		course.fill(surface.add(-LAKE_REACH, -1, -LAKE_REACH), surface.add(LAKE_REACH, 0, LAKE_REACH), Blocks.stone.getDefaultState());
		course.place(surface.down(), water);
		course.place(surface, water);
		compare(context, Features.OPEN_WATER, "whether there is treasure in a hole", VersionProjectilesGameTest::hasTreasure, "true", "false");
	}

	/** Lets a bobber fall into the water and a fish come, and then looks what is on the hook. */
	private static String hasTreasure(final ClientGameTestContext context) {
		VersionDamageGameTest.hold(context, new ItemStack(Items.fishing_rod));
		context.runOnServer(server -> {
			EntityFishHook hook = new EntityFishHook(world(server), player(server));
			hook.setPosition(LAKE.getX() + 0.5, LAKE.getY() + 1.5, LAKE.getZ() + 0.5);
			hook.motionX = 0.0;
			hook.motionY = 0.0;
			hook.motionZ = 0.0;
			world(server).spawnEntityInWorld(hook);
		});
		waitForServer(context, 40);
		context.runOnServer(server -> {
			try {
				IN_TILE_TICKS.setInt(player(server).fishEntity, 80);
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		});
		waitForServer(context, 40);
		String result = context.computeOnServer(server -> {
			EntityFishHook hook = player(server).fishEntity;
			check(hook != null && hook.isInWater(), "the bobber should float in the water");
			int treasure = 0;
			for (int i = 0; i < CATCHES; i++) {
				Item item = caught(hook).getItem();
				treasure += item == Items.saddle || item == Items.name_tag || item == Items.enchanted_book ? 1 : 0;
			}
			LOGGER.info("{} of {} catches are a saddle, a name tag, or a book", treasure, CATCHES);
			hook.setDead();
			player(server).fishEntity = null;
			return String.valueOf(treasure > 0);
		});
		VersionDamageGameTest.hold(context, null);
		return result;
	}

	private static ItemStack caught(final EntityFishHook hook) {
		try {
			Method method = EntityFishHook.class.getDeclaredMethod("getFishingResult");
			method.setAccessible(true);
			return (ItemStack) method.invoke(hook);
		} catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
			throw new AssertionError(e);
		}
	}

	/** Notes how fast a snowball is when it appears. */
	public static final class Thrown {
		private volatile double motionX = Double.NaN;

		@SubscribeEvent
		public void onJoin(final EntityJoinWorldEvent event) {
			if (!event.world.isRemote && event.entity instanceof EntitySnowball) {
				this.motionX = event.entity.motionX;
			}
		}
	}
}
