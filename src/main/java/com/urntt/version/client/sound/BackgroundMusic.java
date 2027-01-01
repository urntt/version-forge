package com.urntt.version.client.sound;

import com.urntt.version.data.BiomeNames;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiWinGame;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldProviderEnd;
import net.minecraft.world.WorldProviderHell;

/** The kinds of background music that 26.4.1 has where 1.8.9's worlds have them, too. */
final class BackgroundMusic {
	private static final int TEN_MINUTES = 12000;
	private static final int TWENTY_MINUTES = 24000;
	private static final String GAME_IN_OLDER = "music.game";

	private static final BackgroundMusic MENU = new BackgroundMusic("music.menu", "music.menu", 20, 600, true);
	private static final BackgroundMusic GAME = game("music.game");
	private static final BackgroundMusic CREATIVE = new BackgroundMusic("music.creative", "music.game.creative", TEN_MINUTES, TWENTY_MINUTES, false);
	private static final BackgroundMusic CREDITS = new BackgroundMusic("music.credits", "music.game.end.credits", 0, 0, true);
	private static final BackgroundMusic DRAGON = new BackgroundMusic("music.dragon", "music.game.end.dragon", 0, 0, true);
	private static final BackgroundMusic END = new BackgroundMusic("music.end", "music.game.end", 6000, TWENTY_MINUTES, true);
	private static final BackgroundMusic NETHER = new BackgroundMusic("music.nether.nether_wastes", "music.game.nether", TEN_MINUTES, TWENTY_MINUTES, false);
	private static final BackgroundMusic UNDER_WATER = game("music.under_water");

	/** The biomes with music of their own, by the names that {@link BiomeNames} has for them. */
	private static final Map<String, BackgroundMusic> BIOMES = new HashMap<>();

	static {
		biomes("music.overworld.badlands", "badlands", "wooded_badlands", "badlands_plateau", "eroded_badlands", "modified_wooded_badlands_plateau",
				"modified_badlands_plateau");
		biomes("music.overworld.desert", "desert", "desert_hills", "desert_lakes");
		biomes("music.overworld.flower_forest", "flower_forest");
		biomes("music.overworld.forest", "forest", "wooded_hills", "birch_forest", "birch_forest_hills", "old_growth_birch_forest",
				"tall_birch_hills", "dark_forest", "dark_forest_hills");
		biomes("music.overworld.jungle", "jungle", "jungle_hills", "modified_jungle");
		biomes("music.overworld.old_growth_taiga", "old_growth_pine_taiga", "giant_tree_taiga_hills", "old_growth_spruce_taiga",
				"giant_spruce_taiga_hills");
		biomes("music.overworld.sparse_jungle", "sparse_jungle", "modified_jungle_edge");
		biomes("music.overworld.swamp", "swamp", "swamp_hills");
		BIOMES.put("nether_wastes", NETHER);
	}

	private final String event;
	private final ResourceLocation older;
	private final int shortestDelay;
	private final int longestDelay;
	private final boolean replaces;

	/**
	 * @param older the event of 1.8.9 that is closest to {@code event}
	 * @param replaces whether it ends other music when its turn comes, instead of waiting for the end of it
	 */
	private BackgroundMusic(final String event, final String older, final int shortestDelay, final int longestDelay, final boolean replaces) {
		this.event = event;
		this.older = new ResourceLocation(older);
		this.shortestDelay = shortestDelay;
		this.longestDelay = longestDelay;
		this.replaces = replaces;
	}

	private static BackgroundMusic game(final String event) {
		return new BackgroundMusic(event, GAME_IN_OLDER, TEN_MINUTES, TWENTY_MINUTES, false);
	}

	private static void biomes(final String event, final String... names) {
		BackgroundMusic music = game(event);
		for (String name : names) {
			BIOMES.put(name, music);
		}
	}

	/** The music for where the player is and what they do. */
	static BackgroundMusic current(final Minecraft minecraft) {
		if (minecraft.currentScreen instanceof GuiWinGame) {
			return CREDITS;
		}
		EntityPlayerSP player = minecraft.thePlayer;
		if (player == null) {
			return MENU;
		}
		if (player.worldObj.provider instanceof WorldProviderEnd) {
			return BossStatus.bossName != null && BossStatus.statusBarTime > 0 ? DRAGON : END;
		}
		String biome = BiomeNames.of(player.worldObj.getBiomeGenForCoords(new BlockPos(player.getPositionEyes(1.0F))));
		BackgroundMusic ofBiome = player.worldObj.provider instanceof WorldProviderHell ? NETHER : BIOMES.get(biome);
		if (ofBiome != null) {
			return ofBiome;
		}
		if ((biome.endsWith("ocean") || biome.endsWith("river")) && player.isInsideOfMaterial(Material.water)) {
			return UNDER_WATER;
		}
		return player.capabilities.isCreativeMode && player.capabilities.allowFlying ? CREATIVE : GAME;
	}

	/** The newer release's name for it. */
	String event() {
		return this.event;
	}

	ResourceLocation older() {
		return this.older;
	}

	/** The shortest break before the next song of this kind, in ticks. */
	int shortestDelay() {
		return this.shortestDelay;
	}

	int longestDelay() {
		return this.longestDelay;
	}

	boolean replaces() {
		return this.replaces;
	}
}
