package com.urntt.version.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * As whom, where, and facing which way a newer command runs, which {@code /execute} changes one by one. Its messages go to
 * whoever gave the command, whose permissions it also has.
 */
public final class CommandSource implements ICommandSender {
	private static final float HALF_TURN = 180.0F;
	private static final float QUARTER_TURN = 90.0F;

	private final ICommandSender origin;
	private final Entity entity;
	private final World world;
	private final Vec3 position;
	private final float yaw;
	private final float pitch;
	private final boolean isAtEyes;
	private final Loudness loudness;
	private final List<ResultListener> listeners;
	private final CommandResult result = new CommandResult();

	private CommandSource(final ICommandSender origin, final Entity entity, final World world, final Vec3 position, final float yaw,
			final float pitch, final boolean isAtEyes, final Loudness loudness, final List<ResultListener> listeners) {
		this.origin = origin;
		this.entity = entity;
		this.world = world;
		this.position = position;
		this.yaw = yaw;
		this.pitch = pitch;
		this.isAtEyes = isAtEyes;
		this.loudness = loudness;
		this.listeners = listeners;
	}

	public static CommandSource of(final ICommandSender sender) {
		if (sender instanceof CommandSource) {
			return (CommandSource) sender;
		}
		Entity entity = sender.getCommandSenderEntity();
		Vec3 position = sender.getPositionVector();
		return new CommandSource(sender, entity, sender.getEntityWorld(), position == null ? new Vec3(0.0, 0.0, 0.0) : position,
				entity == null ? 0.0F : entity.rotationYaw, entity == null ? 0.0F : entity.rotationPitch, false, Loudness.EVERYTHING,
				Collections.emptyList());
	}

	/** Who gave the command that {@code sender} runs. */
	public static ICommandSender origin(final ICommandSender sender) {
		return sender instanceof CommandSource ? ((CommandSource) sender).origin : sender;
	}

	public CommandSource withEntity(final Entity newEntity) {
		return new CommandSource(this.origin, newEntity, this.world, this.position, this.yaw, this.pitch, this.isAtEyes, this.loudness,
				this.listeners);
	}

	public CommandSource withPosition(final Vec3 newPosition) {
		return new CommandSource(this.origin, this.entity, this.world, newPosition, this.yaw, this.pitch, this.isAtEyes, this.loudness,
				this.listeners);
	}

	public CommandSource withWorld(final World newWorld) {
		return new CommandSource(this.origin, this.entity, newWorld, this.position, this.yaw, this.pitch, this.isAtEyes, this.loudness,
				this.listeners);
	}

	public CommandSource withRotation(final float newYaw, final float newPitch) {
		return new CommandSource(this.origin, this.entity, this.world, this.position, newYaw, newPitch, this.isAtEyes, this.loudness,
				this.listeners);
	}

	public CommandSource withAnchor(final boolean isNowAtEyes) {
		return new CommandSource(this.origin, this.entity, this.world, this.position, this.yaw, this.pitch, isNowAtEyes, this.loudness,
				this.listeners);
	}

	private CommandSource with(final Loudness newLoudness) {
		return new CommandSource(this.origin, this.entity, this.world, this.position, this.yaw, this.pitch, this.isAtEyes, newLoudness,
				this.listeners);
	}

	/** The same without any messages, as a function runs its commands. */
	public CommandSource silently() {
		return this.with(Loudness.NOTHING);
	}

	/** The same without messages about failures, for one of several runs of a command. */
	public CommandSource asOneOfMany() {
		return this.loudness == Loudness.EVERYTHING ? this.with(Loudness.SUCCESSES) : this;
	}

	private CommandSource with(final List<ResultListener> newListeners) {
		return new CommandSource(this.origin, this.entity, this.world, this.position, this.yaw, this.pitch, this.isAtEyes, this.loudness,
				newListeners);
	}

	/** The same with one more who wants to know what comes of the command. */
	public CommandSource withListener(final ResultListener listener) {
		List<ResultListener> all = new ArrayList<>(this.listeners);
		all.add(listener);
		return this.with(all);
	}

	/** The same for another command, which has told nothing of itself yet. */
	public CommandSource afresh() {
		return this.with(this.listeners);
	}

