package com.urntt.version.command;

import com.urntt.version.advancement.Advancement;
import com.urntt.version.advancement.AdvancementTree;
import com.urntt.version.advancement.Advancements;
import com.urntt.version.advancement.PlayerAdvancements;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerSelector;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#ADVANCEMENTS}: {@code /advancement (grant|revoke) <targets> (everything|(only|from|through|until)
 * <advancement> [<criterion>])}. Players without advancements are skipped.
 */
public final class AdvancementCommand extends NewerCommand {
	private static final String KEY_PREFIX = "commands.version.advancement.";
	private static final String GRANT = "grant";
	private static final String REVOKE = "revoke";
	private static final String EVERYTHING = "everything";
	private static final String ONLY = "only";
	private static final List<String> MODES = Arrays.asList(EVERYTHING, ONLY, "from", "through", "until");
	private static final int OPERATOR = 2;
	private static final int TARGETS = 1;
	private static final int MODE = 2;
	private static final int ADVANCEMENT = 3;
	private static final int CRITERION = 4;

	public AdvancementCommand() {
		super(Features.ADVANCEMENTS, "advancement", OPERATOR);
	}

	@Override
	public void processCommand(final ICommandSender sender, final String[] args) throws CommandException {
		if (args.length <= MODE || !Arrays.asList(GRANT, REVOKE).contains(args[0]) || !MODES.contains(args[MODE])
				|| args[MODE].equals(EVERYTHING) != (args.length == ADVANCEMENT) || args.length > CRITERION && !args[MODE].equals(ONLY)) {
			throw Replies.wrongUsage(sender, this.getCommandUsage(sender));
		}
		boolean isGranted = args[0].equals(GRANT);
		List<EntityPlayerMP> players = targets(sender, args[TARGETS]);
		if (args[MODE].equals(EVERYTHING)) {
			Collection<Advancement> all = Advancements.tree().all();
			for (EntityPlayerMP player : players) {
				Advancements.of(player).ifPresent(PlayerAdvancements::beQuiet);
			}
			change(sender, players, args[0], ".many", all.size(), (player, own) -> changeAll(player, own, all, isGranted));
			return;
		}
		Advancement advancement = Advancements.tree().get(new ResourceLocation(args[ADVANCEMENT]));
		if (advancement == null) {
			throw Replies.failure(sender, KEY_PREFIX + "unknown", args[ADVANCEMENT]);
		}
		if (args.length > CRITERION) {
			String criterion = String.join(" ", Arrays.asList(args).subList(CRITERION, args.length));
			if (!advancement.criterionNames().contains(criterion)) {
				throw Replies.failure(sender, KEY_PREFIX + "unknown_criterion", advancement.name(), criterion);
			}
			change(sender, players, args[0], ".criterion", advancement.name(),
					(player, own) -> isGranted ? own.grant(player, advancement, criterion) : own.revoke(advancement, criterion), criterion);
			return;
		}
		List<Advancement> chosen = chosen(advancement, args[MODE]);
		change(sender, players, args[0], chosen.size() == 1 ? ".one" : ".many", chosen.size() == 1 ? advancement.name() : (Object) chosen.size(),
				(player, own) -> changeAll(player, own, chosen, isGranted));
	}

	private static boolean changeAll(final EntityPlayerMP player, final PlayerAdvancements own, final Collection<Advancement> all,
			final boolean isGranted) {
		boolean isChanged = false;
		for (Advancement advancement : all) {
			isChanged |= own.change(player, advancement, isGranted);
		}
		return isChanged;
	}

	/** The one, with what leads to it, with what is behind it, or with both. */
	private static List<Advancement> chosen(final Advancement advancement, final String mode) {
		List<Advancement> chosen = new ArrayList<>();
		if (mode.equals("through") || mode.equals("until")) {
			for (Advancement before = advancement.parent(); before != null; before = before.parent()) {
				chosen.add(before);
			}
		}
		chosen.add(advancement);
		if (mode.equals("through") || mode.equals("from")) {
			addBehind(advancement, chosen);
		}
		return chosen;
	}

	private static void addBehind(final Advancement advancement, final List<Advancement> chosen) {
		for (Advancement child : advancement.children()) {
			chosen.add(child);
			addBehind(child, chosen);
		}
	}

	private static List<EntityPlayerMP> targets(final ICommandSender sender, final String text) throws CommandException {
		List<EntityPlayerMP> players = PlayerSelector.hasArguments(text) ? PlayerSelector.matchEntities(sender, text, EntityPlayerMP.class)
				: Collections.singletonList(getPlayer(sender, text));
		List<EntityPlayerMP> able = players.stream().filter(player -> Advancements.of(player).isPresent()).collect(Collectors.toList());
		if (able.isEmpty()) {
			throw Replies.failure(sender, KEY_PREFIX + (players.isEmpty() ? "nobody" : "without_mod"));
		}
		return able;
	}

	/** Does it, and tells for how many players it changed something. */
	private static void change(final ICommandSender sender, final List<EntityPlayerMP> players, final String action, final String what,
			final Object advancement, final BiPredicate<EntityPlayerMP, PlayerAdvancements> change, final String... criterion)
			throws CommandException {
		List<EntityPlayerMP> changed = players.stream().filter(player -> change.test(player, Advancements.of(player).get()))
				.collect(Collectors.toList());
		List<EntityPlayerMP> told = changed.isEmpty() ? players : changed;
		String key = KEY_PREFIX + action + what + (told.size() == 1 ? ".to_one" : ".to_many");
		List<Object> values = new ArrayList<>(Arrays.asList(criterion));
		values.add(advancement);
		values.add(told.size() == 1 ? told.get(0).getDisplayName() : (Object) told.size());
		if (changed.isEmpty()) {
			throw Replies.failure(sender, key + ".failure", values.toArray());
		}
		Replies.announce(sender, key, values.toArray());
	}

	@Override
	public boolean isUsernameIndex(final String[] args, final int index) {
		return index == TARGETS;
	}

	@Override
	public List<String> addTabCompletionOptions(final ICommandSender sender, final String[] args, final BlockPos pos) {
		if (args.length == 1) {
			return getListOfStringsMatchingLastWord(args, GRANT, REVOKE);
		}
		if (args.length == TARGETS + 1) {
			return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
		}
		if (args.length == MODE + 1) {
			return getListOfStringsMatchingLastWord(args, MODES);
		}
		AdvancementTree tree = Advancements.tree();
		if (args.length == ADVANCEMENT + 1 && !args[MODE].equals(EVERYTHING)) {
			return getListOfStringsMatchingLastWord(args, tree.all().stream().map(Advancement::id)
					.sorted(Comparator.comparing(ResourceLocation::toString)).collect(Collectors.toList()));
		}
		Advancement advancement = args.length == CRITERION + 1 && args[MODE].equals(ONLY) ? tree.get(new ResourceLocation(args[ADVANCEMENT])) : null;
		return advancement == null ? null : getListOfStringsMatchingLastWord(args, advancement.criterionNames());
	}
}
