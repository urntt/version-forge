package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.ColumnBoat;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.water.BubbleColumns;
import com.urntt.version.water.BubbleColumns.Flow;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * Measures {@link Features#BUBBLE_COLUMNS} above soul sand and above a block that pulls: how they move all kinds of entities,
 * the player, and boats, who can breathe in them, where they end, and what the player sees and hears of them.
 */
final class VersionBubbleColumnsGameTest implements ClientGameTest {
	private static final int DEPTH = 10;
	private static final BlockPos UP = new BlockPos(6, GROUND, 0);
	private static final BlockPos DOWN = new BlockPos(14, GROUND, 0);
	/** Stands for another mod's block that pulls. */
	private static final Block PULLING = Blocks.netherrack;
	/** Until a boat is thrown, and after that. */
	private static final int BOAT_TICKS = 70;

	private static final String DEEP_OLD = "-0.020 -0.036 -0.074; -0.039 -0.078 -0.224; -0.030 -0.054 -0.111; -0.050 -0.080 -0.119; -0.030 -0.054 -0.111";
	private static final String DEEP_UP = "0.100 0.240 0.571; 0.081 0.100 0.173; 0.078 0.092 0.126; 0.010 0.016 0.024; 0.078 0.092 0.126";
	private static final String DEEP_DOWN = "-0.080 -0.174 -0.300; -0.099 -0.196 -0.300; -0.114 -0.181 -0.251; -0.080 -0.158 -0.212; -0.114 -0.181 -0.251";
	private static final String TOP_OLD = DEEP_OLD;
	private static final String TOP_UP = "0.080 0.144 0.170; 0.061 0.120 0.347; 0.150 0.190 0.104; 0.050 0.080 0.119; 0.150 0.190 0.104";
	private static final String TOP_DOWN = "-0.050 -0.090 -0.258; -0.069 -0.137 -0.300; -0.084 -0.127 -0.264; -0.080 -0.128 -0.226; -0.084 -0.127 -0.264";
	private static final double BOAT_DEPTH = 0.4;
	/** 1.8.9's boats float with this much below the surface. From deeper down, they come out of the water and do not rock long enough. */
	private static final double OLD_BOAT_DEPTH = 0.115;
	private static final String BOAT_UP = "after 60 ticks by 0.600 with 1";
	private static final String BOAT_DOWN = "after 60 ticks by -0.700 with 0";
	private static final String PLAYER_OLD = "3.836 3.446 2.494, at most 4.000";
	private static final String PLAYER_UP = "4.987 7.714 11.816, at most 11.816";
	private static final String PLAYER_DOWN = "3.197 1.697 0.000, at most 4.000";
	private static final String RIDE_OLD = "9.578, 0";
	private static final String RIDE_UP = "12.283, 10";
	private static final String RIDE_OLD_BOAT = "on the water, 0";
	private static final String RIDE_UP_OLD_BOAT = "thrown up, 10";
	/** Between the height of a boat on the water, and how high one is thrown. */
	private static final double ABOVE_WATER = 11.5;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		Set<Block> pulling = pulling();
		BubbleColumns.addPulling(PULLING);
		build(course, UP, Blocks.soul_sand);
		build(course, DOWN, PULLING);
		checkPlaces(context, course);
		for (BlockPos base : Arrays.asList(UP, DOWN)) {
			boolean isUp = base == UP;
			String where = isUp ? " above soul sand" : " above a block that pulls";
			compare(context, "the vertical speed of an armor stand, an item, a snowball, an arrow, and an ender pearl after 1, 2, and 6 ticks deep" + where,
					() -> context.computeOnServer(server -> speeds(world(server), base, 3.0)), DEEP_OLD, isUp ? DEEP_UP : DEEP_DOWN);
			compare(context, "the same at the surface" + where,
					() -> context.computeOnServer(server -> speeds(world(server), base, DEPTH - 0.8)), TOP_OLD, isUp ? TOP_UP : TOP_DOWN);
			checkAir(context, base, where);
			for (GameVersion boats : Arrays.asList(GameVersion.V26_4_1, GameVersion.V1_8_9)) {
				Settings.choose(context, Features.BOATS, boats);
				double depth = boats == GameVersion.V1_8_9 ? OLD_BOAT_DEPTH : BOAT_DEPTH;
				compare(context, "how a boat of " + boats.id() + " moves" + where, () -> context.computeOnServer(server -> boat(world(server), base, depth)),
						"it stays", isUp ? BOAT_UP : BOAT_DOWN);
			}
			Settings.choose(context, Features.BOATS, GameVersion.V26_4_1);
			compare(context, "how high the player is above the ground 5, 10, and 20 ticks after 4" + where,
					() -> path(context, course, base), PLAYER_OLD, isUp ? PLAYER_UP : PLAYER_DOWN);
			compare(context, "the sounds of getting into the water" + where, () -> sounds(context, course, base), "",
					isUp ? "upwards_inside" : "whirlpool_inside");
			compare(context, "the bubbles" + where, () -> bubbles(context, course, base), "none", isUp ? "rising and popping" : "sinking");
		}
		checkFlying(context, course);
		checkRiding(context, course);
		pulling.remove(PULLING);
		context.leaveWorld();
	}

	@SuppressWarnings("unchecked")
	private static Set<Block> pulling() {
		return (Set<Block>) Internals.get(null, BubbleColumns.class, "PULLING");
	}

	private static void compare(final ClientGameTestContext context, final String what, final Supplier<String> measure, final String older,
			final String newer) {
		Settings.choose(context, Features.BUBBLE_COLUMNS, GameVersion.V26_4_1);
		String now = measure.get();
		Settings.choose(context, Features.BUBBLE_COLUMNS, GameVersion.V1_8_9);
		String then = measure.get();
		LOGGER.info("{}: {} with 26.4.1's columns, {} with 1.8.9's water", what, now, then);
		check(now.equals(newer), what + " should be: " + newer + ", was: " + now);
		check(then.equals(older), "in 1.8.9, " + what + " should be: " + older + ", was: " + then);
	}

	/** A tank of glass with still water in it, three blocks wide, and {@code block} below the middle. */
	private static void build(final Course course, final BlockPos base, final Block block) {
		course.fill(base.add(-2, -1, -2), base.add(2, DEPTH - 1, 2), Blocks.glass.getDefaultState());
		course.fill(base.add(-1, 0, -1), base.add(1, DEPTH - 1, 1), Blocks.water.getDefaultState());
		course.place(base.down(), block.getDefaultState());
	}

	/** Columns end at water that flows, and at blocks with water in them, and there are none where the ground is another block. */
	private static void checkPlaces(final ClientGameTestContext context, final Course course) {
		checkFlows(context, UP, Flow.UP, 0, DEPTH);
		checkFlows(context, DOWN, Flow.DOWN, 0, DEPTH);
		checkFlows(context, UP.east(), null, 0, 0);
		IBlockState slab = Blocks.stone_slab.getDefaultState().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP);
		for (IBlockState end : Arrays.asList(Blocks.flowing_water.getDefaultState().withProperty(BlockLiquid.LEVEL, 1), slab,
				Blocks.air.getDefaultState())) {
			course.place(UP.up(4), end);
			checkFlows(context, UP, Flow.UP, 0, 4);
		}
		course.place(UP.up(4), Blocks.flowing_water.getDefaultState());
		checkFlows(context, UP, Flow.UP, 0, DEPTH);
		course.place(UP.up(4), Blocks.water.getDefaultState());
	}

	private static void checkFlows(final ClientGameTestContext context, final BlockPos base, final Flow flow, final int from, final int to) {
		Map<Integer, Flow> flows = context.computeOnServer(server -> {
			Map<Integer, Flow> found = new LinkedHashMap<>();
			for (int height = -1; height <= DEPTH; height++) {
				Flow here = BubbleColumns.at(world(server), base.up(height));
				if (here != null) {
					found.put(height, here);
				}
			}
			return found;
		});
		Map<Integer, Flow> expected = new LinkedHashMap<>();
		for (int height = from; height < to; height++) {
			expected.put(height, flow);
		}
		check(flows.equals(expected), "the columns at " + base + " should be " + expected + ", not " + flows);
	}

	private static String speeds(final World world, final BlockPos base, final double height) {
		EntityItem item = new EntityItem(world, 0.0, 0.0, 0.0, new ItemStack(Items.diamond));
		return Stream.of(new EntityArmorStand(world), item, new EntitySnowball(world), new EntityArrow(world), new EntityEnderPearl(world, player(MinecraftServer.getServer())))
				.map(entity -> speeds(entity, base, height)).collect(Collectors.joining("; "));
	}

	private static String speeds(final Entity entity, final BlockPos base, final double height) {
		List<String> speeds = new ArrayList<>();
		put(entity, base, height);
		for (int tick = 1; tick <= 6; tick++) {
			entity.worldObj.updateEntityWithOptionalForce(entity, true);
			if (tick <= 2 || tick == 6) {
				speeds.add(number(entity.motionY));
			}
		}
		remove(entity);
		return String.join(" ", speeds);
	}

	private static void put(final Entity entity, final BlockPos base, final double height) {
		entity.setPosition(base.getX() + 0.5, base.getY() + height, base.getZ() + 0.5);
		entity.motionX = 0.0;
		entity.motionY = 0.0;
		entity.motionZ = 0.0;
		entity.worldObj.spawnEntityInWorld(entity);
	}

	private static void remove(final Entity entity) {
		entity.setDead();
		entity.worldObj.removePlayerEntityDangerously(entity);
	}

	private static String number(final double value) {
		String number = String.format(Locale.ROOT, "%.3f", value);
		return number.equals("-0.000") ? "0.000" : number;
	}

	/** Air comes back as above the water, which is another feature. */
	private static void checkAir(final ClientGameTestContext context, final BlockPos base, final String where) {
		for (GameVersion refill : Arrays.asList(GameVersion.V26_4_1, GameVersion.V1_8_9)) {
			Settings.choose(context, Features.AIR_REFILL, refill);
			compare(context, "the air of a pig that had 100 after 5 ticks" + where, () -> context.computeOnServer(server -> {
				EntityPig pig = new EntityPig(world(server));
				pig.setPosition(base.getX() + 0.5, base.getY() + 3.0, base.getZ() + 0.5);
				pig.setAir(100);
				for (int tick = 0; tick < 5; tick++) {
					pig.onEntityUpdate();
				}
				return String.valueOf(pig.getAir());
			}), "95", refill == GameVersion.V26_4_1 ? "120" : "300");
		}
		Settings.choose(context, Features.AIR_REFILL, GameVersion.V26_4_1);
	}

	/** When a boat leaves the surface, how fast, and whether its passenger leaves it then. */
	private static String boat(final World world, final BlockPos base, final double depth) {
		EntityBoat boat = new EntityBoat(world);
		EntityPig pig = new EntityPig(world);
		put(boat, base, DEPTH - depth);
		put(pig, base, DEPTH - depth);
		pig.mountEntity(boat);
		String result = "it stays";
		for (int tick = 1; tick <= BOAT_TICKS; tick++) {
			double before = boat.motionY;
			world.updateEntityWithOptionalForce(boat, true);
			if (Math.abs(boat.motionY - before) > 0.4) {
				result = "after " + tick + " ticks by " + number(boat.motionY) + " with " + Boats.passengers(boat).size();
				break;
			}
		}
		remove(pig);
		remove(boat);
		return result;
	}

	/** Starts at rest in the middle of the tank. */
	private static String path(final ClientGameTestContext context, final Course course, final BlockPos base) {
		course.hover(base.getX() + 0.5, base.getY() + 4.0, base.getZ() + 0.5, 0.0F);
		course.drop();
		List<String> heights = new ArrayList<>();
		double highest = 0.0;
		for (int tick = 1; tick <= 40; tick++) {
			context.waitTick();
			double height = context.computeOnClient(client -> client.thePlayer.posY) - base.getY();
			highest = Math.max(highest, height);
			if (tick == 5 || tick == 10 || tick == 20) {
				heights.add(number(height));
			}
		}
		return String.join(" ", heights) + ", at most " + number(highest);
	}

	private static String sounds(final ClientGameTestContext context, final Course course, final BlockPos base) {
		course.put(base.getX() + 0.5, GROUND, base.getZ() + 4.5, 0.0F);
		context.waitTicks(3);
		PlayedSounds.take(context);
		course.put(base.getX() + 0.5, base.getY() + 2.0, base.getZ() + 0.5, 0.0F);
		context.waitTicks(3);
		return PlayedSounds.take(context).stream().map(sound -> sound.getSoundLocation().getResourcePath())
				.filter(name -> name.startsWith("block.bubble_column.") && name.endsWith("_inside"))
				.map(name -> name.substring("block.bubble_column.".length())).collect(Collectors.joining(" "));
	}

	private static String bubbles(final ClientGameTestContext context, final Course course, final BlockPos base) {
		course.put(base.getX() + 0.5, GROUND, base.getZ() + 4.5, 0.0F);
		context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
		boolean[] found = new boolean[3];
		// Bubbles appear by chance, so those that get to the surface can take a while.
		for (int tick = 0; tick < 60 || found[0] && !found[2] && tick < 600; tick++) {
			context.waitTick();
			context.runOnClient(client -> particles(client).stream().filter(particle -> Math.abs(particle.posX - base.getX() - 0.5) < 2.0).forEach(particle -> {
				String kind = particle.getClass().getSimpleName();
				if (kind.equals("ColumnParticle")) {
					found[particle.motionY > -0.04 ? 0 : 1] = true;
				} else if (kind.equals("PoppingParticle")) {
					found[2] = true;
				}
			}));
		}
		if (!found[0] && !found[1] && !found[2]) {
			return "none";
		}
		return String.join(" and ", Stream.of(found[0] ? "rising" : "", found[1] ? "sinking" : "", found[2] ? "popping" : "")
				.filter(kind -> !kind.isEmpty()).collect(Collectors.toList()));
	}

	private static List<EntityFX> particles(final Minecraft client) {
		List<EntityFX> found = new ArrayList<>();
		for (Object layer : (Object[]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers")) {
			for (Object list : (Object[]) layer) {
				((List<?>) list).forEach(particle -> found.add((EntityFX) particle));
			}
		}
		return found;
	}

	private static void checkFlying(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.BUBBLE_COLUMNS, GameVersion.V26_4_1);
		course.hover(UP.getX() + 0.5, UP.getY() + 3.0, UP.getZ() + 0.5, 0.0F);
		context.waitTicks(10);
		double height = context.computeOnClient(client -> client.thePlayer.posY) - UP.getY();
		course.drop();
		check(height == 3.0, "a flying player should stay where they are, not go to " + height);
	}

	/** Who rows a boat is thrown up with it, which the server has to tell their client, and sees it lean before. */
	private static void checkRiding(final ClientGameTestContext context, final Course course) {
		compare(context, "how high the player gets in a boat above soul sand, and how far the boat leans", () -> ride(context, BOAT_DEPTH, highest -> String.format(Locale.ROOT, "%.3f", highest)), RIDE_OLD, RIDE_UP);
		Settings.choose(context, Features.BOATS, GameVersion.V1_8_9);
		// Their client only follows the server, so how high they seem to get depends on when its messages arrive.
		compare(context, "the same in 1.8.9's boats", () -> ride(context, OLD_BOAT_DEPTH, highest -> highest > ABOVE_WATER ? "thrown up" : "on the water"), RIDE_OLD_BOAT, RIDE_UP_OLD_BOAT);
		Settings.choose(context, Features.BOATS, GameVersion.V26_4_1);
	}

	private static String ride(final ClientGameTestContext context, final double depth, final DoubleFunction<String> height) {
		context.runOnServer(server -> {
			EntityBoat boat = new EntityBoat(world(server));
			put(boat, UP, DEPTH - depth);
			player(server).mountEntity(boat);
		});
		context.waitFor("the player in a boat", client -> client.thePlayer.ridingEntity instanceof EntityBoat);
		double highest = 0.0;
		double leaning = 0.0;
		for (int tick = 0; tick < BOAT_TICKS + 10; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.ridingEntity.posY) - UP.getY());
			leaning = Math.max(leaning, context.computeOnClient(client -> ColumnBoat.of((EntityBoat) client.thePlayer.ridingEntity).angle(1.0F)));
		}
		VersionRowingGameTest.clean(context);
		return height.apply(highest) + ", " + Math.round(leaning);
	}
}
