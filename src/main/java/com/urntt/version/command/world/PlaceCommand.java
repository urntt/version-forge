package com.urntt.version.command.world;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Structure;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.feature.Features;
import com.urntt.version.world.WorldHeights;
import java.util.Optional;
import net.minecraft.command.CommandException;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;

/** {@link Features#WORLD_COMMANDS}: {@code /place feature|structure <name> [<place>]} for those that 1.8.9 itself makes. */
public final class PlaceCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final int CHUNK = 15;

	public PlaceCommand() {
		super(Features.WORLD_COMMANDS, "place", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		boolean isFeature = reader.choice("feature", "structure").equals("feature");
		reader.nextPart();
		int start = reader.place();
		String name = reader.name(isFeature ? PlacedFeatures::names : Structure::ids);
		PlacedFeatures.Feature feature = isFeature ? PlacedFeatures.find(name) : null;
		Optional<Structure> structure = isFeature ? Optional.empty() : Structure.byId(name);
		if (feature == null && !structure.isPresent()) {
			reader.goTo(start);
			throw reader.error(isFeature ? "commands.version.place.feature.invalid" : "commands.version.place.structure.invalid", name);
		}
		Coordinates place = reader.hasNextPart() ? Coordinates.read(reader) : null;
		reader.end();
		BlockPos pos = place == null ? source.getPosition() : place.loadedAt(source);
		if (isFeature) {
			placeFeature(source, feature, pos);
			Replies.announce(source, "commands.version.place.feature.success", name, pos.getX(), pos.getY(), pos.getZ());
		} else {
			placeStructure(source, structure.get(), pos);
			Replies.announce(source, "commands.version.place.structure.success", name, pos.getX(), pos.getY(), pos.getZ());
		}
		return 1;
	}

	private static void placeFeature(final CommandSource source, final PlacedFeatures.Feature feature, final BlockPos pos)
			throws CommandException {
		World world = source.getEntityWorld();
		checkLoaded(source, (pos.getX() >> 4) - 1, (pos.getZ() >> 4) - 1, (pos.getX() >> 4) + 1, (pos.getZ() >> 4) + 1);
		if (!feature.place(world, world.rand, pos)) {
			throw Replies.failure(source, "commands.version.place.feature.failed");
		}
	}

	private static void placeStructure(final CommandSource source, final Structure structure, final BlockPos pos) throws CommandException {
		World world = source.getEntityWorld();
		StructureStart plan = PlacedStructures.plan(structure, world, pos.getX() >> 4, pos.getZ() >> 4);
		if (plan.getComponents().isEmpty()) {
			throw Replies.failure(source, "commands.version.place.structure.failed");
		}
		StructureBoundingBox box = plan.getBoundingBox();
		checkLoaded(source, box.minX >> 4, box.minZ >> 4, box.maxX >> 4, box.maxZ >> 4);
		for (int x = box.minX >> 4; x <= box.maxX >> 4; x++) {
			for (int z = box.minZ >> 4; z <= box.maxZ >> 4; z++) {
				plan.generateStructure(world, world.rand,
						new StructureBoundingBox(x << 4, WorldHeights.bottom(world), z << 4, (x << 4) + CHUNK, WorldHeights.top(world) - 1, (z << 4) + CHUNK));
			}
		}
	}

	private static void checkLoaded(final CommandSource source, final int minX, final int minZ, final int maxX, final int maxZ)
			throws CommandException {
		if (!source.getEntityWorld().isAreaLoaded(new BlockPos(minX << 4, 0, minZ << 4), new BlockPos((maxX << 4) + CHUNK, 0, (maxZ << 4) + CHUNK))) {
			throw Replies.failure(source, "commands.version.not_loaded");
		}
	}
}
