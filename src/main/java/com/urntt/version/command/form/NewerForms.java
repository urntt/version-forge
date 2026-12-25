package com.urntt.version.command.form;

import com.google.common.collect.ImmutableMap;
import com.urntt.version.VersionRules;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ExecuteCommand;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

/** What 1.8.9's own commands understand besides what they always have. Their own forms go on to work. */
public final class NewerForms {
	private static final Map<String, Form> FORMS = ImmutableMap.<String, Form>builder()
			.put("effect", new Form(Features.COMMAND_FORMS, EffectForms.WORDS, EffectForms::run))
			.put("execute", new Form(Features.EXECUTE_COMMAND, ExecuteCommand.words(), ExecuteCommand::runCounted))
			.put("fill", new Form(Features.COMMAND_FORMS, args -> BlockForms.isNewer(args, 6), BlockForms::fill))
			.put("setblock", new Form(Features.COMMAND_FORMS, args -> BlockForms.isNewer(args, 3), BlockForms::set))
			.put("testforblock", new Form(Features.COMMAND_FORMS, args -> BlockForms.isNewer(args, 3), BlockForms::test))
			.put("xp", new Form(Features.COMMAND_FORMS, ExperienceCommand.WORDS, ExperienceCommand::change))
			.build();

	private NewerForms() {
	}

	/** Runs a command if its form is a newer one, and answers with whether it is. */
	public static boolean run(final String command, final ICommandSender sender, final String[] args) throws CommandException {
		if (command.equals("tp") && sender instanceof CommandSource) {
			TeleportForm.run((CommandSource) sender, args);
			return true;
		}
		Form form = FORMS.get(command);
		if (form == null || !form.isMeant(args)) {
			return false;
		}
		CommandSource source = CommandSource.of(sender);
		source.setCommandStat(CommandResultStats.Type.QUERY_RESULT,
				form.body.run(source, new CommandReader(source, String.join(" ", args))));
		return true;
	}

	/** What someone who types a newer form could type next, or null if that is 1.8.9's business. */
	public static List<String> suggestions(final String command, final ICommandSender sender, final String[] args, final BlockPos pos) {
		Form form = FORMS.get(command);
		if (form == null || !form.exists()) {
			return null;
		}
		if (args.length == 1 && form.words.length > 0) {
			// Either the first word of a newer form, or who the older one is for.
			List<String> words = new ArrayList<>(Arrays.asList(form.words));
			words.addAll(Arrays.asList(MinecraftServer.getServer().getAllUsernames()));
			return CommandBase.getListOfStringsMatchingLastWord(args, words);
		}
		return form.isMeant(args) ? ReadCommand.suggestions(form.body, sender, args, pos) : null;
	}

	/** One more way to use a command. */
	private static final class Form {
		private final Feature feature;
		private final String[] words;
		private final Predicate<String[]> test;
		private final ReadCommand.Body body;

		private Form(final Feature feature, final Predicate<String[]> test, final ReadCommand.Body body) {
			this.feature = feature;
			this.words = new String[0];
			this.test = test;
			this.body = body;
		}

		/** One that starts with one of some words. */
		private Form(final Feature feature, final String[] words, final ReadCommand.Body body) {
			this.feature = feature;
			this.words = words;
			this.test = args -> args.length > 0 && Arrays.asList(words).contains(args[0]);
			this.body = body;
		}

		private boolean exists() {
			return VersionRules.server(this.feature) == GameVersion.V26_4_1;
		}

		private boolean isMeant(final String[] args) {
			return this.exists() && this.test.test(args);
		}
	}
}
