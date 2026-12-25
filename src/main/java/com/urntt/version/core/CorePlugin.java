package com.urntt.version.core;

import java.util.List;
import java.util.Map;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

/**
 * Starts {@link LateTweaker} before the game loads its first block. The jar's manifest names this class.
 *
 * <p>A sorting index would not be enough: Mixin, which the manifest names too, starts this plugin with itself, long before
 * the plugins that Forge sorts.
 */
@IFMLLoadingPlugin.Name("version")
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.TransformerExclusions("com.urntt.version.core.")
public final class CorePlugin implements IFMLLoadingPlugin {
	/** Where the launcher keeps the tweakers that come after those it is starting. */
	private static final String NEXT_TWEAKERS = "TweakClasses";

	@Override
	@SuppressWarnings("unchecked")
	public void injectData(final Map<String, Object> data) {
		((List<String>) Launch.blackboard.get(NEXT_TWEAKERS)).add(LateTweaker.class.getName());
	}

	@Override
	public String[] getASMTransformerClass() {
		return null;
	}

	@Override
	public String getModContainerClass() {
		return null;
	}

	@Override
	public String getSetupClass() {
		return null;
	}

	@Override
	public String getAccessTransformerClass() {
		return null;
	}
}
