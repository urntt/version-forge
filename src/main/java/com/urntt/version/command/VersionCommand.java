package com.urntt.version.command;

import com.urntt.version.VersionMod;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import com.urntt.version.text.ServerTexts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

/**
 * {@code /version rules}, {@code set <feature> <version>}, {@code preset <version>}, and {@code reload}, as urntt/version
 * adds them to the {@code /version} of newer releases. Everyone may read the rules; the subcommands that change them
 * require an operator, like vanilla's commands that change the game.
 */
public final class VersionCommand extends CommandBase {
	private static final String RULES = "rules";
	private static final String SET = "set";
	private static final String PRESET = "preset";
	private static final String RELOAD = "reload";
	private static final int EVERYONE = 0;
	/** The permission level vanilla asks for commands such as {@code /gamerule}. */
	private static final int OPERATOR = 2;
	private static final String KEY_PREFIX = "commands.version.";

	@Override
	public String getCommandName() {
		return VersionMod.MOD_ID;
	}

	@Override
	public String getCommandUsage(final ICommandSender sender) {
		return KEY_PREFIX + "usage";
	}

	@Override
	public int getRequiredPermissionLevel() {
		return EVERYONE;
	}

	@Override
	public boolean canCommandSenderUseCommand(final ICommandSender sender) {
		return true;
	}

	@Override
	public void processCommand(final ICommandSender sender, final String[] args) {
		String subcommand = args.length == 0 ? "" : args[0];
		if (args.length == 1 && subcommand.equals(RULES)) {
			showRules(sender);
		} else if (!this.mayChange(sender) && Arrays.asList(SET, PRESET, RELOAD).contains(subcommand)) {
			fail(sender, "commands.generic.permission");
		} else if (args.length == 3 && subcommand.equals(SET)) {
			this.set(sender, args[1], args[2]);
		} else if (args.length == 2 && subcommand.equals(PRESET)) {
			this.preset(sender, args[1]);
		} else if (args.length == 1 && subcommand.equals(RELOAD)) {
			this.reload(sender);
		} else {
			fail(sender, "commands.generic.usage", ServerTexts.translatable(sender, this.getCommandUsage(sender)));
		}
	}

	@Override
	public List<String> addTabCompletionOptions(final ICommandSender sender, final String[] args, final BlockPos pos) {
		List<String> options = new ArrayList<>();
		if (args.length == 1) {
			options.add(RULES);
			if (this.mayChange(sender)) {
				Collections.addAll(options, SET, PRESET, RELOAD);
			}
		} else if (args.length == 2 && args[0].equals(SET)) {
			for (Feature feature : Features.ALL) {
				options.add(feature.id());
			}
		} else if (args.length == 3 && args[0].equals(SET)) {
			Optional<Feature> feature = Features.byId(args[1]);
			addIds(options, feature.isPresent() ? feature.get().versions() : Collections.<GameVersion>emptyList());
		} else if (args.length == 2 && args[0].equals(PRESET)) {
			addIds(options, GameVersion.NEWEST_FIRST);
		}
		return getListOfStringsMatchingLastWord(args, options);
	}

	private static void addIds(final List<String> options, final List<GameVersion> versions) {
		for (GameVersion version : versions) {
			options.add(version.id());
		}
	}

	private boolean mayChange(final ICommandSender sender) {
		return sender.canCommandSenderUseCommand(OPERATOR, this.getCommandName());
	}

	private static void showRules(final ICommandSender sender) {
		Optional<ServerRules> rules = ServerRules.current();
		if (!rules.isPresent()) {
			return;
		}
		sender.addChatMessage(ServerTexts.translatable(sender, KEY_PREFIX + (rules.get().isHosted()
				? "rules.header.hosted"
				: "rules.header")));
		for (Feature feature : Features.ALL) {
			if (feature.kind().isSuggested()) {
				sender.addChatMessage(ServerTexts.translatable(sender, KEY_PREFIX + "rules.entry", name(sender, feature),
						rules.get().choices().get(feature).id()));
			}
		}
	}

