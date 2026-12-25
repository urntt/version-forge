package com.urntt.version.command.parse;

import com.google.gson.JsonParseException;
import com.urntt.version.VersionRules;
import com.urntt.version.advancement.Advancement;
import com.urntt.version.advancement.Advancements;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tags;
import com.urntt.version.data.EntityNames;
import com.urntt.version.data.Range;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

/**
 * Whom a command is about, as 26.4.1 reads it: {@code @s}, {@code @e[type=cow,distance=..5,limit=1]}, a player's name, or a
 * UUID. What only 1.8.9 has, such as {@code r=5}, works here, too.
 */
public final class Selector {
	private static final String KINDS = "aenprs";
	private static final Set<String> OLDER = new HashSet<>(Arrays.asList("x", "y", "z", "dx", "dy", "dz", "r", "rm", "rx", "rxm", "ry", "rym",
			"c", "l", "lm", "m", "team", "name", "type"));
	private static final Set<String> ROOMS = new HashSet<>(Arrays.asList("x", "y", "z", "dx", "dy", "dz"));
	private static final String[] OPTIONS = {"advancements=", "distance=", "dx=", "dy=", "dz=", "gamemode=", "level=", "limit=", "name=", "nbt=",
			"scores=", "sort=", "tag=", "team=", "type=", "x=", "x_rotation=", "y=", "y_rotation=", "z="};
	private static final String SCORE = "score_";
	private static final String MIN = "_min";
	private static final double TURN = 360.0;

	private final char kind;
	private final List<BiPredicate<Entity, Vec3>> tests = new ArrayList<>();
	private final Set<String> once = new HashSet<>();
	private final Set<String> negated = new HashSet<>();
	private final Map<String, Double> rooms = new HashMap<>();
	private String name;
	private boolean isInOneWorld;
	private boolean isForPlayers;
	private int limit;
	private Order order = Order.ARBITRARY;
	/** 1.8.9's ranges of a score, a level, and an angle come in two halves. */
	private final Map<String, double[]> halves = new LinkedHashMap<>();

	private Selector(final char kind) {
		this.kind = kind;
	}

	/** Whether {@code text} is a selector of either version. */
	public static boolean isSelector(final String text) {
		return text.length() >= 2 && text.charAt(0) == '@' && KINDS.indexOf(text.charAt(1)) >= 0
				&& (text.length() == 2 || text.charAt(2) == '[' && text.endsWith("]"));
	}

	/** Whether the mod has to find whom {@code text} names, because 1.8.9 does not know what it says. */
	public static boolean isMeant(final String text) {
		return isNewer(text) && (VersionRules.server(Features.TARGET_SELECTORS) == GameVersion.V26_4_1
				// Without it, "/execute as" would be of little use.
				|| text.startsWith("@s") && VersionRules.server(Features.EXECUTE_COMMAND) == GameVersion.V26_4_1);
	}

	/** Those that a command of 1.8.9 looks for. It then says itself that there is nobody, but not what is wrong with a selector. */
	public static List<Entity> findFor(final ICommandSender sender, final String text, final Class<? extends Entity> kind) {
		if (!sender.canCommandSenderUseCommand(1, "@")) {
			return Collections.emptyList();
		}
		CommandSource source = CommandSource.of(sender);
		CommandReader reader = new CommandReader(source, text);
		try {
			Selector selector = read(reader);
			reader.end();
			return selector.find(source).stream().filter(kind::isInstance).collect(Collectors.toList());
		} catch (CommandException e) {
			IChatComponent message = new ChatComponentTranslation(e.getMessage(), e.getErrorObjects());
			message.getChatStyle().setColor(EnumChatFormatting.RED);
			sender.addChatMessage(message);
			return Collections.emptyList();
		}
	}

	/** Whether a newer selector can find several; also if it is wrong, which {@link #findFor} then tells. */
	public static boolean canBeMany(final String text) {
		try {
			return read(new CommandReader(null, text)).canBeMany();
		} catch (CommandException e) {
			return true;
		}
	}

