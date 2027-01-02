package com.urntt.version.command;

import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import com.urntt.version.recipe.KnownRecipes;
import com.urntt.version.recipe.Unlocks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;

/** {@link Features#RECIPE_COMMAND}: {@code /recipe give|take <players> <recipe>|*}. Recipes have the names of what they make. */
public final class RecipeCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final String KEY = "commands.version.recipe.";
	private static final String GIVE = "give";
	private static final String ALL = "*";
	private static final String VANILLA = "minecraft:";

	public RecipeCommand() {
		super(Features.RECIPE_COMMAND, "recipe", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice(GIVE, "take");
		reader.nextPart();
		Selector players = Selector.readPlayers(reader);
		reader.nextPart();
		Collection<String> recipes = recipes(reader);
		reader.end();
		Tally tally = new Tally();
		for (EntityPlayerMP player : players.needPlayers(source)) {
			KnownRecipes known = KnownRecipes.of(player);
			tally.add(player.getDisplayName(), action.equals(GIVE) ? known.give(recipes) : known.take(recipes));
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, KEY + action + ".failed");
		}
		Replies.announce(source, KEY + action + (tally.isOne() ? ".success.single" : ".success.multiple"), tally.total(), tally.subject());
		return tally.total();
	}

	private static Collection<String> recipes(final CommandReader reader) throws CommandException {
		Collection<String> all = Unlocks.get().allNames();
		reader.suggest(() -> {
			List<String> options = new ArrayList<>(all);
			options.add(ALL);
			return options;
		});
		String text = reader.part();
		if (text.equals(ALL)) {
			return all;
		}
		String name = text.startsWith(VANILLA) ? text.substring(VANILLA.length()) : text;
		if (!all.contains(name)) {
			throw reader.error(KEY + "unknown", text);
		}
		return Collections.singleton(name);
	}
}
