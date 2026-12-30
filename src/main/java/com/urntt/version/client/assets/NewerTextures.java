package com.urntt.version.client.assets;

import com.google.common.base.Optional;
import com.urntt.version.VersionMod;
import com.urntt.version.data.EntityNames;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ItemLayerModel;
import net.minecraftforge.client.model.TRSRTransformation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Shows the blocks and items, the mobs, and the screens of 1.8.9 with the newer release's textures while the player wants
 * that. The game has to load its resources again for it, so a change only shows once the player has left the screen with
 * the settings.
 */
public final class NewerTextures {
	private static final String VANILLA_SCREENS = "net.minecraft.";
	private static final ModelResourceLocation VANILLA_EGG = new ModelResourceLocation("spawn_egg", "inventory");
	/** Leaves the colors of the texture alone, where eggs otherwise get those of their mob. */
	private static final int NO_TINT = -1;

	private final Minecraft minecraft;
	private final NewerAssets assets;
	private final NewerTexturePack pack;
	private final Predicate<Feature> isWanted;
	/** The newer game's texture for each kind of mob, by the number in the item. */
	private final Map<Integer, TextureAtlasSprite> eggSprites = new HashMap<>();
	private final Map<Integer, IBakedModel> eggs = new HashMap<>();

	NewerTextures(final Minecraft minecraft, final NewerAssets assets, final IResourcePack vanilla, final Predicate<Feature> isWanted) {
		this.minecraft = minecraft;
		this.assets = assets;
		this.pack = new NewerTexturePack(assets, vanilla);
		this.isWanted = isWanted;
	}

	IResourcePack pack() {
		return this.pack;
	}

	private Set<Feature> due() {
		return this.pack.available().stream().filter(this.isWanted).collect(Collectors.toSet());
	}

	/** Called whenever the game is about to load its resources, for whatever reason. */
	public void beforeReload() {
		this.pack.show(this.due());
	}

	/** Whether the newer textures of {@code feature} are in use. */
	public boolean isActive(final Feature feature) {
		return this.pack.shown().contains(feature);
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END && canReload(this.minecraft.currentScreen) && !this.due().equals(this.pack.shown())) {
			this.minecraft.refreshResources();
		}
	}

	/** Not in the settings, where the player may still change their mind, nor in other mods' screens, which may be OneConfig's. */
	private static boolean canReload(final GuiScreen screen) {
		return screen == null || screen.getClass().getName().startsWith(VANILLA_SCREENS);
	}

	@SubscribeEvent
	public void onTextures(final TextureStitchEvent.Pre event) {
		if (event.map != this.minecraft.getTextureMapBlocks()) {
			return;
		}
		this.eggSprites.clear();
		if (!this.isActive(Features.BLOCK_ITEM_TEXTURES)) {
			return;
		}
		for (Integer id : EntityList.entityEggs.keySet()) {
			String name = EntityList.getStringFromID(id);
			NewerFile file = name == null ? null : this.assets.files().texture(eggTexture(name));
			if (file != null && this.assets.has(file)) {
				this.eggSprites.put(id, event.map.registerSprite(new ResourceLocation(VersionMod.MOD_ID, eggTexture(name))));
			}
		}
	}

	/** The newer release has a texture for each kind of egg. */
	private static String eggTexture(final String entity) {
		return "item/" + EntityNames.newer(entity) + "_spawn_egg";
	}

	@SubscribeEvent
	public void onModels(final ModelBakeEvent event) {
		this.eggs.clear();
		IBakedModel vanilla = event.modelRegistry.getObject(VANILLA_EGG);
		if (vanilla == null) {
			return;
		}
		List<List<BakedQuad>> noFaces = new ArrayList<>(Collections.nCopies(EnumFacing.values().length, Collections.<BakedQuad>emptyList()));
		this.eggSprites.forEach((id, sprite) -> this.eggs.put(id, new SimpleBakedModel(
				ItemLayerModel.instance.getQuadsForSprite(NO_TINT, sprite, DefaultVertexFormats.ITEM, Optional.<TRSRTransformation>absent()),
				noFaces, vanilla.isAmbientOcclusion(), vanilla.isGui3d(), sprite, vanilla.getItemCameraTransforms())));
	}

	/** What {@code stack} looks like, or {@code null} if vanilla knows it. */
	public IBakedModel model(final ItemStack stack) {
		return stack.getItem() == Items.spawn_egg ? this.eggs.get(stack.getMetadata()) : null;
	}
}
