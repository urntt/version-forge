package com.urntt.version.command;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

/** A command that newer versions have. The game knows it only while its feature follows 26.4.1. */
public abstract class NewerCommand extends CommandBase {
	private final Feature feature;
	private final String name;
	private final int permissionLevel;

	protected NewerCommand(final Feature feature, final String name, final int permissionLevel) {
		this.feature = feature;
		this.name = name;
		this.permissionLevel = permissionLevel;
	}

	/** Whether the server has the command. */
	public boolean exists() {
		return VersionRules.server(this.feature) == GameVersion.V26_4_1;
	}

	@Override
	public final String getCommandName() {
		return this.name;
	}

	@Override
	public final String getCommandUsage(final ICommandSender sender) {
		return "commands.version." + this.name + ".usage";
	}

	@Override
	public final int getRequiredPermissionLevel() {
		return this.permissionLevel;
	}

	/** Vanilla also asks this for what it suggests and for {@code /help}. */
	@Override
	public final boolean canCommandSenderUseCommand(final ICommandSender sender) {
		return this.exists() && super.canCommandSenderUseCommand(sender);
	}
}
