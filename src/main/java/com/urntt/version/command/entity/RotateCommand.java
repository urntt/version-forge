package com.urntt.version.command.entity;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** {@link Features#ENTITY_COMMANDS}: {@code /rotate <entity> <yaw> <pitch>} and {@code /rotate <entity> facing}. */
public final class RotateCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final float STEEPEST = 90.0F;

	public RotateCommand() {
		super(Features.ENTITY_COMMANDS, "rotate", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector selector = Selector.readOne(reader);
		reader.nextPart();
		if (!reader.isNext("facing")) {
			reader.suggest("facing", "~");
			Coordinates.Rotation rotation = Coordinates.Rotation.read(reader);
			reader.end();
			Entity entity = selector.needOne(source);
			return turn(source, entity, rotation.yaw(source), rotation.pitch(source));
		}
		reader.nextPart();
		if (!reader.isNext("entity")) {
			reader.suggest("entity", "~", "^");
			Coordinates target = Coordinates.read(reader);
			reader.end();
			return face(source, selector.needOne(source), target.at(source));
		}
		reader.nextPart();
		Selector other = Selector.readOne(reader);
		boolean isAtEyes = reader.hasNextPart() && reader.choice("eyes", "feet").equals("eyes");
		reader.end();
		Entity target = other.needOne(source);
		return face(source, selector.needOne(source), target.getPositionVector().addVector(0.0, isAtEyes ? target.getEyeHeight() : 0.0, 0.0));
	}

	private static int face(final CommandSource source, final Entity entity, final Vec3 target) {
		CommandSource turned = source.withEntity(entity).withPosition(entity.getPositionVector()).facing(target);
		return turn(source, entity, turned.yaw(), turned.pitch());
	}

	private static int turn(final CommandSource source, final Entity entity, final float yaw, final float pitch) {
		float newYaw = MathHelper.wrapAngleTo180_float(yaw);
		float newPitch = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(pitch), -STEEPEST, STEEPEST);
		if (entity instanceof EntityPlayerMP) {
			((EntityPlayerMP) entity).playerNetServerHandler.setPlayerLocation(entity.posX, entity.posY, entity.posZ, newYaw, newPitch);
		} else {
			entity.setLocationAndAngles(entity.posX, entity.posY, entity.posZ, newYaw, newPitch);
		}
		entity.setRotationYawHead(newYaw);
		Replies.announce(source, "commands.version.rotate.success", entity.getDisplayName());
		return 1;
	}
}
