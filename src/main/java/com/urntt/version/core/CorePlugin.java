package com.urntt.version.core;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

/** Starts {@link BlockBoxTransformer} before the game loads its first block. The jar's manifest names this class. */
@IFMLLoadingPlugin.Name("version")
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.TransformerExclusions("com.urntt.version.core.")
@IFMLLoadingPlugin.SortingIndex(CorePlugin.AFTER_RENAMING)
public final class CorePlugin implements IFMLLoadingPlugin {
	/** Forge gives the game's fields and methods their runtime names at 1000. */
	static final int AFTER_RENAMING = 1001;

	@Override
	public String[] getASMTransformerClass() {
		return new String[] {BlockBoxTransformer.class.getName()};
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
	public void injectData(final Map<String, Object> data) {
	}

	@Override
	public String getAccessTransformerClass() {
		return null;
	}
}
