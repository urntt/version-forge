package com.urntt.version.command.form;

import com.google.common.collect.ImmutableSet;
import com.urntt.version.VersionRules;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.parse.BlockText;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.block.Block;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.Vec3;

/** Turns newer ways to write selectors, places, and blocks into arguments that 1.8.9's own commands understand. */
public final class VanillaArguments {
	/** Those of 1.8.9's commands that take a place. */
	private static final Set<String> WITH_PLACE = ImmutableSet.of("blockdata", "clone", "fill", "particle", "playsound", "replaceitem", "setblock",
			"setworldspawn", "spawnpoint", "stats", "summon", "testforblock", "testforblocks", "tp");
	private static final Pattern LOCAL = Pattern.compile("\\^(-?(\\d+(\\.\\d*)?|\\.\\d+))?");

	private VanillaArguments() {
	}

	public static String[] translate(final ICommandSender sender, final String command, final String[] args) {
		String[] translated = args;
		if (VersionRules.server(Features.TARGET_SELECTORS) == GameVersion.V26_4_1) {
			translated = join(translated);
		}
		if (WITH_PLACE.contains(command) && VersionRules.server(Features.LOCAL_COORDINATES) == GameVersion.V26_4_1) {
			translated = placeLocals(sender, translated);
		}
		if (command.equals("clone") && VersionRules.server(Features.COMMAND_FORMS) == GameVersion.V26_4_1) {
			translated = numberBlocks(translated);
		}
		return translated;
	}

	/** Puts selectors together again that have spaces, such as {@code @e[type=pig, limit=1]}. */
	static String[] join(final String[] args) {
		List<String> joined = new ArrayList<>();
		for (int index = 0; index < args.length; index++) {
			int end = args[index].matches("@\\w\\[.*") ? end(args, index) : index;
			joined.add(String.join(" ", Arrays.asList(args).subList(index, end + 1)));
			index = end;
		}
		return joined.toArray(new String[0]);
	}

	/** Which argument ends the selector that starts at {@code start}; the same one if none does. */
	private static int end(final String[] args, final int start) {
		int depth = 0;
		char quote = 0;
		for (int index = start; index < args.length; index++) {
			String part = args[index];
			for (int place = 0; place < part.length(); place++) {
				char character = part.charAt(place);
				if (quote != 0) {
					if (character == '\\') {
						place++;
					} else if (character == quote) {
						quote = 0;
					}
				} else if (character == '"' || character == '\'') {
					quote = character;
				} else if (character == '[' || character == '{') {
					depth++;
				} else if ((character == ']' || character == '}') && --depth == 0) {
					return index;
				}
			}
		}
		return start;
	}

	/** Writes places like {@code ^ ^ ^1} as the numbers that they mean. */
	private static String[] placeLocals(final ICommandSender sender, final String[] args) {
		String[] placed = args.clone();
		for (int index = 0; index + 2 < args.length; index++) {
			if (isLocal(args[index]) && isLocal(args[index + 1]) && isLocal(args[index + 2])) {
				Vec3 place = Coordinates.local(CommandSource.of(sender), number(args[index]), number(args[index + 1]), number(args[index + 2]));
				placed[index] = plain(place.xCoord);
				placed[index + 1] = plain(place.yCoord);
				placed[index + 2] = plain(place.zCoord);
				index += 2;
			}
		}
		return placed;
	}

	private static boolean isLocal(final String text) {
		return LOCAL.matcher(text).matches();
	}

	private static double number(final String local) {
		return local.length() == 1 ? 0.0 : Double.parseDouble(local.substring(1));
	}

	/** Always with a dot, because 1.8.9 takes the middle of a block for whole numbers. */
	static String plain(final double number) {
		String text = new BigDecimal(Double.toString(number)).toPlainString();
		return text.indexOf('.') < 0 ? text + ".0" : text;
	}

	/** Writes blocks like {@code wool[color=red]} as a name and a number. */
	private static String[] numberBlocks(final String[] args) {
		List<String> numbered = new ArrayList<>();
		for (String arg : args) {
			if (BlockText.isNewer(arg)) {
				try {
					CommandReader reader = new CommandReader(null, arg);
					BlockText block = BlockText.read(reader);
					reader.end();
					numbered.add(Block.blockRegistry.getNameForObject(block.block()).toString());
					numbered.add(Integer.toString(block.metadata()));
					continue;
				} catch (CommandException e) {
					// The command itself says that there is no such block.
				}
			}
			numbered.add(arg);
		}
		return numbered.toArray(new String[0]);
	}
}
