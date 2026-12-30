package com.urntt.version.command.function;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.data.DataPacks;
import com.urntt.version.data.Fields;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.tick.Ticks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** {@link Features#FUNCTION_COMMANDS}: the functions of the world's data packs, their groups, and how they run. */
public final class Functions {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	/** The folders' names until 1.20.6, and since then. */
	private static final String FOLDER = "function";
	private static final String GROUPS_FOLDER = "tags/function";
	private static final char GROUP = '#';
	private static final ResourceLocation EACH_TICK = new ResourceLocation("tick");
	private static final ResourceLocation AFTER_LOADING = new ResourceLocation("load");
	/** How many commands can run because of one, as the game rule {@code max_command_sequence_length} of 26.4.1 has it. */
	private static final int MOST_COMMANDS = 65536;
	/** How many functions can wait for each other. In 26.4.1, only the number of commands counts. */
	private static final int MOST_WAITING = 400;

	private static final Deque<Frame> RUNNING = new ArrayDeque<>();
	private static Map<ResourceLocation, CommandFunction> functions;
	private static Map<ResourceLocation, List<CommandFunction>> groups;
	private static boolean isNew;
	private static int commands;

	private Functions() {
	}

	public static String name(final ResourceLocation id) {
		return Fields.plain(id.toString());
	}

	/** Forgets everything, because another world starts or the files are to be read again. */
	public static void clear() {
		functions = null;
		groups = null;
		RUNNING.clear();
	}

	private static void load() {
		if (functions != null) {
			return;
		}
		functions = new TreeMap<>(Comparator.comparing(ResourceLocation::toString));
		groups = new TreeMap<>(Comparator.comparing(ResourceLocation::toString));
		isNew = true;
		MinecraftServer server = MinecraftServer.getServer();
		DataPacks.read(server, FOLDER, ".mcfunction").forEach((id, text) -> {
			try {
				functions.put(id, CommandFunction.parse(id, text));
			} catch (IllegalArgumentException e) {
				LOGGER.error("Left out the function {}: {}", id, e.getMessage());
			}
		});
		Map<ResourceLocation, String> tags = DataPacks.read(server, GROUPS_FOLDER, ".json");
		for (ResourceLocation id : tags.keySet()) {
			Set<CommandFunction> members = new LinkedHashSet<>();
			try {
				addMembers(id, tags, new LinkedHashSet<>(), members);
				groups.put(id, new ArrayList<>(members));
			} catch (RuntimeException e) {
				LOGGER.error("Left out the group of functions {}: {}", id, e.getMessage());
			}
		}
	}

	private static void addMembers(final ResourceLocation id, final Map<ResourceLocation, String> tags, final Set<ResourceLocation> above,
			final Set<CommandFunction> members) {
		String text = tags.get(id);
		if (text == null) {
			throw new IllegalArgumentException("there is no group " + id);
		}
		if (!above.add(id)) {
			throw new IllegalArgumentException("the group " + id + " contains itself");
		}
		JsonArray values = new JsonParser().parse(text).getAsJsonObject().getAsJsonArray("values");
		for (JsonElement value : values) {
			JsonObject entry = value.isJsonObject() ? value.getAsJsonObject() : null;
			String name = entry == null ? value.getAsString() : entry.get("id").getAsString();
			boolean isNeeded = entry == null || !entry.has("required") || entry.get("required").getAsBoolean();
			if (name.charAt(0) == GROUP) {
				ResourceLocation group = new ResourceLocation(name.substring(1));
				if (isNeeded || tags.containsKey(group)) {
					addMembers(group, tags, above, members);
				}
				continue;
			}
			CommandFunction function = functions.get(new ResourceLocation(name));
			if (function != null) {
				members.add(function);
			} else if (isNeeded) {
				throw new IllegalArgumentException("there is no function " + name);
			}
		}
		above.remove(id);
	}

	/** Runs what is to run in each tick, and what is due. */
	public static void tick() {
		if (VersionRules.server(Features.FUNCTION_COMMANDS) != GameVersion.V26_4_1) {
			return;
		}
		load();
		if (Ticks.server().runs()) {
			CommandSource source = CommandSource.of(MinecraftServer.getServer()).silently();
			if (isNew) {
				isNew = false;
				runAll(source, groups.get(AFTER_LOADING));
			}
			runAll(source, groups.get(EACH_TICK));
			ScheduledFunctions.get().run(source);
		}
	}

	private static void runAll(final CommandSource source, final List<CommandFunction> all) {
		if (all == null) {
			return;
		}
		for (CommandFunction function : all) {
			try {
				run(source, function, null);
			} catch (CommandException e) {
				LOGGER.warn("Could not run the function {}: {}", function.id, e.getMessage());
			}
		}
	}

	/** Reads the name of a function, or of a group after {@code #}. */
	public static Called read(final CommandReader reader) throws CommandException {
		reader.suggest(Functions::names);
		boolean isGroup = reader.skip(GROUP);
		return new Called(new ResourceLocation(reader.name()), isGroup);
	}

	private static Collection<String> names() {
		load();
		List<String> names = new ArrayList<>();
		groups.keySet().forEach(id -> names.add(GROUP + id.toString()));
		functions.keySet().forEach(id -> names.add(id.toString()));
		return names;
	}

	/** A function or a group that a command names. */
	public static final class Called {
		public final ResourceLocation id;
		public final boolean isGroup;

		Called(final ResourceLocation id, final boolean isGroup) {
			this.id = id;
			this.isGroup = isGroup;
		}

		/** With {@code #} if it is a group. */
		static Called parse(final String name) {
			boolean isGroup = name.indexOf(GROUP) == 0;
			return new Called(new ResourceLocation(isGroup ? name.substring(1) : name), isGroup);
		}

		@Override
		public String toString() {
			return (this.isGroup ? String.valueOf(GROUP) : "") + this.id;
		}

		/** Its functions, null if there is no such function or group. */
		List<CommandFunction> find() {
			load();
			CommandFunction function = this.isGroup ? null : functions.get(this.id);
			return this.isGroup ? groups.get(this.id) : function == null ? null : Collections.singletonList(function);
		}

		public List<CommandFunction> need(final CommandSource source) throws CommandException {
			List<CommandFunction> found = this.find();
			if (found == null) {
				throw Replies.failure(source, this.isGroup ? "commands.version.function.unknown_tag" : "commands.version.function.unknown", name(this.id));
			}
			return found;
		}
	}

	/**
	 * Runs the commands of a function, whose messages nobody gets.
	 *
	 * @return what {@code /return} gives back, null if it does not come to that
	 */
	public static Returned run(final CommandSource source, final CommandFunction function, final NBTTagCompound arguments) throws CommandException {
		List<String> lines = function.commands(source, arguments);
		if (RUNNING.isEmpty()) {
			commands = 0;
		}
		if (RUNNING.size() >= MOST_WAITING) {
			throw Replies.failure(source, "commands.version.function.too_deep", MOST_WAITING);
		}
		CommandSource silent = source.withoutListeners().silently();
		Frame frame = new Frame();
		RUNNING.push(frame);
		try {
			for (String line : lines) {
				if (commands++ >= MOST_COMMANDS) {
					LOGGER.info("Stopped the function {}, because too many commands ran at once", function.id);
					break;
				}
				MinecraftServer.getServer().getCommandManager().executeCommand(silent.afresh(), line);
				if (frame.isOver) {
					break;
				}
			}
		} finally {
			RUNNING.pop();
		}
		return frame.returned;
	}

	/** Ends the function that runs, if one does. */
	static void end(final boolean isSuccess, final int value) {
		Frame frame = RUNNING.peek();
		if (frame != null) {
			frame.returned = new Returned(isSuccess, value);
			frame.isOver = true;
		}
	}

	/** Lets the function that runs end with what comes of the next command, or not any more. */
	static void setReturning(final boolean isReturning) {
		if (!RUNNING.isEmpty()) {
			RUNNING.peek().isReturning = isReturning;
		}
	}

	static boolean isReturning() {
		return !RUNNING.isEmpty() && RUNNING.peek().isReturning;
	}

	/** Whether a command has just ended the function that runs. */
	public static boolean isOver() {
		return !RUNNING.isEmpty() && RUNNING.peek().isOver;
	}

	/** A function that runs. */
	private static final class Frame {
		private boolean isOver;
		private boolean isReturning;
		private Returned returned;
	}

	/** What a function gives back. */
	public static final class Returned {
		public final boolean isSuccess;
		/** 0 without success. */
		public final int value;

		private Returned(final boolean isSuccess, final int value) {
			this.isSuccess = isSuccess;
			this.value = value;
		}
	}
}
