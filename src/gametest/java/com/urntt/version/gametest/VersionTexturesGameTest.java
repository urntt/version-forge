package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Checks which textures the blocks and items of 1.8.9 have with the newer release's files and without them, on the
 * texture atlas too. Downloads the files from Mojang's servers if this computer lacks them.
 */
final class VersionTexturesGameTest implements ClientGameTest {
	private static final int DOWNLOAD_ATTEMPTS = 3;
	private static final int BLUE = 0xFF0000FF;
	private static final int CLOCK_FRAMES = 64;
	private static final int COMPASS_FRAMES = 32;
	private static final int MIN_ON_ATLAS = 400;
	private static final String PACK = "version-test-pack";

	@Override
	public void run(final ClientGameTestContext context) {
		Map<String, Integer> older = context.computeOnClient(client -> textures());
		check(older.size() > MIN_ON_ATLAS, "there should be hundreds of textures, not " + older.size());
		checkWithoutFiles(context, older);
		download(context);
		check(context.computeOnClient(client -> textures()).equals(older), "the files alone should not change a texture");

		checkSwitching(context);
		checkTextures(context, older);
		checkFrames(context);
		checkEggs(context, true);
		checkResourcePack(context);

		Settings.choose(context, Features.BLOCK_ITEM_TEXTURES, GameVersion.VANILLA);
		context.waitTick();
		check(context.computeOnClient(client -> textures()).equals(older), "all of 1.8.9's textures should be back");
		List<String> stale = context.computeOnClient(VersionTexturesGameTest::wrongOnAtlas);
		check(stale.isEmpty(), "these textures should be 1.8.9's again on the atlas: " + stale);
		checkEggs(context, false);
	}

	/** A player who has declined the download keeps 1.8.9's textures, and the game does not load them again and again. */
	private static void checkWithoutFiles(final ClientGameTestContext context, final Map<String, Integer> older) {
		if (context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty()) {
			return;
		}
		Settings.choose(context, Features.BLOCK_ITEM_TEXTURES, GameVersion.V26_4_1);
		context.waitTicks(2);
		if (context.computeOnClient(client -> NewerAssetsAccess.replacedTextures().stream().noneMatch(NewerAssetsAccess::isThere))) {
			check(!context.computeOnClient(client -> NewerAssetsAccess.areNewerTexturesActive()), "without files, there is nothing to load");
			check(context.computeOnClient(client -> textures()).equals(older), "without files, the textures should stay 1.8.9's");
		}
		Settings.choose(context, Features.BLOCK_ITEM_TEXTURES, GameVersion.VANILLA);
		context.waitTick();
	}

	private static void download(final ClientGameTestContext context) {
		for (int attempt = 1; !context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty(); attempt++) {
			check(attempt <= DOWNLOAD_ATTEMPTS, "the download should work, see the log for the reason");
			long start = System.nanoTime();
			context.runOnClient(client -> NewerAssetsAccess.startDownload());
			context.waitFor("the download", client -> NewerAssetsAccess.isDownloadOver());
			LOGGER.info("Downloading the newer textures and sounds took {} ms", (System.nanoTime() - start) / 1_000_000);
		}
	}

