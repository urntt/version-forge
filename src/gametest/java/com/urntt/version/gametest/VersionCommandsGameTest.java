package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.command.Structure;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.item.TimerAccessor;
import com.urntt.version.tick.Ticks;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Uses the commands of newer versions that 1.8.9 lacks. */
final class VersionCommandsGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos FURNACE = new BlockPos(3, GROUND, 3);
	private static final BlockPos SAND = new BlockPos(5, GROUND + 20, 5);
	private static final double PIG_HEIGHT = 60.0;
	/** What a pig falls in 5 ticks: the sum of the speeds before each of them. */
	private static final double FALL_IN_5_TICKS = 0.0784 + 0.155232 + 0.23052736 + 0.3043168128;
	private static final long SECOND = 1_000L;
	private static final int CHUNK = 16;
	/** How many chunks around the one it makes a generator looks for structures. */
	private static final int RANGE = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		checkUnknown(context);
		Settings.choose(context, Features.TICK_COMMAND, GameVersion.V26_4_1);
		checkFreezing(context);
		checkSprinting(context);
		checkRates(context);
		checkMessages(context);
		checkEnd(context);
		context.leaveWorld();

		context.createWorld(new WorldSettings(0L, WorldSettings.GameType.SPECTATOR, true, false, WorldType.DEFAULT));
		Settings.choose(context, Features.LOCATE_COMMAND, GameVersion.V26_4_1);
		checkStructures(context);
		VersionTriggersGameTest.checkStructures(context);
		Settings.choose(context, Features.LOCATE_COMMAND, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** Somebody with a permission level at a place in a world who remembers what a command answers. */
	private static final class Sender implements ICommandSender {
		private final World world;
		private final BlockPos pos;
		private final int level;
		private final List<IChatComponent> answers = new ArrayList<>();

		private Sender(final World world, final BlockPos pos, final int level) {
			this.world = world;
			this.pos = pos;
			this.level = level;
		}

		private String use(final MinecraftServer server, final String command) {
			this.answers.clear();
			int result = server.getCommandManager().executeCommand(this, command);
			return result + this.answers.stream().map(answer -> " " + answer.getUnformattedText()).collect(Collectors.joining());
		}

		@Override
		public String getName() {
			return "Tester";
		}

		@Override
		public IChatComponent getDisplayName() {
			return new ChatComponentText(this.getName());
		}

		@Override
		public void addChatMessage(final IChatComponent message) {
			this.answers.add(message);
		}

		@Override
		public boolean canCommandSenderUseCommand(final int permissionLevel, final String command) {
			return permissionLevel <= this.level;
		}

		@Override
		public BlockPos getPosition() {
			return this.pos;
		}

		@Override
		public Vec3 getPositionVector() {
			return new Vec3(this.pos);
		}

		@Override
		public World getEntityWorld() {
			return this.world;
		}

		@Override
		public Entity getCommandSenderEntity() {
			return null;
		}

		@Override
		public boolean sendCommandFeedback() {
			return false;
		}

		@Override
		public void setCommandStat(final CommandResultStats.Type type, final int amount) {
		}
	}

	private static String use(final ClientGameTestContext context, final String command) {
		return context.computeOnServer(server -> new Sender(world(server), BlockPos.ORIGIN, 4).use(server, command));
	}

	private static void expect(final ClientGameTestContext context, final String command, final String expected) {
		String answer = use(context, command);
		LOGGER.info("/{}: {}", command, answer);
		check(answer.matches(expected), "/" + command + " should answer " + expected + ", but answers " + answer);
	}

	private static void checkUnknown(final ClientGameTestContext context) {
		for (String command : new String[] {"locate", "tick"}) {
			expect(context, command, "0 Unknown command\\. .*");
			check(!isListed(context, command, 4), "1.8.9 should not list /" + command);
		}
		Settings.choose(context, Features.TICK_COMMAND, GameVersion.V26_4_1);
		Settings.choose(context, Features.LOCATE_COMMAND, GameVersion.V26_4_1);
		expect(context, "tick", "0 Usage: /tick .*");
		expect(context, "locate", "0 Usage: /locate .*");
		expect(context, "locate structure village", "0 Could not find a structure of type \"village\" nearby");
		context.runOnServer(server -> {
			String fortress = new Sender(server.worldServerForDimension(-1), BlockPos.ORIGIN, 4).use(server, "locate structure fortress");
			check(fortress.startsWith("0 Could not find"), "a world without structures should have no fortress, but " + fortress);
		});
		expect(context, "locate structure igloo", "0 There is no structure with type \"igloo\"");
		check(isListed(context, "locate", 2) && !isListed(context, "locate", 1), "operators should have /locate");
		check(isListed(context, "tick", 3) && !isListed(context, "tick", 2), "only administrators should have /tick");
		String completions = context.computeOnServer(server -> server.getCommandManager()
				.getTabCompletionOptions(new Sender(world(server), BlockPos.ORIGIN, 4), "locate structure s", BlockPos.ORIGIN).toString());
		check(completions.equals("[stronghold, swamp_hut]"), "the structures with s should be offered, but there is " + completions);
		Settings.choose(context, Features.TICK_COMMAND, GameVersion.VANILLA);
		Settings.choose(context, Features.LOCATE_COMMAND, GameVersion.VANILLA);
	}

	private static boolean isListed(final ClientGameTestContext context, final String command, final int level) {
		return context.computeOnServer(server -> {
			List<ICommand> commands = server.getCommandManager().getPossibleCommands(new Sender(world(server), BlockPos.ORIGIN, level));
			return commands.stream().anyMatch(known -> known.getCommandName().equals(command));
		});
	}

	// Time

	private static void checkFreezing(final ClientGameTestContext context) {
		context.runCommand("tick freeze");
		waitForAnswer(context, 3);
		int id = context.computeOnServer(server -> {
			WorldServer world = world(server);
			EntityPig pig = new EntityPig(world);
			pig.setPosition(3.5, PIG_HEIGHT, 6.5);
			world.spawnEntityInWorld(pig);
			world.setBlockState(SAND, Blocks.sand.getDefaultState());
			world.setBlockState(FURNACE, Blocks.furnace.getDefaultState());
			TileEntityFurnace furnace = (TileEntityFurnace) world.getTileEntity(FURNACE);
			furnace.setInventorySlotContents(0, new ItemStack(Blocks.iron_ore));
			furnace.setInventorySlotContents(1, new ItemStack(Items.coal));
			return pig.getEntityId();
		});
		context.waitFor("the pig", client -> client.theWorld.getEntityByID(id) != null);
		context.runOnClient(client -> client.theWorld.spawnParticle(EnumParticleTypes.HEART, 1.5, 30.0, 1.5, 0.0, 0.0, 0.0));
		String before = state(context, id) + fallenOnClient(context, id);
		context.holdKey(settings -> settings.keyBindForward);
		waitForAnswer(context, 20);
		context.releaseKey(settings -> settings.keyBindForward);
		waitForAnswer(context, 5);
		double walked = context.computeOnServer(server -> player(server).posZ) - 0.5;
		String after = state(context, id) + fallenOnClient(context, id);
		LOGGER.info("A frozen world: {}, and 25 ticks later: {}, while the player walked {} blocks", before, after, walked);
		check(before.equals("pig 0.000, sand, cooked 0, on the client 0.000") && after.equals(before), "nothing should move in a frozen world, but it went from "
				+ before + " to " + after);
		check(walked > 2.0, "the player should walk in a frozen world, but moved by " + walked);
		// Each of the server's messages about the time may set it right once.
		Set<Long> times = new HashSet<>();
		Set<Long> suns = new HashSet<>();
		for (int tick = 0; tick < 10; tick++) {
			context.waitTick();
			context.runOnClient(client -> {
				times.add(client.theWorld.getTotalWorldTime());
				suns.add(client.theWorld.getWorldTime());
			});
		}
		check(times.size() <= 2 && suns.size() <= 2, "the client's time should stand still in a frozen world, but it was " + times + " and " + suns);

		long time = time(context);
		long clientTime = clientTime(context);
		context.runCommand("tick step 5");
		waitForAnswer(context, 15);
		String stepped = state(context, id);
		LOGGER.info("5 steps later: {}", stepped);
		check(stepped.equals(String.format("pig %.3f, falling, cooked 5", FALL_IN_5_TICKS)), "a world should move 5 steps, but was " + stepped);
		check(time(context) == time + 5, "5 steps should last 5 ticks, but lasted " + (time(context) - time));
		check(clientTime(context) - clientTime <= 6 && clientTime(context) > clientTime, "the client's time should move 5 steps, but moved "
				+ (clientTime(context) - clientTime));
		checkDrawing(context, id);

		context.runCommand("tick unfreeze");
		waitForAnswer(context, 10);
		check(time(context) >= time + 14, "time should go on, but went on by " + (time(context) - time));
		check(!state(context, id).equals(stepped), "everything should move again");
		check(context.computeOnClient(client -> client.theWorld.getEntityByID(id).posY) < PIG_HEIGHT - 1.0, "the pig should also fall on the client");
		context.runOnServer(server -> {
			world(server).getEntityByID(id).setDead();
			((TileEntityFurnace) world(server).getTileEntity(FURNACE)).clear();
			world(server).setBlockToAir(FURNACE);
		});
	}

	private static String fallenOnClient(final ClientGameTestContext context, final int pig) {
		return context.computeOnClient(client -> String.format(", on the client %.3f", PIG_HEIGHT - client.theWorld.getEntityByID(pig).posY));
	}

	/** How far the pig fell, whether the sand fell, and how long the furnace has cooked. */
	private static String state(final ClientGameTestContext context, final int pig) {
		return context.computeOnServer(server -> {
			WorldServer world = world(server);
			boolean isFalling = !world.getEntities(EntityFallingBlock.class, entity -> true).isEmpty();
			return String.format("pig %.3f, ", PIG_HEIGHT - world.getEntityByID(pig).posY)
					+ (world.getBlockState(SAND).getBlock() == Blocks.sand ? "sand" : isFalling ? "falling" : "nothing")
					+ ", cooked " + ((TileEntityFurnace) world.getTileEntity(FURNACE)).getField(2);
		});
	}

	private static long time(final ClientGameTestContext context) {
		return context.computeOnServer(server -> world(server).getTotalWorldTime());
	}

	private static long clientTime(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.theWorld.getTotalWorldTime());
	}

	/** Remembers where living entities are drawn. */
	public static final class DrawnPlaces {
		private final List<Double> heights = new ArrayList<>();

		@SubscribeEvent
		public void onDraw(final RenderLivingEvent.Pre<?> event) {
			this.heights.add(event.y);
		}
	}

	/** Between two ticks, a frozen pig has to stay where it is, although it was somewhere else before its last tick. */
	private static void checkDrawing(final ClientGameTestContext context, final int id) {
		DrawnPlaces places = new DrawnPlaces();
		MinecraftForge.EVENT_BUS.register(places);
		context.runOnClient(client -> {
			Entity pig = client.theWorld.getEntityByID(id);
			pig.lastTickPosY = pig.posY + 1.0;
			RenderManager renderer = client.getRenderManager();
			places.heights.clear();
			renderer.renderEntitySimple(pig, 0.25F);
			renderer.renderEntitySimple(pig, 1.0F);
		});
		MinecraftForge.EVENT_BUS.unregister(places);
		check(places.heights.size() == 2 && places.heights.get(0).equals(places.heights.get(1)), "a frozen pig should not be drawn at the heights "
				+ places.heights);
	}

	/** A sprint in a frozen world, which is frozen again afterwards. */
	private static void checkSprinting(final ClientGameTestContext context) {
		context.runCommand("tick freeze");
		waitForAnswer(context, 3);
		long time = time(context);
		long start = System.nanoTime();
		context.runCommand("tick sprint 10s");
		context.waitFor("the sprint to end", client -> !Ticks.server().isSprinting());
		double seconds = (System.nanoTime() - start) / 1.0E9;
		waitForAnswer(context, 5);
		long sprinted = time(context) - time;
		LOGGER.info("A sprint of 10 seconds takes {} seconds and {} ticks", seconds, sprinted);
		check(sprinted == 200 && seconds < 7.0, "a sprint should be faster and last 200 ticks, but took " + seconds + " s and " + sprinted + " ticks");
		check(Ticks.server().isFrozen() && context.computeOnClient(client -> !Ticks.client().runs()), "the world should be frozen again");
		context.runCommand("tick unfreeze");
	}

	private static void checkRates(final ClientGameTestContext context) {
		double normal = measure(context, "20");
		double slow = measure(context, "4");
		float clientSpeed = context.computeOnClient(client -> ((TimerAccessor) client).version$timer().timerSpeed);
		double fast = measure(context, "100");
		float fastClientSpeed = context.computeOnClient(client -> ((TimerAccessor) client).version$timer().timerSpeed);
		double fastest = measure(context, "4000");
		context.runCommand("tick rate 20");
		LOGGER.info("The server's ticks per second at rates of 20, 4, 100, and 4000: {}, {}, {}, {}, and the client's speed {} and {}", normal, slow, fast,
				fastest, clientSpeed, fastClientSpeed);
		check(normal > 14.0 && normal < 26.0, "there should be 20 ticks per second, but there are " + normal);
		check(slow > 2.5 && slow < 5.5, "there should be 4 ticks per second, but there are " + slow);
		check(fast > 40.0 && fast < 120.0, "there should be 100 ticks per second, but there are " + fast);
		check(fastest > 250.0, "there should be more ticks per second, but there are " + fastest);
		check(clientSpeed == 0.2F && fastClientSpeed == 1.0F, "the client should only get slower, but its speeds are " + clientSpeed + " and "
				+ fastClientSpeed);
	}

	private static double measure(final ClientGameTestContext context, final String rate) {
		context.runCommand("tick rate " + rate);
		context.waitTicks(3);
		int ticks = context.computeOnServer(MinecraftServer::getTickCounter);
		long start = System.nanoTime();
		try {
			Thread.sleep(2L * SECOND);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
		int last = context.computeOnServer(MinecraftServer::getTickCounter);
		return (last - ticks) * 1.0E9 / (System.nanoTime() - start);
	}

	private static void checkMessages(final ClientGameTestContext context) {
		String number = "[0-9.]+";
		expect(context, "tick query", "1 The game is running .* Target tick rate: 20.0 per second. Average time per tick: " + number + "ms \\(Target: 50.0ms\\) "
				+ "Percentiles: P50: " + number + "ms P95: " + number + "ms P99: " + number + "ms. Sample: 100");
		expect(context, "tick step", "0 Unable to step the game - the game must be frozen first");
		expect(context, "tick step stop", "0 No tick step in progress");
		expect(context, "tick sprint stop", "0 No tick sprint in progress");
		expect(context, "tick rate 0.5", "0 The number you have entered .* is too small, .*");
		expect(context, "tick sprint 5x", "0 Invalid unit");
		expect(context, "tick freeze", "1 The game is frozen");
		expect(context, "tick step 1d", "1 Stepping 24000 tick\\(s\\)");
		expect(context, "tick step stop", "1 Interrupted the current tick step");
		expect(context, "tick unfreeze", "1 The game is running normally");
		expect(context, "tick sprint 3d", "1 The game is sprinting");
		expect(context, "tick sprint stop", "1 Sprint completed with [0-9]+ ticks per second, or " + number + " ms per tick Interrupted the current tick sprint");
		expect(context, "tick rate 33.5", "1 Set the target tick rate to 33.5 per second");
	}

	/** Without the command, nobody could unfreeze the world. */
	private static void checkEnd(final ClientGameTestContext context) {
		context.runCommand("tick rate 10");
		context.runCommand("tick freeze");
		waitForAnswer(context, 3);
		Settings.choose(context, Features.TICK_COMMAND, GameVersion.VANILLA);
		long time = time(context);
		waitForAnswer(context, 10);
		check(time(context) > time + 5 && Ticks.server().isNormal() && Ticks.server().millisPerTick() == 50L, "a server without the command should run normally");
		check(context.computeOnClient(client -> Ticks.client().isNormal() && ((TimerAccessor) client).version$timer().timerSpeed == 1.0F),
				"its client should run normally");
		waitForServer(context, 1);
	}

	// Structures

	private static void checkStructures(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			WorldServer surface = world(server);
			checkStructure(server, surface, "village", "Village", "");
			checkStructure(server, surface, "minecraft:stronghold", "Stronghold", "");
			checkStructure(server, surface, "mineshaft", "Mineshaft", "");
			checkStructure(server, surface, "desert_pyramid", "Temple", "DesertPyramid");
			checkStructure(server, surface, "jungle_pyramid", "Temple", "JunglePyramid");
			checkStructure(server, surface, "#minecraft:swamp_hut", "Temple", "SwampHut");
			checkStructure(server, surface, "monument", "Monument", "");
			checkStructure(server, server.worldServerForDimension(-1), "fortress", "Fortress", "");
			String missing = new Sender(surface, BlockPos.ORIGIN, 4).use(server, "locate structure fortress");
			check(missing.startsWith("0 Could not find"), "the surface should have no fortress, but " + missing);
		});
	}

	/** Looks for a structure from the origin and again from near it, and lets a generator make the chunks there. */
	private static void checkStructure(final MinecraftServer server, final WorldServer world, final String name, final String generator, final String part) {
		long start = System.nanoTime();
		BlockPos first = locate(server, world, BlockPos.ORIGIN, name);
		double millis = (System.nanoTime() - start) / 1.0E6;
		BlockPos from = first.add(70, 0, -45);
		BlockPos second = locate(server, world, from, name);
		List<BlockPos> made = make(world, from, generator, part);
		LOGGER.info("The nearest {} is at {} (found in {} ms); from {} it is {}, where the game makes {}", name, first, millis, from, second, made);
		check(made.contains(first), "the game should make a " + name + " at " + first + ", but makes " + made);
		double nearest = made.stream().mapToDouble(pos -> pos.distanceSq(from)).min().getAsDouble();
		check(made.contains(second) && second.distanceSq(from) == nearest, "of " + made + ", the nearest from " + from + " should not be " + second);
		BlockPos inside = inside(world, name, first);
		check(!Structure.byId(name.replaceAll("^.*:", "")).get().contains(world, new BlockPos(inside.getX(), 255, inside.getZ())),
				"nothing of a " + name + " should be at the top of the world");
	}

	/** A place in a structure whose nearest one starts at {@code corner}. */
	static BlockPos inside(final WorldServer world, final String name, final BlockPos corner) {
		Structure structure = Structure.byId(name.replaceAll("^.*:", "")).get();
		world.getChunkFromBlockCoords(corner);
		for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(CHUNK - 1, 120, CHUNK - 1))) {
			if (structure.contains(world, pos)) {
				return pos;
			}
		}
		throw new AssertionError("The game should know where the " + name + " at " + corner + " is");
	}

	static BlockPos locate(final MinecraftServer server, final World world, final BlockPos from, final String name) {
		Sender sender = new Sender(world, from, 2);
		String answer = sender.use(server, "locate structure " + name);
		check(answer.matches("1 The nearest " + name + " is at \\[-?[0-9]+, ~, -?[0-9]+] \\([0-9]+ blocks away\\)"), "there should be a " + name + ", but "
				+ answer);
		String[] numbers = answer.replaceAll("^.*\\[(.*), ~, (.*)] \\((.*) blocks.*$", "$1 $2 $3").split(" ");
		BlockPos pos = new BlockPos(Integer.parseInt(numbers[0]), 0, Integer.parseInt(numbers[1]));
		check(Integer.parseInt(numbers[2]) == (int) Math.hypot(pos.getX() - from.getX(), pos.getZ() - from.getZ()), "the distance should not be " + answer);
		IChatComponent coordinates = (IChatComponent) ((ChatComponentTranslation) sender.answers.get(0)).getFormatArgs()[1];
		check(coordinates.getChatStyle().getChatClickEvent().getValue().equals("/tp " + pos.getX() + " ~ " + pos.getZ()), "a click should teleport");
		return pos;
	}

	/** Lets a new generator make the chunk around {@code pos}, and answers with the corners of the structures it starts nearby. */
	@SuppressWarnings("unchecked")
	private static List<BlockPos> make(final WorldServer world, final BlockPos pos, final String name, final String part) {
		IChunkProvider chunks = world.provider.createChunkGenerator();
		chunks.provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
		List<BlockPos> starts = new ArrayList<>();
		for (Field field : chunks.getClass().getDeclaredFields()) {
			field.setAccessible(true);
			Object value;
			try {
				value = field.get(chunks);
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
			if (!(value instanceof MapGenStructure) || !((MapGenStructure) value).getStructureName().equals(name)) {
				continue;
			}
			for (StructureStart start : ((Map<Long, StructureStart>) Internals.get(value, MapGenStructure.class, "structureMap")).values()) {
				boolean isNear = Math.abs(start.getChunkPosX() - (pos.getX() >> 4)) <= RANGE && Math.abs(start.getChunkPosZ() - (pos.getZ() >> 4)) <= RANGE;
				if (isNear && start.isSizeableStructure() && start.getComponents().get(0).getClass().getSimpleName().contains(part)) {
					starts.add(new BlockPos(start.getChunkPosX() * CHUNK, 0, start.getChunkPosZ() * CHUNK));
				}
			}
		}
		return starts;
	}
}
