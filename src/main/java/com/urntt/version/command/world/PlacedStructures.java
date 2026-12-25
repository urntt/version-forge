package com.urntt.version.command.world;

import com.urntt.version.command.Structure;
import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.MapGenNetherBridge;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureMineshaftStart;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.StructureStrongholdPieces;

/** Plans a structure of 1.8.9 for any chunk. */
final class PlacedStructures {
	private static final int CHUNK = 16;
	/** Most plans of strongholds have a portal, and vanilla goes on until one has. */
	private static final int MOST_PLANS = 1000;

	private PlacedStructures() {
	}

	static StructureStart plan(final Structure structure, final World world, final int chunkX, final int chunkZ) {
		Random random = world.rand;
		int x = chunkX * CHUNK;
		int z = chunkZ * CHUNK;
		switch (structure) {
		case VILLAGE:
			return new MapGenVillage.Start(world, random, chunkX, chunkZ, 0);
		case STRONGHOLD:
			StructureStart plan = new MapGenStronghold.Start(world, random, chunkX, chunkZ);
			for (int count = 1; count < MOST_PLANS && !hasPortal(plan); count++) {
				plan = new MapGenStronghold.Start(world, random, chunkX, chunkZ);
			}
			return plan;
		case MINESHAFT:
			return new StructureMineshaftStart(world, random, chunkX, chunkZ);
		case DESERT_PYRAMID:
			return new Single(chunkX, chunkZ, new ComponentScatteredFeaturePieces.DesertPyramid(random, x, z));
		case JUNGLE_PYRAMID:
			return new Single(chunkX, chunkZ, new ComponentScatteredFeaturePieces.JunglePyramid(random, x, z));
		case SWAMP_HUT:
			return new Single(chunkX, chunkZ, new ComponentScatteredFeaturePieces.SwampHut(random, x, z));
		case MONUMENT:
			return new StructureOceanMonument.StartMonument(world, random, chunkX, chunkZ);
		default:
			return new MapGenNetherBridge.Start(world, random, chunkX, chunkZ);
		}
	}

	private static boolean hasPortal(final StructureStart stronghold) {
		return !stronghold.getComponents().isEmpty()
				&& ((StructureStrongholdPieces.Stairs2) stronghold.getComponents().get(0)).strongholdPortalRoom != null;
	}

	/** A structure of one part. */
	private static final class Single extends StructureStart {
		private Single(final int chunkX, final int chunkZ, final StructureComponent part) {
			super(chunkX, chunkZ);
			this.components.add(part);
			this.updateBoundingBox();
		}
	}
}