	private void set(final ICommandSender sender, final String featureId, final String versionId) {
		Optional<ServerRules> rules = dedicated(sender);
		if (!rules.isPresent()) {
			return;
		}
		Optional<Feature> feature = Features.byId(featureId);
		if (!feature.isPresent()) {
			fail(sender, KEY_PREFIX + "set.unknown_feature", featureId);
			return;
		}
		IChatComponent name = name(sender, feature.get());
		Optional<GameVersion> version = GameVersion.byId(versionId);
		if (!version.isPresent() || !feature.get().supports(version.get())) {
			fail(sender, KEY_PREFIX + "set.unsupported", name, versionId);
		} else if (!rules.get().set(feature.get(), version.get())) {
			fail(sender, KEY_PREFIX + "set.unchanged", name, versionId);
		} else {
			this.announce(sender, KEY_PREFIX + "set.success", name, versionId);
		}
	}

	private void preset(final ICommandSender sender, final String versionId) {
		Optional<ServerRules> rules = dedicated(sender);
		if (!rules.isPresent()) {
			return;
		}
		Optional<GameVersion> version = GameVersion.byId(versionId);
		if (!version.isPresent()) {
			fail(sender, KEY_PREFIX + "preset.unknown", versionId);
		} else if (!rules.get().preset(version.get())) {
			fail(sender, KEY_PREFIX + "preset.unchanged", versionId);
		} else {
			this.announce(sender, KEY_PREFIX + "preset.success", versionId);
		}
	}

	private void reload(final ICommandSender sender) {
		Optional<ServerRules> rules = dedicated(sender);
		if (rules.isPresent()) {
			this.announce(sender, KEY_PREFIX + (rules.get().reload() ? "reload.changed" : "reload.unchanged"));
		}
	}

	/**
	 * The rules of a dedicated server. An integrated server follows its host's settings screen instead, which the
	 * reply says.
	 */
	private static Optional<ServerRules> dedicated(final ICommandSender sender) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isPresent() && rules.get().isHosted()) {
			fail(sender, KEY_PREFIX + "hosted");
			return Optional.empty();
		}
		return rules;
	}

	private static IChatComponent name(final ICommandSender receiver, final Feature feature) {
		return ServerTexts.translatable(receiver, feature.nameKey());
	}

	private static void fail(final ICommandSender sender, final String key, final Object... args) {
		sender.addChatMessage(colored(ServerTexts.translatable(sender, key, args), EnumChatFormatting.RED));
	}

	/**
	 * Tells the sender that a change succeeded and, as vanilla does, the other operators and the server's log. Vanilla's
	 * own method is not used because it sends the same translation to clients with and without the mod.
	 */
	private void announce(final ICommandSender sender, final String key, final Object... args) {
		sender.addChatMessage(ServerTexts.translatable(sender, key, args));
		if (!sender.sendCommandFeedback()) {
			return;
		}
		MinecraftServer server = MinecraftServer.getServer();
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			if (player != sender && server.getConfigurationManager().canSendCommands(player.getGameProfile())) {
				player.addChatMessage(adminMessage(sender, player, key, args));
			}
		}
		if (sender != server) {
			server.addChatMessage(adminMessage(sender, server, key, args));
		}
	}

	/** The grey "[Player: ...]" that vanilla shows operators for each other's commands. */
	private static IChatComponent adminMessage(final ICommandSender sender, final ICommandSender receiver, final String key,
			final Object... args) {
		IChatComponent message = ServerTexts.translatable(receiver, "chat.type.admin", sender.getName(),
				ServerTexts.translatable(receiver, key, args));
		message.getChatStyle().setItalic(true);
		return colored(message, EnumChatFormatting.GRAY);
	}

	private static IChatComponent colored(final IChatComponent message, final EnumChatFormatting color) {
		message.getChatStyle().setColor(color);
		return message;
	}
}