	/** Loading everything again takes a while, so it waits until the player has left the settings. */
	private static void checkSwitching(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(new GuiMainMenu()));
		Settings.choose(context, Features.BLOCK_ITEM_TEXTURES, GameVersion.V26_4_1);
		context.waitTicks(2);
		check(!context.computeOnClient(client -> NewerAssetsAccess.areNewerTexturesActive()), "nothing should change while the settings are open");
		long start = System.nanoTime();
		context.setScreen(GuiMainMenu::new);
		context.waitTick();
		LOGGER.info("Loading the newer textures took {} ms", (System.nanoTime() - start) / 1_000_000);
		check(context.computeOnClient(client -> NewerAssetsAccess.areNewerTexturesActive()), "the newer textures should be there now");
	}

	/** What the game reads for each name, and what it has put on its atlas. */
	private static void checkTextures(final ClientGameTestContext context, final Map<String, Integer> older) {
		Map<String, Integer> newer = context.computeOnClient(client -> textures());
		List<String> same = new ArrayList<>();
		for (Map.Entry<String, Integer> texture : newer.entrySet()) {
			if (texture.getValue().equals(older.get(texture.getKey()))) {
				same.add(texture.getKey());
			}
		}
		check(same.isEmpty(), "these textures should have changed: " + same);
		List<String> wrong = context.computeOnClient(client -> {
			List<String> names = new ArrayList<>();
			NewerAssetsAccess.replacements().forEach((name, file) -> {
				if (Arrays.hashCode(pixels(read(name))) != Arrays.hashCode(pixels(decode(file)))) {
					names.add(name);
				}
			});
			return names;
		});
		check(wrong.isEmpty(), "these textures should be the newer release's: " + wrong);
		List<String> stale = context.computeOnClient(VersionTexturesGameTest::wrongOnAtlas);
		check(stale.isEmpty(), "these textures should have changed on the atlas: " + stale);
		LOGGER.info("{} textures have changed", newer.size());
		String command = context.computeOnClient(client -> {
			TextureAtlasSprite sprite = sprite(client, "blocks/command_block");
			return sprite.getFrameCount() + " " + sprite.hasAnimationMetadata();
		});
		check(command.equals("4 true"), "command blocks should move in 4 pictures, not " + command);
		int water = context.computeOnClient(client -> sprite(client, "blocks/water_still").getFrameTextureData(0)[0][0]);
		check((water & 0xFF) > 2 * (water >> 16 & 0xFF), "water should be blue, not " + Integer.toHexString(water));
	}

	/** The pictures of clocks and compasses are single files in the newer release. */
	private static void checkFrames(final ClientGameTestContext context) {
		for (Map.Entry<String, Integer> item : new TreeMap<>(strips()).entrySet()) {
			String wrong = context.computeOnClient(client -> {
				TextureAtlasSprite sprite = sprite(client, "items/" + item.getKey());
				StringBuilder frames = new StringBuilder();
				for (int frame = 0; frame < sprite.getFrameCount(); frame++) {
					BufferedImage picture = decode(NewerAssetsAccess.texture(String.format("item/%s_%02d", item.getKey(), frame)));
					if (!sameColors(sprite.getFrameTextureData(frame)[0], pixels(picture))) {
						frames.append(frame).append(' ');
					}
				}
				return sprite.getFrameCount() + ": " + frames;
			});
			check(wrong.equals(item.getValue() + ": "), "the " + item.getKey() + " should have " + item.getValue()
					+ " pictures of the newer release, but these are wrong of " + wrong);
		}
	}

	private static Map<String, Integer> strips() {
		Map<String, Integer> strips = new TreeMap<>();
		strips.put("clock", CLOCK_FRAMES);
		strips.put("compass", COMPASS_FRAMES);
		return strips;
	}

	/** Every kind of egg has a picture of its own and no color over it; any other egg is as before. */
	private static void checkEggs(final ClientGameTestContext context, final boolean isNewer) {
		String wrong = context.computeOnClient(client -> {
			IBakedModel other = client.getRenderItem().getItemModelMesher().getItemModel(new ItemStack(Items.spawn_egg, 1, 0));
			StringBuilder eggs = new StringBuilder();
			for (Integer id : EntityList.entityEggs.keySet()) {
				IBakedModel model = client.getRenderItem().getItemModelMesher().getItemModel(new ItemStack(Items.spawn_egg, 1, id));
				String icon = model.getParticleTexture().getIconName();
				boolean isRight = isNewer ? icon.startsWith(VersionMod.MOD_ID + ":item/") && icon.endsWith("_spawn_egg") && isPlain(model)
						&& model.getItemCameraTransforms() == other.getItemCameraTransforms() : model == other;
				if (!isRight) {
					eggs.append(EntityList.getStringFromID(id)).append(' ').append(icon).append(' ');
				}
			}
			return eggs.append(other.getParticleTexture().getIconName()).toString();
		});
		check(wrong.equals("minecraft:items/spawn_egg"), "the eggs should have " + (isNewer ? "their mob's" : "1.8.9's") + " look, but not: " + wrong);
		if (isNewer) {
			String creeper = context.computeOnClient(client -> client.getRenderItem().getItemModelMesher()
					.getItemModel(new ItemStack(Items.spawn_egg, 1, EntityList.getIDFromString("Creeper"))).getParticleTexture().getIconName());
			check(creeper.equals("version:item/creeper_spawn_egg"), "a creeper's egg should look like one, not like " + creeper);
		}
	}

	private static boolean isPlain(final IBakedModel model) {
		for (BakedQuad quad : model.getGeneralQuads()) {
			if (quad.hasTintIndex()) {
				return false;
			}
		}
		return !model.getGeneralQuads().isEmpty();
	}

	/** What the player has chosen themselves goes over the newer textures. */
	private static void checkResourcePack(final ClientGameTestContext context) {
		File folder = context.computeOnClient(client -> new File(client.getResourcePackRepository().getDirResourcepacks(), PACK));
		writePack(folder.toPath());
		context.runOnClient(client -> {
			ResourcePackRepository packs = client.getResourcePackRepository();
			packs.updateRepositoryEntriesAll();
			for (ResourcePackRepository.Entry pack : packs.getRepositoryEntriesAll()) {
				if (pack.getResourcePackName().equals(PACK)) {
					packs.setRepositories(Collections.singletonList(pack));
				}
			}
			client.refreshResources();
		});
		String colors = context.computeOnClient(client -> Integer.toHexString(pixels(read("blocks/stone"))[0]) + " "
				+ Arrays.equals(pixels(read("blocks/planks_oak")), pixels(decode(NewerAssetsAccess.texture("block/oak_planks")))));
		context.runOnClient(client -> {
			client.getResourcePackRepository().setRepositories(Collections.emptyList());
			client.refreshResources();
		});
		check(colors.equals("ff0000ff true"), "the resource pack should decide about stone, and the newer release about planks, not " + colors);
	}

	private static void writePack(final Path folder) {
		Path blocks = folder.resolve("assets/minecraft/textures/blocks");
		BufferedImage stone = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		stone.setRGB(0, 0, BLUE);
		try {
			Files.createDirectories(blocks);
			Files.write(folder.resolve("pack.mcmeta"), "{\"pack\": {\"pack_format\": 1, \"description\": \"test\"}}".getBytes(StandardCharsets.UTF_8));
			ImageIO.write(stone, "png", blocks.resolve("stone.png").toFile());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Every texture that the newer release may replace, with a number for what the game reads for it. */
	private static Map<String, Integer> textures() {
		Map<String, Integer> textures = new TreeMap<>();
		for (String name : NewerAssetsAccess.replacedTextures()) {
			textures.put(name, Arrays.hashCode(pixels(read(name))));
		}
		return textures;
	}

	/** Which of the textures that do not move look different on the atlas than in their file. */
	private static List<String> wrongOnAtlas(final Minecraft client) {
		TextureMap map = client.getTextureMapBlocks();
		client.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
		int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
		IntBuffer atlas = BufferUtils.createIntBuffer(width * height);
		GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, atlas);
		List<String> wrong = new ArrayList<>();
		int seen = 0;
		for (String name : NewerAssetsAccess.replacedTextures()) {
			TextureAtlasSprite sprite = map.getTextureExtry("minecraft:" + name);
			if (sprite == null || sprite.hasAnimationMetadata()) {
				continue;
			}
			seen++;
			int[] drawn = new int[sprite.getIconWidth() * sprite.getIconHeight()];
			for (int pixel = 0; pixel < drawn.length; pixel++) {
				int x = sprite.getOriginX() + pixel % sprite.getIconWidth();
				int y = sprite.getOriginY() + pixel / sprite.getIconWidth();
				drawn[pixel] = atlas.get(y * width + x);
			}
			if (!sameColors(drawn, pixels(read(name)))) {
				wrong.add(name);
			}
		}
		check(seen > MIN_ON_ATLAS, "there should be hundreds of textures on the atlas, not " + seen);
		return wrong;
	}

	/** Whether two pictures look the same: the color of transparent pixels does not count. */
	private static boolean sameColors(final int[] first, final int[] second) {
		if (first.length != second.length) {
			return false;
		}
		for (int pixel = 0; pixel < first.length; pixel++) {
			if (first[pixel] != second[pixel] && (first[pixel] >>> 24 != 0 || second[pixel] >>> 24 != 0)) {
				return false;
			}
		}
		return true;
	}

	private static TextureAtlasSprite sprite(final Minecraft client, final String name) {
		return client.getTextureMapBlocks().getAtlasSprite("minecraft:" + name);
	}

	/** What the game reads for the texture {@code name}. */
	private static BufferedImage read(final String name) {
		try {
			IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("textures/" + name + ".png"));
			return ImageIO.read(resource.getInputStream());
		} catch (IOException e) {
			throw new UncheckedIOException(name, e);
		}
	}

	private static BufferedImage decode(final byte[] file) {
		try {
			return ImageIO.read(new ByteArrayInputStream(file));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static int[] pixels(final BufferedImage picture) {
		return picture.getRGB(0, 0, picture.getWidth(), picture.getHeight(), null, 0, picture.getWidth());
	}
}
