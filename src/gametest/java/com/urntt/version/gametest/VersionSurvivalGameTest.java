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
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.FoodStats;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Measures falls, healing, food, golden apples, and arrows in water. */
final class VersionSurvivalGameTest implements ClientGameTest {
	private static final BlockPos TOWER = new BlockPos(20, Course.GROUND, 20);
	/** Away from where the player lands. */
	private static final BlockPos POOL = TOWER.east(10);
	private static final IBlockState WATER = Blocks.water.getDefaultState();
	private static final int LANDING_TICKS = 100;
	private static final int LOW = 10;
	private static final int HIGH = 62;
	/** A player with their feet in this range around a layer of water is not in it for 1.8.9, see {@link #findGap}. */
	private static final double ABOVE_WATER = 0.62;
	private static final double BELOW_WATER = -1.42;
	private static final double PLAYER_HEIGHT = 1.8;
	private static final double GRAVITY = 0.08;
	private static final double DRAG = 0.98F;
	private static final int ENCHANTED = 1;
	private static final Field FOOD = field(FoodStats.class, "foodLevel");
	private static final Field SATURATION = field(FoodStats.class, "foodSaturationLevel");
	private static final Field EXHAUSTION = field(FoodStats.class, "foodExhaustionLevel");
	private static final Field TIMER = field(FoodStats.class, "foodTimer");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		// So long nothing hurts a player who has just appeared.
		waitForServer(context, 60);
		compare(context, Features.FALL_DAMAGE, "what falls of 3, 3.5, 4.25, and 5 blocks do to the player and to a cow",
				VersionSurvivalGameTest::falls, "0 1 2 2, 0 1 2 2", "0 0 1 2, 0 0 1 2");
		checkFall(context, course);
		checkWaterFall(context, course);
		compare(context, Features.ARROW_WATER, "how much of its speed an arrow keeps in water", VersionSurvivalGameTest::arrow,
				version -> version == GameVersion.V1_7_10 ? "0.8" : "0.6");
		compare(context, Features.NOTCH_APPLE, "what an enchanted and a normal golden apple give", VersionSurvivalGameTest::apples,
				"absorption 0 2400, fireResistance 0 6000, regeneration 4 600, resistance 0 6000; absorption 0 2400, regeneration 1 100",
				"absorption 3 2400, fireResistance 0 6000, regeneration 1 400, resistance 0 6000; absorption 0 2400, regeneration 1 100");
		// The health a player got, and their food, saturation, and exhaustion.
		compare(context, Features.REGEN, "how 5 saturation heals in 40 ticks", test -> heal(test, 20, 5.0F, 40), "0: 20 5 0", "2.5: 20 3 7");
		compare(context, Features.REGEN, "how 18 food heals in 85 ticks", test -> heal(test, 18, 0.0F, 85), "1: 18 0 3", "1: 17 0 2");
		compare(context, Features.REGEN, "how full food without saturation heals in 85 ticks", test -> heal(test, 20, 0.0F, 85), "1: 20 0 3",
				"1: 19 0 2");
		context.runCommand("difficulty 0");
		compare(context, Features.PEACEFUL_FOOD, "whether health and food come back in peaceful", VersionSurvivalGameTest::peaceful,
				version -> version == GameVersion.V1_7_10 ? "true false" : "true true");
		context.runCommand("difficulty 2");
		context.leaveWorld();
	}

	private static String falls(final ClientGameTestContext context) {
		return context.computeOnServer(server -> falls(player(server)) + ", " + falls(VersionDamageGameTest.spawn(server,
				new EntityCow(world(server)))));
	}

	private static String falls(final EntityLivingBase entity) {
		List<String> damages = new ArrayList<>();
		for (float distance : new float[] {3.0F, 3.5F, 4.25F, 5.0F}) {
			entity.setHealth(entity.getMaxHealth());
			entity.hurtResistantTime = 0;
			entity.fall(distance, 1.0F);
			damages.add(format(entity.getMaxHealth() - entity.getHealth()));
		}
		entity.setHealth(entity.getMaxHealth());
		if (!(entity instanceof EntityPlayerMP)) {
			entity.setDead();
		}
		return String.join(" ", damages);
	}

	/** A real fall of the player, and a cow's one from the same height. */
	private static void checkFall(final ClientGameTestContext context, final Course course) {
		List<Double> heights = new ArrayList<>();
		fall(context, course, LOW, heights);
		String withoutLanding = format(LOW - lastInAir(heights));
		compare(context, Features.FALL_DAMAGE, "how far a fall of " + LOW + " blocks counts for the player and for a cow",
				test -> format(fall(test, course, LOW, new ArrayList<>())) + " " + format(cowFalls(test)), withoutLanding + " " + withoutLanding,
				LOW + " " + LOW);
	}

	private static double lastInAir(final List<Double> heights) {
		return heights.get(heights.size() - 1) > 0.0 ? heights.get(heights.size() - 1) : heights.get(heights.size() - 2);
	}

	/** Moves a cow down as it falls by itself, and returns how far the fall counted. */
	private static double cowFalls(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityCow cow = VersionDamageGameTest.spawn(server, new EntityCow(world(server)));
			cow.setPosition(TOWER.getX() + 0.5, TOWER.getY() + LOW, TOWER.getZ() + 0.5);
			FallListener listener = new FallListener();
			MinecraftForge.EVENT_BUS.register(listener);
			double speed = 0.0;
			do {
				cow.moveEntity(0.0, speed, 0.0);
				speed = (speed - GRAVITY) * DRAG;
			} while (!cow.onGround);
			MinecraftForge.EVENT_BUS.unregister(listener);
			world(server).removeEntity(cow);
			return listener.distance;
		});
	}

	/** Real falls onto the floor of a pool of still water one block deep, and past a layer of water without being in it in any tick. */
	private static void checkWaterFall(final ClientGameTestContext context, final Course course) {
		BlockPos corner = TOWER.add(-1, 0, -1);
		BlockPos otherCorner = TOWER.add(1, 0, 1);
		List<Double> heights = new ArrayList<>();
		double dry = fall(context, course, HIGH, heights);
		int gap = findGap(heights);
		course.fill(corner.up(gap), otherCorner.up(gap), WATER);
		compare(context, Features.WATER_FALL, "how far a fall of " + format(dry) + " blocks counts past water at " + gap,
				test -> format(fall(test, course, HIGH, new ArrayList<>())), format(dry), format(remaining(heights, gap)));
		course.fill(corner.up(gap), otherCorner.up(gap), Blocks.air.getDefaultState());
		check(dry > HIGH - 3.0, "without water, the fall should count, was " + dry);

		course.fill(corner, otherCorner, WATER);
		compare(context, Features.WATER_FALL, "how far a fall of " + LOW + " blocks counts onto the floor of a pool",
				test -> format(fall(test, course, LOW, new ArrayList<>())), "0", "0");
		course.fill(corner, otherCorner, Blocks.air.getDefaultState());
	}

	/** Lets the player fall from {@code height}, records where they were in each tick, and returns how far the fall counted. */
	private static double fall(final ClientGameTestContext context, final Course course, final int height, final List<Double> heights) {
		FallListener listener = new FallListener();
		MinecraftForge.EVENT_BUS.register(listener);
		course.hover(TOWER.getX() + 0.5, TOWER.getY() + height, TOWER.getZ() + 0.5, 0.0F);
		context.runOnServer(server -> player(server).fallDistance = 0.0F);
		course.drop();
		for (int tick = 0; !context.computeOnClient(client -> client.thePlayer.onGround); tick++) {
			check(tick < LANDING_TICKS, "the player should land");
			context.waitTick();
			heights.add(course.position().yCoord - TOWER.getY());
		}
		waitForServer(context, 3);
		MinecraftForge.EVENT_BUS.unregister(listener);
		return listener.distance;
	}

	/** How high above the ground a layer of water has to be so that the player passes it between two ticks. */
	private static int findGap(final List<Double> heights) {
		for (int tick = 1; tick < heights.size(); tick++) {
			for (int layer = LOW; layer < HIGH; layer++) {
				if (heights.get(tick - 1) > layer + ABOVE_WATER && heights.get(tick) < layer + BELOW_WATER) {
					LOGGER.info("The player falls from {} to {} within a tick", heights.get(tick - 1), heights.get(tick));
					return layer;
				}
			}
		}
		throw new AssertionError("the player should pass a layer of water between two of " + heights);
	}

	/** The rest of the fall after the player has left the layer, without the movement that ends it. */
	private static double remaining(final List<Double> heights, final int layer) {
		for (double height : heights) {
			// The player is in water for 26.4.1 with their head.
			if (height < layer - PLAYER_HEIGHT) {
				return height - lastInAir(heights);
			}
		}
		throw new AssertionError();
	}

	/** Remembers how far someone fell for the server, and keeps them from being hurt. */
	public static final class FallListener {
		private volatile double distance;

		@SubscribeEvent
		public void onFall(final LivingFallEvent event) {
			if (!event.entity.worldObj.isRemote) {
				this.distance = event.distance;
				event.setCanceled(true);
			}
		}
	}

	private static String arrow(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(POOL.add(-2, 0, -2), POOL.add(2, 2, 2))) {
				world(server).setBlockState(pos, WATER, 2);
			}
			EntityArrow arrow = new EntityArrow(world(server), POOL.getX() + 0.5, POOL.getY() + 1.5, POOL.getZ() + 0.5);
			arrow.motionX = 1.0;
			arrow.onUpdate();
			for (BlockPos pos : BlockPos.getAllInBox(POOL.add(-2, 0, -2), POOL.add(2, 2, 2))) {
				world(server).setBlockState(pos, Blocks.air.getDefaultState(), 2);
			}
			return format(arrow.motionX);
		});
	}

	private static String apples(final ClientGameTestContext context) {
		return context.computeOnServer(server -> eat(player(server), ENCHANTED) + "; " + eat(player(server), 0));
	}

	private static String eat(final EntityPlayerMP player, final int metadata) {
		player.clearActivePotions();
		new ItemStack(Items.golden_apple, 1, metadata).onItemUseFinish(player.worldObj, player);
		TreeMap<String, String> effects = new TreeMap<>();
		for (PotionEffect effect : player.getActivePotionEffects()) {
			effects.put(effect.getEffectName().replace("potion.", ""), effect.getAmplifier() + " " + effect.getDuration());
		}
		player.clearActivePotions();
		player.setAbsorptionAmount(0.0F);
		return effects.toString().replaceAll("[{}]", "").replace('=', ' ');
	}

	/** Lets the player's food work for {@code ticks}. */
	private static String heal(final ClientGameTestContext context, final int food, final float saturation, final int ticks) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			try {
				FoodStats stats = player.getFoodStats();
				FOOD.setInt(stats, food);
				SATURATION.setFloat(stats, saturation);
				EXHAUSTION.setFloat(stats, 0.0F);
				TIMER.setInt(stats, 0);
				player.setHealth(10.0F);
				for (int tick = 0; tick < ticks; tick++) {
					stats.onUpdate(player);
				}
				String result = format(player.getHealth() - 10.0F) + ": " + stats.getFoodLevel() + " " + format(stats.getSaturationLevel()) + " "
						+ format(EXHAUSTION.getFloat(stats));
				player.setHealth(player.getMaxHealth());
				FOOD.setInt(stats, 20);
				return result;
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static String peaceful(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).setHealth(10.0F);
			player(server).getFoodStats().setFoodLevel(10);
		});
		// The server updates a player when their client says something. Food comes back twice as often as health, if it does.
		context.waitFor("the player to heal", client -> player(client.getIntegratedServer()).getHealth() > 11.0F);
		return context.computeOnServer(server -> {
			String result = (player(server).getHealth() > 10.0F) + " " + (player(server).getFoodStats().getFoodLevel() > 10);
			player(server).getFoodStats().setFoodLevel(20);
			return result;
		});
	}
}