	/** Whether 1.8.9 does not know what {@code text} says. */
	private static boolean isNewer(final String text) {
		if (!isSelector(text)) {
			return false;
		}
		if (text.charAt(1) == 's' || text.charAt(1) == 'n') {
			return true;
		}
		if (text.length() == 2) {
			return false;
		}
		Set<String> names = new HashSet<>();
		for (String part : text.substring(3, text.length() - 1).split(",")) {
			int equals = part.indexOf('=');
			String option = equals < 0 ? "" : part.substring(0, equals);
			String value = part.substring(equals + 1);
			if (!value.matches("[-!]?[\\w.-]*") || equals >= 0 && (!OLDER.contains(option) && !option.startsWith(SCORE) || !names.add(option))
					|| ROOMS.contains(option) && value.contains(".")
					|| option.equals("type") && !EntityList.isStringValidEntityName(value.replace("!", ""))) {
				return true;
			}
		}
		return false;
	}

	/** Tells who could be named here. */
	static void suggest(final CommandReader reader) {
		reader.suggest(() -> {
			List<String> names = new ArrayList<>(Arrays.asList(MinecraftServer.getServer().getAllUsernames()));
			for (char kind : KINDS.toCharArray()) {
				names.add("@" + kind);
			}
			return names;
		});
	}

