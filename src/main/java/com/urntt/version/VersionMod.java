package com.urntt.version;

import net.minecraftforge.fml.common.Mod;

/**
 * The mod's entry point. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build. The mixins in {@code mixins.version.json} are loaded by
 * Mixin's tweaker, which the jar's manifest names.
 */
@Mod(
		modid = VersionMod.MOD_ID,
		useMetadata = true,
		clientSideOnly = true,
		acceptedMinecraftVersions = "[1.8.9]",
		// Client-only: joining servers must not depend on whether they have this mod.
		acceptableRemoteVersions = "*")
public final class VersionMod {
	public static final String MOD_ID = "version";
}
