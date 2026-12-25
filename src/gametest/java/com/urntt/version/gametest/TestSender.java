package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Somebody with a permission level at a place in a world who remembers what a command answers. */
final class TestSender implements ICommandSender {
	private final World world;
	private final BlockPos pos;
	private final int level;
	private final Entity entity;
	final List<IChatComponent> answers = new ArrayList<>();

	TestSender(final World world, final BlockPos pos, final int level) {
		this(world, pos, level, null);
	}

	/** One that commands also take for an entity. */
	TestSender(final World world, final BlockPos pos, final int level, final Entity entity) {
		this.world = world;
		this.pos = pos;
		this.level = level;
		this.entity = entity;
	}

	/** What the command returns, and then every message it answers with. */
	String use(final MinecraftServer server, final String command) {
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
		return this.entity == null ? this.pos : this.entity.getPosition();
	}

	@Override
	public Vec3 getPositionVector() {
		return this.entity == null ? new Vec3(this.pos) : this.entity.getPositionVector();
	}

	@Override
	public World getEntityWorld() {
		return this.world;
	}

	@Override
	public Entity getCommandSenderEntity() {
		return this.entity;
	}

	@Override
	public boolean sendCommandFeedback() {
		return false;
	}

	@Override
	public void setCommandStat(final CommandResultStats.Type type, final int amount) {
	}
}
