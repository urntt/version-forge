package com.urntt.version.command.entity;

import com.urntt.version.boat.Boats;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;

/** {@link Features#ENTITY_COMMANDS}: {@code /ride <entity> mount <vehicle>} and {@code /ride <entity> dismount}. */
public final class RideCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public RideCommand() {
		super(Features.ENTITY_COMMANDS, "ride", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector rider = Selector.readOne(reader);
		reader.nextPart();
		if (reader.choice("dismount", "mount").equals("dismount")) {
			reader.end();
			return dismount(source, rider.needOne(source));
		}
		reader.nextPart();
		Selector vehicle = Selector.readOne(reader);
		reader.end();
		return mount(source, rider.needOne(source), vehicle.needOne(source));
	}

	private static int mount(final CommandSource source, final Entity rider, final Entity vehicle) throws CommandException {
		if (rider.ridingEntity != null) {
			throw Replies.failure(source, "commands.version.ride.already_riding", rider.getDisplayName(), Boats.vehicle(rider).getDisplayName());
		}
		if (vehicle instanceof EntityPlayer) {
			throw Replies.failure(source, "commands.version.ride.mount.failure.cant_ride_players");
		}
		for (Entity below = vehicle; below != null; below = below.ridingEntity) {
			if (below == rider) {
				throw Replies.failure(source, "commands.version.ride.mount.failure.loop");
			}
		}
		if (rider.worldObj != vehicle.worldObj) {
			throw Replies.failure(source, "commands.version.ride.mount.failure.wrong_dimension");
		}
		if (vehicle instanceof EntityBoat && Boats.isNewer(vehicle.worldObj)) {
			Boats.enter(rider, (EntityBoat) vehicle);
		} else if (vehicle.riddenByEntity == null) {
			rider.mountEntity(vehicle);
		}
		if (rider.ridingEntity == null) {
			throw Replies.failure(source, "commands.version.ride.mount.failure.generic", rider.getDisplayName(), vehicle.getDisplayName());
		}
		Replies.announce(source, "commands.version.ride.mount.success", rider.getDisplayName(), vehicle.getDisplayName());
		return 1;
	}

	private static int dismount(final CommandSource source, final Entity rider) throws CommandException {
		Entity vehicle = Boats.vehicle(rider);
		if (vehicle == null) {
			throw Replies.failure(source, "commands.version.ride.not_riding", rider.getDisplayName());
		}
		rider.mountEntity(null);
		Replies.announce(source, "commands.version.ride.dismount.success", rider.getDisplayName(), vehicle.getDisplayName());
		return 1;
	}
}