	/** The same without anyone who wants to know. */
	public CommandSource withoutListeners() {
		return this.with(Collections.emptyList());
	}

	public CommandSource facing(final Vec3 target) {
		Vec3 from = this.anchor();
		double x = target.xCoord - from.xCoord;
		double y = target.yCoord - from.yCoord;
		double z = target.zCoord - from.zCoord;
		return this.withRotation(
				MathHelper.wrapAngleTo180_float((float) (MathHelper.atan2(z, x) * HALF_TURN / (float) Math.PI) - QUARTER_TURN),
				MathHelper.wrapAngleTo180_float((float) -(MathHelper.atan2(y, Math.sqrt(x * x + z * z)) * HALF_TURN / (float) Math.PI)));
	}

	/** Where coordinates like {@code ^ ^ ^1} start. */
	public Vec3 anchor() {
		return this.isAtEyes && this.entity != null ? this.position.addVector(0.0, this.entity.getEyeHeight(), 0.0) : this.position;
	}

	public float yaw() {
		return this.yaw;
	}

	public float pitch() {
		return this.pitch;
	}

	public boolean isSilent() {
		return this.loudness == Loudness.NOTHING;
	}

	/** What the command that runs has told of itself so far. */
	public CommandResult result() {
		return this.result;
	}

	/** Tells everyone who wants to know. */
	public void finish(final boolean isSuccess, final int value) {
		this.listeners.forEach(listener -> listener.onResult(isSuccess, value));
	}

	@Override
	public String getName() {
		return this.entity == null ? this.origin.getName() : this.entity.getName();
	}

	@Override
	public IChatComponent getDisplayName() {
		return this.entity == null ? this.origin.getDisplayName() : this.entity.getDisplayName();
	}

	@Override
	public void addChatMessage(final IChatComponent component) {
		boolean isFailure = component.getChatStyle().getColor() == EnumChatFormatting.RED;
		if (this.loudness == Loudness.EVERYTHING || this.loudness == Loudness.SUCCESSES && !isFailure) {
			this.origin.addChatMessage(component);
		}
	}

	@Override
	public boolean canCommandSenderUseCommand(final int permissionLevel, final String commandName) {
		return this.origin.canCommandSenderUseCommand(permissionLevel, commandName);
	}

	@Override
	public BlockPos getPosition() {
		return new BlockPos(this.position);
	}

	@Override
	public Vec3 getPositionVector() {
		return this.position;
	}

	@Override
	public World getEntityWorld() {
		return this.world;
	}

	/** Commands only run on the server. */
	public WorldServer world() {
		return (WorldServer) this.world;
	}

	@Override
	public Entity getCommandSenderEntity() {
		return this.entity;
	}

	/** Whether other operators are told. */
	@Override
	public boolean sendCommandFeedback() {
		return !this.isSilent() && this.origin.sendCommandFeedback();
	}

	@Override
	public void setCommandStat(final CommandResultStats.Type type, final int amount) {
		this.result.set(type, amount);
		// 1.8.9's /stats of whoever the command runs as.
		(this.entity == null ? this.origin : this.entity).setCommandStat(type, amount);
	}

	/** The player it runs as, or null. */
	public EntityPlayer player() {
		return this.entity instanceof EntityPlayer ? (EntityPlayer) this.entity : null;
	}

	/** The player it runs as, for commands that need one. */
	public EntityPlayerMP needPlayer() throws CommandException {
		if (!(this.entity instanceof EntityPlayerMP)) {
			throw Replies.failure(this, "commands.version.needs_player");
		}
		return (EntityPlayerMP) this.entity;
	}

	/** The entity it runs as, for commands that need one. */
	public Entity needEntity() throws CommandException {
		if (this.entity == null) {
			throw Replies.failure(this, "commands.version.needs_entity");
		}
		return this.entity;
	}

	/** Which messages reach whoever gave the command. */
	private enum Loudness {
		EVERYTHING, SUCCESSES, NOTHING
	}

	/** Someone who wants to know what comes of a command, for {@code /execute store}. */
	public interface ResultListener {
		void onResult(boolean isSuccess, int value);
	}
}
