package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.reset;
import static com.urntt.version.gametest.GameRuleValues.set;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.gamerule.SnowAccumulation;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.GameRules;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.storage.WorldInfo;

/** Measures the newer game rules about blocks, the weather, and commands. */
final class VersionWorldRulesGameTest implements ClientGameTest {
	/** The block layer the player of a superflat world stands in. */
	private static final int GROUND = 4;
	/** Where nothing is around, far enough from the player and close enough to stay loaded. */
	private static final BlockPos SITE = new BlockPos(40, 60, 40);
	private static final int SITE_REACH = 8;
	private static final float EXPLOSION_SIZE = 4.0F;
	private static final int RANDOM_TICKS = 3000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		checkRules(context);
		checkExplosionDrops(context);
		checkTnt(context);
		checkSources(context);
		checkVines(context);
		checkFire(context);
		checkSnow(context);
		checkWeather(context);
		checkCommands(context);
		checkSpawner(context);
		context.leaveWorld();
	}

	/** A new world has every rule with 1.8.9's behavior, keeps their types when it is loaded, and refuses other text. */
	private static void checkRules(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (NewerGameRule rule : NewerGameRule.values()) {
				String value = world(server).getGameRules().getString(rule.id());
				check(value.equals(rule.defaultValue()), rule.id() + " should start as " + rule.defaultValue() + ", was " + value);
			}
		});
		set(context, NewerGameRule.PVP, false);
		set(context, NewerGameRule.MAX_ENTITY_CRAMMING, 24);
		context.runOnServer(server -> {
			GameRules loaded = new GameRules();
			loaded.readFromNBT(world(server).getGameRules().writeToNBT());
			check(!loaded.getBoolean(NewerGameRule.PVP.id()) && loaded.getInt(NewerGameRule.MAX_ENTITY_CRAMMING.id()) == 24,
					"a world should keep its rules");
			check(loaded.areSameType(NewerGameRule.PVP.id(), GameRules.ValueType.BOOLEAN_VALUE)
					&& loaded.areSameType(NewerGameRule.MAX_ENTITY_CRAMMING.id(), GameRules.ValueType.NUMERICAL_VALUE),
					"a loaded world's rules should keep their types");
			for (String refused : Arrays.asList("many", "-1", "2.5")) {
				server.getCommandManager().executeCommand(server, "gamerule " + NewerGameRule.MAX_ENTITY_CRAMMING.id() + " " + refused);
			}
			server.getCommandManager().executeCommand(server, "gamerule " + NewerGameRule.PVP.id() + " maybe");
			check(NewerGameRule.MAX_ENTITY_CRAMMING.number(world(server)) == 24, "a number should refuse other text, was "
					+ world(server).getGameRules().getString(NewerGameRule.MAX_ENTITY_CRAMMING.id()));
			check(world(server).getGameRules().getString(NewerGameRule.PVP.id()).equals("false"), "a switch should refuse other text");
		});
		reset(context, NewerGameRule.PVP);
		reset(context, NewerGameRule.MAX_ENTITY_CRAMMING);
	}

	/** Each cause follows its own rule: a block always drops while the rule is off, and one in four while it is on. */
	private static void checkExplosionDrops(final ClientGameTestContext context) {
		checkDrops(context, "TNT", NewerGameRule.TNT_EXPLOSION_DROP_DECAY, world -> new EntityTNTPrimed(world));
		checkDrops(context, "a TNT minecart", NewerGameRule.TNT_EXPLOSION_DROP_DECAY, world -> new EntityMinecartTNT(world));
		checkDrops(context, "a creeper", NewerGameRule.MOB_EXPLOSION_DROP_DECAY, world -> new EntityCreeper(world));
		checkDrops(context, "a bed", NewerGameRule.BLOCK_EXPLOSION_DROP_DECAY, world -> null);

		double normal = context.computeOnServer(server -> fireballDrops(world(server)));
		set(context, NewerGameRule.MOB_EXPLOSION_DROP_DECAY, false);
		double all = context.computeOnServer(server -> fireballDrops(world(server)));
		reset(context, NewerGameRule.MOB_EXPLOSION_DROP_DECAY);
		LOGGER.info("A fireball drops {} of the blocks, and {} without decay", normal, all);
		check(normal < 0.6 && all == 1.0, "a fireball should follow the rule for mobs, dropped " + normal + " and " + all);
	}

	private static void checkDrops(final ClientGameTestContext context, final String cause, final NewerGameRule rule,
			final Function<World, Entity> exploder) {
		for (NewerGameRule other : Arrays.asList(NewerGameRule.TNT_EXPLOSION_DROP_DECAY, NewerGameRule.MOB_EXPLOSION_DROP_DECAY,
				NewerGameRule.BLOCK_EXPLOSION_DROP_DECAY)) {
			set(context, other, false);
			double drops = context.computeOnServer(server -> {
				World world = world(server);
				buildDirt(world);
				world.newExplosion(exploder.apply(world), SITE.getX() + 0.5, SITE.getY() + 0.5, SITE.getZ() + 0.5, EXPLOSION_SIZE,
						false, true);
				return dropShare(world);
			});
			reset(context, other);
			LOGGER.info("{} drops {} of the blocks with {} off", cause, drops, other.id());
			check(other == rule ? drops == 1.0 : drops > 0.05 && drops < 0.5, cause + " dropped " + drops + " of the blocks with "
					+ other.id() + " off");
		}
	}

	/** Lets a ghast's fireball fly into the dirt. */
	private static double fireballDrops(final World world) {
		buildDirt(world);
		EntityLargeFireball fireball = new EntityLargeFireball(world, new EntityGhast(world), 0.0, -1.0, 0.0);
		// A new fireball scatters; this one has to fall straight down.
		fireball.accelerationX = 0.0;
		fireball.accelerationY = -0.1;
		fireball.accelerationZ = 0.0;
		fireball.explosionPower = 3;
		fireball.setPosition(SITE.getX() + 0.5, SITE.getY() + 8.0, SITE.getZ() + 0.5);
		for (int i = 0; i < 200 && !fireball.isDead; i++) {
			fireball.onUpdate();
		}
		check(fireball.isDead, "the fireball should hit the dirt");
		return dropShare(world);
	}

	private static void buildDirt(final World world) {
		clear(world);
		for (BlockPos pos : box(SITE_REACH / 2)) {
			world.setBlockState(pos, Blocks.dirt.getDefaultState(), 2);
		}
	}

	private static double dropShare(final World world) {
		int blocks = 0;
		int destroyed = 0;
		for (BlockPos pos : box(SITE_REACH / 2)) {
			blocks++;
			if (world.getBlockState(pos).getBlock() != Blocks.dirt) {
				destroyed++;
			}
		}
		check(destroyed > 20 && destroyed < blocks, "the explosion should destroy some of the dirt, was " + destroyed);
		int dropped = 0;
		for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, around(SITE_REACH))) {
			if (!item.isDead) {
				dropped += item.getEntityItem().stackSize;
			}
		}
		clear(world);
		return (double) dropped / destroyed;
	}

	private static void checkTnt(final ClientGameTestContext context) {
		String byDefault = context.computeOnServer(server -> litTnt(world(server)));
		check(byDefault.equals("[1, 1, 1, 1, 1, 1, 1]"), "everything should light TNT by default, but only " + byDefault + " did");
		check(context.computeOnServer(server -> minecartCrater(world(server))) > 0, "a TNT minecart should explode in 1.8.9");
		check(context.computeOnServer(server -> tntCrater(world(server))) > 0, "TNT should explode in 1.8.9");
		set(context, NewerGameRule.TNT_EXPLODES, false);
		String lit = context.computeOnServer(server -> litTnt(world(server)));
		check(lit.equals("[0, 0, 0, 0, 0, 0, 0]"), "nothing should light TNT, but " + lit + " did");
		check(context.computeOnServer(server -> minecartCrater(world(server))) == 0, "a TNT minecart should not explode");
		check(context.computeOnServer(server -> tntCrater(world(server))) == 0, "lit TNT should not explode");
		context.runOnServer(server -> checkUnlitTnt(world(server)));
		checkTntLighter(context);
		reset(context, NewerGameRule.TNT_EXPLODES);
	}

	/**
	 * How many TNT entities each cause lights: redstone next to a placed block, redstone placed next to the block, an
	 * explosion, a burning arrow, a dispenser with TNT, one with flint and steel, and breaking a block that explodes then.
	 */
	private static String litTnt(final World world) {
		List<ToIntFunction<World>> causes = Arrays.asList(
				w -> {
					w.setBlockState(SITE.east(), Blocks.redstone_block.getDefaultState());
					w.setBlockState(SITE, Blocks.tnt.getDefaultState());
					return primed(w);
				},
				w -> {
					w.setBlockState(SITE, Blocks.tnt.getDefaultState());
					w.setBlockState(SITE.east(), Blocks.redstone_block.getDefaultState());
					return primed(w);
				},
				w -> {
					w.setBlockState(SITE, Blocks.tnt.getDefaultState());
					w.newExplosion(null, SITE.getX() + 0.5, SITE.getY() + 2.0, SITE.getZ() + 0.5, 2.0F, false, true);
					check(w.isAirBlock(SITE), "the explosion should destroy the TNT");
					return primed(w);
				},
				w -> {
					w.setBlockState(SITE, Blocks.tnt.getDefaultState());
					shootBurningArrow(w, SITE);
					return primed(w);
				},
				w -> {
					dispense(w, new ItemStack(Blocks.tnt));
					return primed(w);
				},
				w -> {
					w.setBlockState(SITE.up(), Blocks.tnt.getDefaultState());
					dispense(w, new ItemStack(Items.flint_and_steel));
					return primed(w);
				},
				w -> {
					IBlockState explosive = Blocks.tnt.getDefaultState().withProperty(BlockTNT.EXPLODE, true);
					Blocks.tnt.onBlockDestroyedByPlayer(w, SITE, explosive);
					return primed(w);
				});
		int[] lit = new int[causes.size()];
		for (int i = 0; i < lit.length; i++) {
			clear(world);
			lit[i] = causes.get(i).applyAsInt(world);
		}
		clear(world);
		return Arrays.toString(lit);
	}

	/** A dispenser keeps what it could not use, and redstone and arrows leave the block. */
	private static void checkUnlitTnt(final World world) {
		clear(world);
		check(dispense(world, new ItemStack(Blocks.tnt)).stackSize == 1, "the dispenser should keep its TNT");
		world.setBlockState(SITE.up(), Blocks.tnt.getDefaultState());
		check(dispense(world, new ItemStack(Items.flint_and_steel)).getItemDamage() == 0, "the flint and steel should not wear");
		check(world.getBlockState(SITE.up()).getBlock() == Blocks.tnt, "the dispenser should leave the TNT block");
		world.setBlockState(SITE.up().east(), Blocks.redstone_block.getDefaultState());
		check(world.getBlockState(SITE.up()).getBlock() == Blocks.tnt, "redstone should leave the TNT block");
		clear(world);
		world.setBlockState(SITE, Blocks.tnt.getDefaultState());
		shootBurningArrow(world, SITE);
		check(world.getBlockState(SITE).getBlock() == Blocks.tnt, "a burning arrow should leave the TNT block");
		clear(world);
	}

	private static void shootBurningArrow(final World world, final BlockPos pos) {
		EntityArrow arrow = new EntityArrow(world);
		arrow.setFire(100);
		Blocks.tnt.onEntityCollidedWithBlock(world, pos, world.getBlockState(pos), arrow);
	}

	/** Lets a dispenser that faces up at {@link #SITE} use {@code stack}, and returns what is left of it. */
	private static ItemStack dispense(final World world, final ItemStack stack) {
		world.setBlockState(SITE, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.UP));
		TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(SITE);
		dispenser.setInventorySlotContents(0, stack);
		Blocks.dispenser.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		ItemStack left = dispenser.removeStackFromSlot(0);
		return left == null ? new ItemStack(stack.getItem(), 0) : left;
	}

	private static int primed(final World world) {
		int primed = 0;
		for (EntityTNTPrimed tnt : world.getEntitiesWithinAABB(EntityTNTPrimed.class, around(SITE_REACH))) {
			if (!tnt.isDead) {
				primed++;
			}
		}
		return primed;
	}

	/** How many blocks TNT destroys that was lit already. */
	private static int tntCrater(final World world) {
		buildDirt(world);
		EntityTNTPrimed tnt = new EntityTNTPrimed(world, SITE.getX() + 0.5, SITE.getY() + 5.0, SITE.getZ() + 0.5, null);
		tnt.fuse = 0;
		tnt.onUpdate();
		check(tnt.isDead, "the TNT should be gone");
		return crater(world);
	}

	/** How many blocks a minecart destroys that was lit already, after checking whether a rail can light one. */
	private static int minecartCrater(final World world) {
		buildDirt(world);
		EntityMinecartTNT minecart = new EntityMinecartTNT(world, SITE.getX() + 0.5, SITE.getY() + 5.0, SITE.getZ() + 0.5);
		minecart.onActivatorRailPass(0, 0, 0, true);
		check(minecart.isIgnited() == NewerGameRule.TNT_EXPLODES.isOn(world), "an activator rail should follow the rule");
		NBTTagCompound tag = new NBTTagCompound();
		minecart.writeToNBT(tag);
		tag.setInteger("TNTFuse", 0);
		minecart.readFromNBT(tag);
		minecart.onUpdate();
		check(minecart.isDead, "the minecart should be gone");
		return crater(world);
	}

	private static int crater(final World world) {
		int destroyed = 0;
		for (BlockPos pos : box(SITE_REACH / 2)) {
			if (world.getBlockState(pos).getBlock() != Blocks.dirt) {
				destroyed++;
			}
		}
		clear(world);
		return destroyed;
	}

	/** A player's flint and steel lights a fire next to the TNT instead, and the player learns why. */
	private static void checkTntLighter(final ClientGameTestContext context) {
		try (ChatRecorder chat = new ChatRecorder()) {
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				World world = world(server);
				BlockPos tnt = new BlockPos(player).north(2);
				world.setBlockState(tnt, Blocks.tnt.getDefaultState());
				ItemStack lighter = new ItemStack(Items.flint_and_steel);
				player.inventory.setInventorySlotContents(player.inventory.currentItem, lighter);
				player.theItemInWorldManager.activateBlockOrUseItem(player, world, lighter, tnt, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
				player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
				check(world.getBlockState(tnt).getBlock() == Blocks.tnt, "the TNT should stay");
				check(world.getBlockState(tnt.up()).getBlock() == Blocks.fire, "the flint and steel should light a fire on the TNT");
				world.setBlockToAir(tnt.up());
				world.setBlockToAir(tnt);
			});
			context.waitFor("the reason above the hotbar", client -> chat.contains("TNT explosions are disabled"));
		}
	}

	/** Between two sources, water becomes a source and lava does not, unless the rules say otherwise. */
	private static void checkSources(final ClientGameTestContext context) {
		checkSource(context, "water", Blocks.flowing_water, NewerGameRule.WATER_SOURCE_CONVERSION, true);
		checkSource(context, "lava", Blocks.flowing_lava, NewerGameRule.LAVA_SOURCE_CONVERSION, false);
	}

	private static void checkSource(final ClientGameTestContext context, final String name, final BlockDynamicLiquid liquid,
			final NewerGameRule rule, final boolean expectedByDefault) {
		boolean byDefault = context.computeOnServer(server -> becomesSource(world(server), liquid));
		check(byDefault == expectedByDefault, name + " should behave like 1.8.9 by default, became a source: " + byDefault);
		set(context, rule, !expectedByDefault);
		boolean changed = context.computeOnServer(server -> becomesSource(world(server), liquid));
		reset(context, rule);
		LOGGER.info("Flowing {} becomes a source: {} by default, {} with {} changed", name, byDefault, changed, rule.id());
		check(changed != expectedByDefault, rule.id() + " should decide whether " + name + " becomes a source");
	}

	private static boolean becomesSource(final World world, final BlockDynamicLiquid liquid) {
		clear(world);
		for (BlockPos pos : BlockPos.getAllInBox(SITE.add(-2, -1, -2), SITE.add(2, 0, 2))) {
			world.setBlockState(pos, Blocks.stone.getDefaultState(), 2);
		}
		IBlockState source = liquid.getDefaultState();
		world.setBlockState(SITE.west(), source, 2);
		world.setBlockState(SITE.east(), source, 2);
		world.setBlockState(SITE, source.withProperty(BlockLiquid.LEVEL, 2), 2);
		liquid.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		boolean becameSource = world.getBlockState(SITE).getValue(BlockLiquid.LEVEL) == 0;
		clear(world);
		return becameSource;
	}

	private static void checkVines(final ClientGameTestContext context) {
		int grown = context.computeOnServer(server -> vines(world(server)));
		set(context, NewerGameRule.DO_VINES_SPREAD, false);
		int kept = context.computeOnServer(server -> vines(world(server)));
		reset(context, NewerGameRule.DO_VINES_SPREAD);
		LOGGER.info("One vine becomes {}, and {} while vines do not spread", grown, kept);
		check(grown > 1 && kept == 1, "vines should only spread while the rule is on, was " + grown + " and " + kept);
	}

	private static int vines(final World world) {
		clear(world);
		for (BlockPos pos : BlockPos.getAllInBox(SITE.add(-3, -3, -1), SITE.add(3, 3, -1))) {
			world.setBlockState(pos, Blocks.stone.getDefaultState(), 2);
		}
		IBlockState vine = Blocks.vine.getDefaultState().withProperty(BlockVine.NORTH, true);
		world.setBlockState(SITE, vine, 2);
		for (int i = 0; i < RANDOM_TICKS; i++) {
			Blocks.vine.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		}
		int vines = count(world, Blocks.vine);
		clear(world);
		return vines;
	}

	/** Fire burns everywhere by default, and only near players with a radius; away from them it waits. */
	private static void checkFire(final ClientGameTestContext context) {
		check(context.computeOnServer(server -> burns(world(server))), "fire should burn everywhere by default");
		check(context.computeOnServer(server -> lavaLights(world(server))) > 0, "lava should light fires everywhere by default");
		double distance = context.computeOnServer(server -> Math.sqrt(player(server).getDistanceSq(SITE.getX(), SITE.getY(), SITE.getZ())));
		set(context, NewerGameRule.FIRE_SPREAD_RADIUS_AROUND_PLAYER, (int) Math.floor(distance));
		check(!context.computeOnServer(server -> burns(world(server))), "fire should wait beyond the radius");
		check(context.computeOnServer(server -> lavaLights(world(server))) == 0, "lava should light nothing beyond the radius");
		set(context, NewerGameRule.FIRE_SPREAD_RADIUS_AROUND_PLAYER, (int) Math.ceil(distance));
		check(context.computeOnServer(server -> burns(world(server))), "fire should burn within the radius");
		check(context.computeOnServer(server -> lavaLights(world(server))) > 0, "lava should light fires within the radius");
		set(context, NewerGameRule.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
		check(!context.computeOnServer(server -> burns(world(server))), "a radius of 0 should stop every fire");
		reset(context, NewerGameRule.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
		LOGGER.info("Fire {} blocks from the player burns with a radius beyond that only", distance);
	}

	/** Whether a fire on wood ages, or spreads; one that does not has to look again later. */
	private static boolean burns(final World world) {
		clear(world);
		world.setBlockState(SITE.down(), Blocks.planks.getDefaultState(), 2);
		world.setBlockState(SITE, Blocks.fire.getDefaultState(), 2);
		// Placing the fire scheduled its first update, which the next line replaces.
		pendingUpdates(world, true);
		for (int i = 0; i < 20 && world.getBlockState(SITE).getBlock() == Blocks.fire; i++) {
			Blocks.fire.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		}
		IBlockState fire = world.getBlockState(SITE);
		boolean burnt = fire.getBlock() != Blocks.fire || fire.getValue(BlockFire.AGE) > 0;
		check(burnt || pendingUpdates(world, false) > 0, "a waiting fire should be updated again");
		clear(world);
		return burnt;
	}

	/** How many block updates are scheduled at {@link #SITE}. */
	private static int pendingUpdates(final World world, final boolean remove) {
		List<NextTickListEntry> updates = world.func_175712_a(new StructureBoundingBox(SITE, SITE.add(1, 1, 1)), remove);
		return updates == null ? 0 : updates.size();
	}

	private static int lavaLights(final World world) {
		clear(world);
		world.setBlockState(SITE, Blocks.lava.getDefaultState(), 2);
		for (BlockPos pos : BlockPos.getAllInBox(SITE.add(-1, 0, -1), SITE.add(1, 0, 1))) {
			if (!pos.equals(SITE)) {
				world.setBlockState(pos, Blocks.planks.getDefaultState(), 2);
			}
		}
		for (int i = 0; i < RANDOM_TICKS / 10; i++) {
			Blocks.lava.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		}
		int fires = count(world, Blocks.fire);
		clear(world);
		return fires;
	}

	/** Snow lies one layer deep by default, piles up to the rule's height, and lifts who stands on it. */
	private static void checkSnow(final ClientGameTestContext context) {
		context.runCommand("weather rain 1000000");
		context.waitFor("the rain", client -> client.theWorld.isRaining());
		context.waitTicks(5);
		check(context.computeOnServer(server -> snowed(world(server), 0)).equals("1 to 1"),
				"by default, one layer should settle");
		String kept = context.computeOnServer(server -> snowed(world(server), 1));
		check(kept.equals("1 to 1"), "by default, snow should not pile up, was " + kept);
		set(context, NewerGameRule.SNOW_ACCUMULATION_HEIGHT, 3);
		String piled = context.computeOnServer(server -> snowed(world(server), 2));
		check(piled.equals("2 to 3"), "snow should pile up to 3 layers, was " + piled);
		context.runOnServer(server -> checkLift(world(server)));
		set(context, NewerGameRule.SNOW_ACCUMULATION_HEIGHT, 0);
		String none = context.computeOnServer(server -> snowed(world(server), 0));
		check(none.equals("none"), "no snow should settle, was " + none);
		reset(context, NewerGameRule.SNOW_ACCUMULATION_HEIGHT);
		context.runCommand("weather clear 1000000");
	}

	/** Lets it snow on ground with {@code layers} of snow, and returns how few and how many layers lie there then. */
	private static String snowed(final WorldServer world, final int layers) {
		BlockPos corner = snowField(world);
		for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(15, 0, 15))) {
			world.setBlockState(pos, layers == 0 ? Blocks.air.getDefaultState()
					: Blocks.snow_layer.getDefaultState().withProperty(BlockSnow.LAYERS, layers), 2);
		}
		for (int i = 0; i < RANDOM_TICKS / 10; i++) {
			GameRuleValues.call(world, WorldServer.class, "updateBlocks");
		}
		int fewest = Integer.MAX_VALUE;
		int most = 0;
		for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(15, 0, 15))) {
			IBlockState state = world.getBlockState(pos);
			if (state.getBlock() == Blocks.snow_layer) {
				fewest = Math.min(fewest, state.getValue(BlockSnow.LAYERS));
				most = Math.max(most, state.getValue(BlockSnow.LAYERS));
			}
			world.setBlockToAir(pos);
		}
		String result = most == 0 ? "none" : fewest + " to " + most;
		LOGGER.info("Snow on {} layers: {}", layers, result);
		return result;
	}

	/** An entity on the snow has to end up on top of it, not in it. */
	private static void checkLift(final WorldServer world) {
		BlockPos corner = snowField(world);
		world.setBlockState(corner, Blocks.snow_layer.getDefaultState().withProperty(BlockSnow.LAYERS, 2), 2);
		Entity entity = new EntityCreeper(world);
		entity.setPosition(corner.getX() + 0.5, corner.getY() + 0.125, corner.getZ() + 0.5);
		world.spawnEntityInWorld(entity);
		for (int i = 0; i < 20 * RANDOM_TICKS && world.getBlockState(corner).getValue(BlockSnow.LAYERS) == 2; i++) {
			SnowAccumulation.addLayer(world, corner, 3);
		}
		double height = entity.posY - corner.getY();
		entity.setDead();
		world.setBlockToAir(corner);
		check(height == 0.25, "the snow should lift the entity to 0.25 blocks, was " + height);
	}

	/** A chunk near the player with a cold biome, by the corner of its surface. */
	private static BlockPos snowField(final WorldServer world) {
		BlockPos corner = new BlockPos(SITE.getX() >> 4 << 4, GROUND, SITE.getZ() >> 4 << 4);
		Arrays.fill(world.getChunkFromBlockCoords(corner).getBiomeArray(), (byte) BiomeGenBase.icePlains.biomeID);
		return corner;
	}

	/** While the rule is off, the time until the weather changes stands still, but the change itself is still shown. */
	private static void checkWeather(final ClientGameTestContext context) {
		set(context, NewerGameRule.DO_WEATHER_CYCLE, false);
		context.runOnServer(server -> {
			WorldInfo info = world(server).getWorldInfo();
			info.setCleanWeatherTime(0);
			info.setRaining(false);
			info.setRainTime(3);
			info.setThunderTime(3);
			for (int i = 0; i < 10; i++) {
				world(server).updateWeatherBody();
			}
			check(info.getRainTime() == 3 && info.getThunderTime() == 3 && !info.isRaining(), "the weather should stand still, but it rains in "
					+ info.getRainTime() + " ticks");
			info.setRaining(true);
			float before = world(server).getRainStrength(1.0F);
			for (int i = 0; i < 10; i++) {
				world(server).updateWeatherBody();
			}
			float after = world(server).getRainStrength(1.0F);
			check(Math.abs(after - before - 0.1F) < 1.0E-4F, "the rain should still begin, went from " + before + " to " + after);
			info.setRaining(false);
			GameRuleValues.call(world(server), WorldServer.class, "wakeAllPlayers");
			check(info.getRainTime() == 3, "sleeping should not change the weather");
		});
		reset(context, NewerGameRule.DO_WEATHER_CYCLE);
		context.runOnServer(server -> {
			WorldInfo info = world(server).getWorldInfo();
			// The world may have gone on, and changed its weather, since the rule was reset.
			info.setRaining(false);
			info.setRainTime(3);
			for (int i = 0; i < 3; i++) {
				world(server).updateWeatherBody();
			}
			check(info.isRaining(), "by default, the weather should change");
			GameRuleValues.call(world(server), WorldServer.class, "wakeAllPlayers");
			check(!info.isRaining(), "by default, sleeping should end the rain");
		});
		context.runCommand("weather clear 1000000");
	}

	private static void checkCommands(final ClientGameTestContext context) {
		String fill = "fill 40 60 40 44 64 44 stone";
		String clone = "clone 40 60 40 44 64 44 50 60 50";
		set(context, NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT, 124);
		check(!succeeds(context, fill) && !succeeds(context, clone), "125 blocks should be more than a limit of 124");
		set(context, NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT, 125);
		check(succeeds(context, fill) && succeeds(context, clone), "125 blocks should fit a limit of 125");
		String large = "fill 32 60 32 63 92 63 air";
		reset(context, NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT);
		check(!succeeds(context, large), "33792 blocks should be more than 1.8.9's limit");
		set(context, NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT, 40000);
		check(succeeds(context, large), "a higher limit should allow 33792 blocks");
		reset(context, NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT);

		check(context.computeOnServer(server -> commandBlockRuns(world(server))), "a command block should run by default");
		set(context, NewerGameRule.COMMAND_BLOCKS_ENABLED, false);
		check(!context.computeOnServer(server -> commandBlockRuns(world(server))), "a command block should not run");
		reset(context, NewerGameRule.COMMAND_BLOCKS_ENABLED);
	}

	private static boolean succeeds(final ClientGameTestContext context, final String command) {
		return context.computeOnServer(server -> server.getCommandManager().executeCommand(server, command)) > 0;
	}

	private static boolean commandBlockRuns(final World world) {
		clear(world);
		world.setBlockState(SITE, Blocks.command_block.getDefaultState());
		CommandBlockLogic logic = ((TileEntityCommandBlock) world.getTileEntity(SITE)).getCommandBlockLogic();
		logic.setCommand("setblock ~ ~2 ~ stone");
		logic.trigger(world);
		boolean ran = world.getBlockState(SITE.up(2)).getBlock() == Blocks.stone;
		clear(world);
		return ran;
	}

	/** A spawner next to the player counts down to its next monsters only while the rule is on. */
	private static void checkSpawner(final ClientGameTestContext context) {
		check(context.computeOnServer(server -> spawnerDelay(world(server), player(server))) == 90, "a spawner should run by default");
		set(context, NewerGameRule.SPAWNER_BLOCKS_ENABLED, false);
		check(context.computeOnServer(server -> spawnerDelay(world(server), player(server))) == 100, "a spawner should stand still");
		reset(context, NewerGameRule.SPAWNER_BLOCKS_ENABLED);
	}

	/** The delay of a spawner after 10 ticks that had 100 before. */
	private static int spawnerDelay(final World world, final Entity player) {
		BlockPos pos = new BlockPos(player).north(3);
		world.setBlockState(pos, Blocks.mob_spawner.getDefaultState());
		MobSpawnerBaseLogic logic = ((TileEntityMobSpawner) world.getTileEntity(pos)).getSpawnerBaseLogic();
		NBTTagCompound tag = new NBTTagCompound();
		logic.writeToNBT(tag);
		tag.setShort("Delay", (short) 100);
		logic.readFromNBT(tag);
		for (int i = 0; i < 10; i++) {
			logic.updateSpawner();
		}
		logic.writeToNBT(tag);
		world.setBlockToAir(pos);
		return tag.getShort("Delay");
	}

	private static int count(final World world, final Block block) {
		int found = 0;
		for (BlockPos pos : box(SITE_REACH)) {
			if (world.getBlockState(pos).getBlock() == block) {
				found++;
			}
		}
		return found;
	}

	/** Removes every block and entity around {@link #SITE}. */
	private static void clear(final World world) {
		for (BlockPos pos : box(SITE_REACH)) {
			world.setBlockState(pos, Blocks.air.getDefaultState(), 2);
		}
		for (Entity entity : world.getEntitiesWithinAABB(Entity.class, around(2 * SITE_REACH))) {
			entity.setDead();
			world.removeEntity(entity);
		}
	}

	private static Iterable<BlockPos> box(final int reach) {
		return BlockPos.getAllInBox(SITE.add(-reach, -reach, -reach), SITE.add(reach, reach, reach));
	}

	private static AxisAlignedBB around(final int reach) {
		return new AxisAlignedBB(SITE.add(-reach, -reach, -reach), SITE.add(reach + 1, reach + 1, reach + 1));
	}
}
