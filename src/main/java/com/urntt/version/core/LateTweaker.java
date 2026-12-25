package com.urntt.version.core;

import java.io.File;
import java.util.List;
import net.minecraft.launchwrapper.ITweaker;
import net.minecraft.launchwrapper.LaunchClassLoader;

/** Adds {@link BlockBoxTransformer} once Forge gives the game's fields and methods their runtime names, which it looks for. */
public final class LateTweaker implements ITweaker {
	@Override
	public void injectIntoClassLoader(final LaunchClassLoader classLoader) {
		classLoader.registerTransformer(BlockBoxTransformer.class.getName());
	}

	@Override
	public void acceptOptions(final List<String> arguments, final File gameFolder, final File assetsFolder, final String profile) {
	}

	/** Only the first tweaker of all is asked for it. */
	@Override
	public String getLaunchTarget() {
		return null;
	}

	@Override
	public String[] getLaunchArguments() {
		return new String[0];
	}
}
