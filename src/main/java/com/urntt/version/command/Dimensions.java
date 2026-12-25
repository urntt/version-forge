package com.urntt.version.command;

import com.urntt.version.command.parse.CommandReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** The dimensions by the names that newer versions have, or by 1.8.9's numbers, such as for those of other mods. */
public final class Dimensions {
	private static final List<String> NAMES = Arrays.asList("the_nether", "overworld", "the_end");

	private Dimensions() {
	}

	public static WorldServer read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(Dimensions::names);
		for (WorldServer world : MinecraftServer.getServer().worldServers) {
			if (name(world).equals(name) || Integer.toString(world.provider.getDimensionId()).equals(name)) {
				return world;
			}
		}
		reader.goTo(start);
		throw reader.error("commands.version.parse.dimension", name);
	}

	private static List<String> names() {
		List<String> names = new ArrayList<>();
		for (WorldServer world : MinecraftServer.getServer().worldServers) {
			names.add(name(world));
		}
		return names;
	}

	public static String name(final World world) {
		int index = world.provider.getDimensionId() + 1;
		return index >= 0 && index < NAMES.size() ? NAMES.get(index) : Integer.toString(world.provider.getDimensionId());
	}

	/** The same place in another dimension; eight blocks of the overworld are one of the nether. */
	static Vec3 scale(final Vec3 position, final World from, final World to) {
		double scale = from.provider.getMovementFactor() / to.provider.getMovementFactor();
		return new Vec3(position.xCoord * scale, position.yCoord, position.zCoord * scale);
	}
}