	/** Reads a selector, a name, or a UUID. */
	public static Selector read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		suggest(reader);
		if (!reader.skip('@')) {
			Selector selector = new Selector('p');
			selector.name = reader.isQuote() ? reader.string() : reader.part();
			selector.limit = 1;
			if (selector.name.isEmpty()) {
				throw reader.error("commands.version.parse.name");
			}
			return selector;
		}
		char kind = reader.peek();
		if (KINDS.indexOf(kind) < 0 || kind == 0) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.selector", "@" + (kind == 0 ? "" : kind));
		}
		if (reader.sender() != null && !reader.sender().canCommandSenderUseCommand(1, "@")) {
			throw reader.error("commands.version.parse.not_allowed");
		}
		reader.next();
		Selector selector = new Selector(kind);
		selector.isForPlayers = kind == 'a' || kind == 'p' || kind == 'r';
		selector.limit = kind == 'a' || kind == 'e' ? Integer.MAX_VALUE : 1;
		selector.order = kind == 'r' ? Order.RANDOM : kind == 'p' || kind == 'n' ? Order.NEAREST : Order.ARBITRARY;
		if (kind == 'e' || kind == 'n') {
			selector.test(Entity::isEntityAlive);
		}
		if (reader.skip('[')) {
			selector.readOptions(reader);
		}
		return selector;
	}

	private void test(final Predicate<Entity> test) {
		this.tests.add((entity, position) -> test.test(entity));
	}

	private void readOptions(final CommandReader reader) throws CommandException {
		reader.skipSpaces();
		reader.suggest(OPTIONS);
		while (reader.hasNext() && reader.peek() != ']') {
			int start = reader.place();
			reader.suggest(OPTIONS);
			String option = reader.string();
			reader.skipSpaces();
			if (!reader.skip('=')) {
				reader.goTo(start);
				throw reader.error("commands.version.parse.option_value", option);
			}
			reader.skipSpaces();
			this.readOption(reader, option, start);
			reader.skipSpaces();
			if (!reader.skip(',')) {
				break;
			}
			reader.skipSpaces();
		}
		if (!reader.skip(']')) {
			throw reader.error("commands.version.parse.options_end");
		}
		this.halves.forEach(this::addHalves);
	}

	/** An option that a selector can only have once. */
	private void once(final CommandReader reader, final String option, final int start) throws CommandException {
		if (!this.once.add(option)) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.option_twice", option);
		}
	}

	/** Whether the option has a {@code !}, with which there can be several of it. */
	private boolean isNegated(final CommandReader reader, final String option, final int start) throws CommandException {
		boolean isNegated = reader.skip('!');
		reader.skipSpaces();
		if (!isNegated && this.negated.contains(option)) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.option_twice", option);
		}
		if (isNegated && !this.once.contains(option)) {
			this.negated.add(option);
		} else {
			this.once(reader, option, start);
		}
		return isNegated;
	}

	private void readOption(final CommandReader reader, final String option, final int start) throws CommandException {
		if (option.startsWith(SCORE)) {
			boolean isMin = option.endsWith(MIN);
			this.half(SCORE + option.substring(SCORE.length(), option.length() - (isMin ? MIN.length() : 0)), isMin, reader.whole());
			return;
		}
		switch (option) {
		case "x":
		case "y":
		case "z":
		case "dx":
		case "dy":
		case "dz":
			this.once(reader, option, start);
			this.rooms.put(option, reader.decimal());
			this.isInOneWorld = true;
			break;
		case "distance":
			this.once(reader, option, start);
			Range distance = Range.read(reader, false, false);
			if (distance.min() < 0.0 && distance.min() != Double.NEGATIVE_INFINITY || distance.max() < 0.0) {
				throw reader.error("commands.version.parse.distance");
			}
			this.within(distance);
			break;
		case "r":
			this.once(reader, option, start);
			this.within(new Range(0.0, reader.whole()));
			break;
		case "rm":
			this.once(reader, option, start);
			this.within(new Range(reader.whole(), Double.POSITIVE_INFINITY));
			break;
		case "level":
			this.once(reader, option, start);
			Range level = Range.read(reader, true, false);
			if (level.min() < 0.0 && level.min() != Double.NEGATIVE_INFINITY || level.max() < 0.0) {
				throw reader.error("commands.version.parse.level");
			}
			this.players(player -> level.contains(player.experienceLevel));
			break;
		case "l":
		case "lm":
			this.half("level", option.equals("lm"), reader.whole());
			break;
		case "x_rotation":
		case "y_rotation":
			this.once(reader, option, start);
			this.angle(Range.read(reader, false, true), angle(option.charAt(0)));
			break;
		case "rx":
		case "rxm":
		case "ry":
		case "rym":
			this.half("r" + option.charAt(1), option.endsWith("m"), reader.whole());
			break;
		case "limit":
			this.checkNotSelf(reader, option, start);
			this.once(reader, option, start);
			this.limit = reader.whole(1, Integer.MAX_VALUE);
			break;
		case "c":
			this.once(reader, option, start);
			int count = reader.whole();
			this.limit = count == 0 ? Integer.MAX_VALUE : Math.abs(count);
			this.order = count < 0 ? Order.FURTHEST : this.kind == 'r' ? Order.RANDOM : Order.NEAREST;
			break;
		case "sort":
			this.checkNotSelf(reader, option, start);
			this.once(reader, option, start);
			this.order = Order.read(reader);
			break;
		case "gamemode":
		case "m":
			this.gameMode(reader, option, start);
			break;
		case "name":
			boolean isOtherName = this.isNegated(reader, option, start);
			String expectedName = reader.string();
			this.test(entity -> entity.getName().equals(expectedName) != isOtherName);
			break;
		case "team":
			boolean isOtherTeam = this.isNegated(reader, option, start);
			String expectedTeam = reader.word();
			this.test(entity -> teamOf(entity).equals(expectedTeam) != isOtherTeam);
			break;
		case "type":
			this.type(reader, option, start);
			break;
		case "tag":
			boolean isWithout = reader.skip('!');
			reader.skipSpaces();
			String tag = reader.word();
			this.test(entity -> (tag.isEmpty() ? Tags.of(entity).isEmpty() : Tags.of(entity).contains(tag)) != isWithout);
			break;
		case "nbt":
			boolean isOtherData = reader.skip('!');
			reader.skipSpaces();
			NBTTagCompound data = Snbt.readCompound(reader);
			this.test(entity -> NBTUtil.func_181123_a(data, EntityData.of(entity), true) != isOtherData);
			break;
		case "scores":
			this.once(reader, option, start);
			this.scores(reader);
			break;
		case "advancements":
			this.once(reader, option, start);
			this.advancements(reader);
			break;
		default:
			reader.goTo(start);
			throw reader.error("commands.version.parse.option", option);
		}
	}

	private void checkNotSelf(final CommandReader reader, final String option, final int start) throws CommandException {
		if (this.kind == 's') {
			reader.goTo(start);
			throw reader.error("commands.version.parse.option_twice", option);
		}
	}

	private void players(final Predicate<EntityPlayerMP> test) {
		this.isForPlayers = true;
		this.test(entity -> entity instanceof EntityPlayerMP && test.test((EntityPlayerMP) entity));
	}

	private void within(final Range distance) {
		this.isInOneWorld = true;
		this.tests.add((entity, position) -> distance.containsRoot(entity.getDistanceSq(position.xCoord, position.yCoord, position.zCoord)));
	}

	private void half(final String what, final boolean isMin, final int value) {
		this.halves.computeIfAbsent(what, key -> new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})[isMin ? 0 : 1] = value;
	}

	private void addHalves(final String what, final double[] ends) {
		Range range = new Range(ends[0], ends[1]);
		if (what.startsWith(SCORE)) {
			this.score(what.substring(SCORE.length()), range);
		} else if (what.equals("level")) {
			this.players(player -> range.contains(player.experienceLevel));
		} else {
			this.angle(range, angle(what.charAt(1)));
		}
	}

	private static ToDoubleFunction<Entity> angle(final char axis) {
		return axis == 'x' ? entity -> entity.rotationPitch : entity -> entity.rotationYaw;
	}

	private void angle(final Range range, final ToDoubleFunction<Entity> angle) {
		float min = MathHelper.wrapAngleTo180_float(range.min() == Double.NEGATIVE_INFINITY ? 0.0F : (float) range.min());
		float max = MathHelper.wrapAngleTo180_float(range.max() == Double.POSITIVE_INFINITY ? (float) TURN - 1.0F : (float) range.max());
		this.test(entity -> {
			float found = MathHelper.wrapAngleTo180_float((float) angle.applyAsDouble(entity));
			return min > max ? found >= min || found <= max : found >= min && found <= max;
		});
	}

	private void gameMode(final CommandReader reader, final String option, final int start) throws CommandException {
		boolean isOther = this.isNegated(reader, option, start);
		reader.suggest("adventure", "creative", "spectator", "survival");
		String word = reader.word();
		WorldSettings.GameType mode = WorldSettings.GameType.NOT_SET;
		for (WorldSettings.GameType type : WorldSettings.GameType.values()) {
			if (type != WorldSettings.GameType.NOT_SET && (type.getName().equals(word) || option.equals("m") && word.equals("" + type.getID()))) {
				mode = type;
			}
		}
		if (mode == WorldSettings.GameType.NOT_SET) {
			throw reader.error("commands.version.parse.gamemode", word);
		}
		WorldSettings.GameType expected = mode;
		this.players(player -> player.theItemInWorldManager.getGameType() == expected != isOther);
	}

	private static String teamOf(final Entity entity) {
		Team team = entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).getTeam()
				: entity.worldObj.getScoreboard().getPlayersTeam(ScoreHolders.name(entity));
		return team == null ? "" : team.getRegisteredName();
	}

	private void type(final CommandReader reader, final String option, final int start) throws CommandException {
		boolean isOther = reader.skip('!');
		reader.skipSpaces();
		boolean isGroup = reader.skip('#');
		if (!isGroup) {
			// Several groups may be asked for.
			if (this.negated.contains(option) && !isOther || !isOther && !this.once.add(option)) {
				reader.goTo(start);
				throw reader.error("commands.version.parse.option_twice", option);
			}
			if (isOther) {
				this.negated.add(option);
			}
		}
		String type = reader.name(isGroup ? EntityNames::groups : EntityNames::all);
		Predicate<Entity> test;
		try {
			test = EntityNames.parse(Collections.singletonList((isGroup ? "#" : "") + type));
		} catch (JsonParseException e) {
			throw reader.error("commands.version.parse.type", type);
		}
		this.test(entity -> test.test(entity) != isOther);
		if (!isOther && !isGroup) {
			// 1.8.9's @r finds others than players, too, if it is asked for them.
			this.isForPlayers = type.equals("player") || this.isForPlayers && this.kind != 'r';
		}
	}

	private void score(final String objective, final Range range) {
		this.test(entity -> {
			Scoreboard scoreboard = ScoreHolders.scoreboard();
			ScoreObjective found = scoreboard.getObjective(objective);
			String holder = ScoreHolders.name(entity);
			return found != null && scoreboard.entityHasObjective(holder, found)
					&& range.contains(scoreboard.getValueFromObjective(holder, found).getScorePoints());
		});
	}

	private void scores(final CommandReader reader) throws CommandException {
		reader.expect('{');
		reader.skipSpaces();
		while (reader.hasNext() && reader.peek() != '}') {
			String objective = reader.word();
			reader.skipSpaces();
			reader.expect('=');
			reader.skipSpaces();
			this.score(objective, Range.read(reader, true, false));
			reader.skipSpaces();
			if (!reader.skip(',')) {
				break;
			}
			reader.skipSpaces();
		}
		reader.expect('}');
	}

	private void advancements(final CommandReader reader) throws CommandException {
		reader.expect('{');
		reader.skipSpaces();
		while (reader.hasNext() && reader.peek() != '}') {
			ResourceLocation id = new ResourceLocation(reader.name());
			reader.skipSpaces();
			reader.expect('=');
			reader.skipSpaces();
			if (reader.skip('{')) {
				reader.skipSpaces();
				while (reader.hasNext() && reader.peek() != '}') {
					String criterion = reader.name();
					reader.skipSpaces();
					reader.expect('=');
					reader.skipSpaces();
					this.advancement(id, criterion, reader.flag());
					reader.skipSpaces();
					if (!reader.skip(',')) {
						break;
					}
					reader.skipSpaces();
				}
				reader.expect('}');
			} else {
				this.advancement(id, null, reader.flag());
			}
			reader.skipSpaces();
			if (!reader.skip(',')) {
				break;
			}
			reader.skipSpaces();
		}
		reader.expect('}');
	}

	private void advancement(final ResourceLocation id, final String criterion, final boolean isDone) {
		this.players(player -> {
			Advancement advancement = Advancements.tree().get(id);
			return advancement != null && (criterion == null || advancement.criterionNames().contains(criterion))
					&& Advancements.of(player).map(own -> criterion == null ? own.isDone(advancement) : own.isDone(advancement, criterion))
							.orElse(false) == isDone;
		});
	}

	/** Whether there can be more than one. */
	public boolean canBeMany() {
		return this.limit > 1;
	}

	/** Whether it only finds players. */
	public boolean isForPlayers() {
		return this.isForPlayers || this.name != null;
	}

	/** Everyone it finds, who may be nobody. */
	public List<Entity> find(final CommandSource source) {
		if (this.name != null) {
			return this.findNamed();
		}
		Vec3 from = source.getPositionVector();
		Vec3 position = new Vec3(this.rooms.getOrDefault("x", from.xCoord), this.rooms.getOrDefault("y", from.yCoord),
				this.rooms.getOrDefault("z", from.zCoord));
		AxisAlignedBB room = this.room(position);
		Predicate<Entity> isMeant = entity -> (!this.isForPlayers || entity instanceof EntityPlayerMP)
				&& (room == null || room.intersectsWith(entity.getEntityBoundingBox()))
				&& this.tests.stream().allMatch(test -> test.test(entity, position));
		if (this.kind == 's') {
			Entity self = source.getCommandSenderEntity();
			return self != null && isMeant.test(self) ? Collections.singletonList(self) : Collections.emptyList();
		}
		List<Entity> found = new ArrayList<>();
		if (this.isInOneWorld) {
			addAll(source.getEntityWorld(), isMeant, found);
		} else if (this.isForPlayers) {
			// In the order in which they have joined.
			MinecraftServer.getServer().getConfigurationManager().getPlayerList().stream().filter(isMeant).forEach(found::add);
		} else {
			for (World world : MinecraftServer.getServer().worldServers) {
				addAll(world, isMeant, found);
			}
		}
		this.order.apply(found, position);
		return found.size() > this.limit ? new ArrayList<>(found.subList(0, this.limit)) : found;
	}

	private static void addAll(final World world, final Predicate<Entity> isMeant, final List<Entity> found) {
		new ArrayList<>(world.loadedEntityList).stream().filter(isMeant).forEach(found::add);
	}

	private List<Entity> findNamed() {
		MinecraftServer server = MinecraftServer.getServer();
		Entity found = server.getConfigurationManager().getPlayerByUsername(this.name);
		if (found == null && this.name.indexOf('-') > 0) {
			try {
				UUID id = UUID.fromString(this.name);
				found = server.getEntityFromUuid(id);
				if (found == null) {
					found = server.getConfigurationManager().getPlayerByUUID(id);
				}
			} catch (IllegalArgumentException e) {
				// A name with a dash, which nobody has.
				return Collections.emptyList();
			}
		}
		return found == null ? Collections.emptyList() : Collections.singletonList(found);
	}

	/** Where {@code dx}, {@code dy}, and {@code dz} look, if there is one of them. */
	private AxisAlignedBB room(final Vec3 position) {
		if (!this.rooms.containsKey("dx") && !this.rooms.containsKey("dy") && !this.rooms.containsKey("dz")) {
			return null;
		}
		double x = this.rooms.getOrDefault("dx", 0.0);
		double y = this.rooms.getOrDefault("dy", 0.0);
		double z = this.rooms.getOrDefault("dz", 0.0);
		return new AxisAlignedBB(Math.min(x, 0.0), Math.min(y, 0.0), Math.min(z, 0.0), Math.max(x, 0.0) + 1.0, Math.max(y, 0.0) + 1.0,
				Math.max(z, 0.0) + 1.0).offset(position.xCoord, position.yCoord, position.zCoord);
	}

	/** The same, but there must be someone. */
	public List<Entity> need(final CommandSource source) throws CommandException {
		List<Entity> found = this.find(source);
		if (found.isEmpty()) {
			throw Replies.failure(source, "commands.version.no_entity");
		}
		return found;
	}

	/** The one it finds, of whom there must be one. */
	public Entity needOne(final CommandSource source) throws CommandException {
		return this.need(source).get(0);
	}

	/** The players it finds, who may be nobody. */
	public List<EntityPlayerMP> findPlayers(final CommandSource source) {
		return this.find(source).stream().filter(EntityPlayerMP.class::isInstance).map(EntityPlayerMP.class::cast).collect(Collectors.toList());
	}

	/** The players it finds, of whom there must be at least one. */
	public List<EntityPlayerMP> needPlayers(final CommandSource source) throws CommandException {
		List<EntityPlayerMP> players = this.findPlayers(source);
		if (players.isEmpty()) {
			throw Replies.failure(source, "commands.version.no_player");
		}
		return players;
	}

	/** Reads who is meant, which can only be one. */
	public static Selector readOne(final CommandReader reader) throws CommandException {
		int start = reader.place();
		Selector selector = read(reader);
		if (selector.canBeMany()) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.one_entity");
		}
		return selector;
	}

	/** Reads which players are meant. */
	public static Selector readPlayers(final CommandReader reader) throws CommandException {
		int start = reader.place();
		Selector selector = read(reader);
		if (!selector.isForPlayers() && selector.kind != 's') {
			reader.goTo(start);
			throw reader.error("commands.version.parse.only_players");
		}
		return selector;
	}

	/** Reads which player is meant. */
	public static Selector readPlayer(final CommandReader reader) throws CommandException {
		int start = reader.place();
		Selector selector = readPlayers(reader);
		if (selector.canBeMany()) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.one_player");
		}
		return selector;
	}

	/** In which order the found ones come. */
	private enum Order {
		ARBITRARY, NEAREST, FURTHEST, RANDOM;

		private static Order read(final CommandReader reader) throws CommandException {
			reader.suggest("arbitrary", "furthest", "nearest", "random");
			String word = reader.word();
			for (Order order : values()) {
				if (order.name().toLowerCase(Locale.ROOT).equals(word)) {
					return order;
				}
			}
			throw reader.error("commands.version.parse.sort", word);
		}

		private void apply(final List<Entity> found, final Vec3 position) {
			if (this == RANDOM) {
				Collections.shuffle(found);
			} else if (this != ARBITRARY) {
				Comparator<Entity> nearest = Comparator.comparingDouble(entity -> entity.getDistanceSq(position.xCoord, position.yCoord, position.zCoord));
				found.sort(this == NEAREST ? nearest : nearest.reversed());
			}
		}
	}
}
