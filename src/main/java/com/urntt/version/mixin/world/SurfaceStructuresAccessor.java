package com.urntt.version.mixin.world;

import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.ChunkProviderSettings;
import net.minecraft.world.gen.structure.MapGenMineshaft;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The structures of a normal world. */
@Mixin(ChunkProviderGenerate.class)
public interface SurfaceStructuresAccessor {
	@Accessor("mapFeaturesEnabled")
	boolean version$hasStructures();

	@Accessor("settings")
	ChunkProviderSettings version$settings();

	@Accessor("villageGenerator")
	MapGenVillage version$villages();

	@Accessor("strongholdGenerator")
	MapGenStronghold version$strongholds();

	@Accessor("mineshaftGenerator")
	MapGenMineshaft version$mineshafts();

	@Accessor("scatteredFeatureGenerator")
	MapGenScatteredFeature version$temples();

	@Accessor("oceanMonumentGenerator")
	StructureOceanMonument version$monuments();
}
