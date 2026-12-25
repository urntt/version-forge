package com.urntt.version.command;

import com.urntt.version.mixin.world.FlatStructuresAccessor;
import com.urntt.version.mixin.world.MapGenAccessor;
import com.urntt.version.mixin.world.NetherStructuresAccessor;
import com.urntt.version.mixin.world.StructureAccessor;
import com.urntt.version.mixin.world.SurfaceStructuresAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.ChunkProviderHell;
import net.minecraft.world.gen.ChunkProviderSettings;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;

/**
 * The structures of 1.8.9 with 26.4.1's names. Where they are follows from the seed, so the generators know it before a
 * chunk exists.
 */
public enum Structure {
	VILLAGE("Village"),
	STRONGHOLD("Stronghold"),
	MINESHAFT("Mineshaft"),
	DESERT_PYRAMID("Temple", ComponentScatteredFeaturePieces.DesertPyramid.class),
	JUNGLE_PYRAMID("Temple", ComponentScatteredFeaturePieces.JunglePyramid.class),
	SWAMP_HUT("Temple", ComponentScatteredFeaturePieces.SwampHut.class),
	MONUMENT("Monument"),
	FORTRESS("Fortress");

	/** In chunks. 26.4.1 looks through 100 regions in each direction, whose sizes differ. */
	private static final int MAX_DISTANCE = 2048;
	private static final int CHUNK_SIZE = 16;

	/** What the generator calls itself. */
	private final String generator;
	/** The generator of small temples makes several kinds. */
	private final Class<? extends StructureComponent> part;

	Structure(final String generator) {
		this(generator, StructureComponent.class);
	}

	Structure(final String generator, final Class<? extends StructureComponent> part) {
		this.generator = generator;
		this.part = part;
	}

	private String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Structure> byId(final String id) {
		return Arrays.stream(values()).filter(structure -> structure.id().equals(id)).findFirst();
	}

	public static List<String> ids() {
		return Arrays.stream(values()).map(Structure::id).collect(Collectors.toList());
	}

	/** The corner of the chunk in which the nearest one starts, as in 26.4.1. */
	Optional<BlockPos> findNearest(final WorldServer world, final BlockPos from) {
		for (MapGenStructure structures : generators(world)) {
			if (structures.getStructureName().equals(this.generator)) {
				((MapGenAccessor) structures).version$setWorld(world);
				return Optional.ofNullable(this == STRONGHOLD
						? nearestStronghold((StructureAccessor) structures, from) : this.search(structures, world, from));
			}
		}
		return Optional.empty();
	}

	/** Whether {@code pos} is inside one of its parts, in a world that has been there. */
	public boolean contains(final WorldServer world, final BlockPos pos) {
		for (MapGenStructure structures : generators(world)) {
			if (structures.getStructureName().equals(this.generator)) {
				((MapGenAccessor) structures).version$setWorld(world);
				((StructureAccessor) structures).version$load(world);
				StructureStart start = ((StructureAccessor) structures).version$startWithPartAt(pos);
				return start != null && this.part.isInstance(start.getComponents().get(0));
			}
		}
		return false;
	}

	/** Those that the dimension makes. */
	private static List<MapGenStructure> generators(final WorldServer world) {
		IChunkProvider chunks = world.theChunkProviderServer.serverChunkGenerator;
		if (chunks instanceof ChunkProviderFlat) {
			return ((FlatStructuresAccessor) chunks).version$structures();
		}
		if (chunks instanceof ChunkProviderHell) {
			NetherStructuresAccessor structures = (NetherStructuresAccessor) chunks;
			return structures.version$hasStructures() ? Collections.singletonList(structures.version$fortresses()) : Collections.emptyList();
		}
		List<MapGenStructure> generators = new ArrayList<>();
		if (chunks instanceof ChunkProviderGenerate && ((SurfaceStructuresAccessor) chunks).version$hasStructures()) {
			SurfaceStructuresAccessor structures = (SurfaceStructuresAccessor) chunks;
			ChunkProviderSettings settings = structures.version$settings();
			addIf(settings.useVillages, structures.version$villages(), generators);
			addIf(settings.useStrongholds, structures.version$strongholds(), generators);
			addIf(settings.useMineShafts, structures.version$mineshafts(), generators);
			addIf(settings.useTemples, structures.version$temples(), generators);
			addIf(settings.useMonuments, structures.version$monuments(), generators);
		}
		return generators;
	}

	private static void addIf(final boolean isUsed, final MapGenStructure structures, final List<MapGenStructure> generators) {
		if (isUsed) {
			generators.add(structures);
		}
	}

	/** There are only a few, whose places the generator works out when it is first asked about any chunk. */
	private static BlockPos nearestStronghold(final StructureAccessor strongholds, final BlockPos from) {
		strongholds.version$isPlace(0, 0);
		BlockPos nearest = null;
		for (BlockPos pos : strongholds.version$places()) {
			BlockPos corner = corner(pos.getX() >> 4, pos.getZ() >> 4);
			if (nearest == null || distanceSquared(corner, from) < distanceSquared(nearest, from)) {
				nearest = corner;
			}
		}
		return nearest;
	}

	/** Asks the generator about every chunk, farther and farther away. */
	private BlockPos search(final MapGenStructure structures, final World world, final BlockPos from) {
		Random random = ((MapGenAccessor) structures).version$random();
		random.setSeed(world.getSeed());
		long factorX = random.nextLong();
		long factorZ = random.nextLong();
		int startX = from.getX() >> 4;
		int startZ = from.getZ() >> 4;
		BlockPos nearest = null;
		for (int distance = 0; distance <= MAX_DISTANCE; distance++) {
			if (nearest != null && Math.pow((distance - 1) * CHUNK_SIZE, 2.0) > distanceSquared(nearest, from)) {
				break;
			}
			for (int x = -distance; x <= distance; x++) {
				// All of the first and last row, and the ends of the others.
				int step = Math.abs(x) == distance ? 1 : Math.max(2 * distance, 1);
				for (int z = -distance; z <= distance; z += step) {
					BlockPos corner = corner(startX + x, startZ + z);
					if ((nearest == null || distanceSquared(corner, from) < distanceSquared(nearest, from))
							&& this.isAt(structures, world.getSeed(), startX + x, startZ + z, factorX, factorZ)) {
						nearest = corner;
					}
				}
			}
		}
		return nearest;
	}

	/** Does what the generator does for a chunk ({@code MapGenBase.generate}), without making anything. */
	private boolean isAt(final MapGenStructure structures, final long seed, final int x, final int z, final long factorX,
			final long factorZ) {
		Random random = ((MapGenAccessor) structures).version$random();
		random.setSeed(x * factorX ^ z * factorZ ^ seed);
		random.nextInt();
		if (!((StructureAccessor) structures).version$isPlace(x, z)) {
			return false;
		}
		StructureStart start = ((StructureAccessor) structures).version$start(x, z);
		return start.isSizeableStructure() && !start.getComponents().isEmpty() && this.part.isInstance(start.getComponents().get(0));
	}

	private static BlockPos corner(final int chunkX, final int chunkZ) {
		return new BlockPos(chunkX * CHUNK_SIZE, 0, chunkZ * CHUNK_SIZE);
	}

	/** Without the height. */
	private static double distanceSquared(final BlockPos a, final BlockPos b) {
		double x = a.getX() - b.getX();
		double z = a.getZ() - b.getZ();
		return x * x + z * z;
	}
}
