package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

/**
 * Dropped items as the newer game and 1.7.10 draw them, for {@link Features#DROPPED_ITEMS} and
 * {@link Features#FLAT_DROPPED_ITEMS}.
 *
 * <p>Both bob and spin like 1.8.9's, but at other heights, and place the copies that stand for a stack another way.
 */
public final class DroppedItems {
	private static final float FLAT_SIZE = 0.5F;
	private static final float SOLID_SIZE = 0.25F;

	/** How high above the ground the middle of an item is at its lowest; 1.7.10 let both kinds touch the ground. */
	private static final float VANILLA_MIDDLE = 0.25F;
	private static final float OLDER_FLAT_MIDDLE = 0.25F;
	private static final float OLDER_SOLID_MIDDLE = 0.125F;
	/** How high the newer game keeps the lowest edge of an item. */
	private static final float NEWER_GAP = 0.0625F;

	/** What 1.7.10 started the random places of the copies from; the newer game uses the item instead. */
	private static final long OLDER_SEED = 187L;
	private static final float SPREAD = 0.15F;
	private static final float NEWER_FLAT_SPREAD = 0.075F;
	private static final float OLDER_SPREAD = 0.2F;
	/** Up to this deep, the newer game puts the copies of an item one behind the other, at this many times its depth. */
	private static final float FLAT_DEPTH = 0.0625F;
	private static final float NEWER_SPACING = 1.5F;
	/** The distance between 1.7.10's flat copies, and where the middle of the first one of a single item was. */
	private static final float OLDER_SPACING = 0.0421875F;
	private static final float OLDER_SHIFT = OLDER_SPACING / 2.0F - 0.015625F;

	/** The counts above which a stack shows one more copy. */
	private static final int[] LIMITS = {1, 16, 32, 48};
	private static final int[] OLDER_FLAT_LIMITS = {1, 15, 31};
	private static final int[] OLDER_LIMITS = {1, 5, 20, 40};

	private static final int VERTEX_SIZE = 7;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int OPAQUE = 0xFF000000;
	private static final float SIDE_OF_SPRITE = 8.5F / 16.0F;
	private static final int ALPHA_FUNCTION = GL11.GL_GREATER;
	private static final float LEAST_ALPHA = 0.1F;

	private DroppedItems() {
	}

	/**
	 * Draws a dropped item unless it looks as in vanilla.
	 *
	 * @return whether it did
	 */
	public static boolean draw(final RenderEntityItem renderer, final RenderItem items, final EntityItem entity, final double x,
			final double y, final double z, final float partialTicks) {
		ItemStack stack = entity.getEntityItem();
		GameVersion version = VersionRules.client(Features.DROPPED_ITEMS);
		boolean facing = VersionRules.client(Features.FLAT_DROPPED_ITEMS) == GameVersion.V1_7_10;
		if (stack == null || stack.getItem() == null || version == GameVersion.VANILLA && !facing) {
			return false;
		}
		IBakedModel model = items.getItemModelMesher().getItemModel(stack);
		facing &= !model.isGui3d();
		if (version == GameVersion.VANILLA && !facing || bringsTransform(model)) {
			return false;
		}
		Layout layout = Layout.of(version, facing, stack, model);
		TextureManager textures = Minecraft.getMinecraft().getTextureManager();
		textures.bindTexture(TextureMap.locationBlocksTexture);
		ITextureObject atlas = textures.getTexture(TextureMap.locationBlocksTexture);
		atlas.setBlurMipmap(false, false);
		GlStateManager.enableRescaleNormal();
		GlStateManager.alphaFunc(ALPHA_FUNCTION, LEAST_ALPHA);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.pushMatrix();
		float age = entity.getAge() + partialTicks;
		float bob = renderer.shouldBob() ? MathHelper.sin(age / 10.0F + entity.hoverStart) * 0.1F + 0.1F : 0.0F;
		GlStateManager.translate((float) x, (float) y + bob + layout.middle, (float) z);
		if (!facing) {
			GlStateManager.rotate((float) Math.toDegrees(age / 20.0F + entity.hoverStart), 0.0F, 1.0F, 0.0F);
		}
		for (Vec3 place : renderer.shouldSpreadItems() ? layout.copies : layout.copies.subList(0, 1)) {
			GlStateManager.pushMatrix();
			GlStateManager.translate((float) place.xCoord, (float) place.yCoord, (float) place.zCoord);
			if (facing) {
				GlStateManager.rotate(180.0F - renderer.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
				drawSprite(stack, model);
			} else {
				float scale = model.isGui3d() ? SOLID_SIZE / FLAT_SIZE : 1.0F;
				GlStateManager.scale(scale, scale, scale);
				items.renderItem(stack, model);
			}
			GlStateManager.popMatrix();
		}
		GlStateManager.popMatrix();
		GlStateManager.disableRescaleNormal();
		GlStateManager.disableBlend();
		textures.bindTexture(TextureMap.locationBlocksTexture);
		atlas.restoreLastBlurMipmap();
		return true;
	}

	/** Whether a resource pack or a mod places the item on the ground in a way of its own. Vanilla's models do not. */
	private static boolean bringsTransform(final IBakedModel model) {
		return !ModelPlace.of(model, TransformType.GROUND).is(new Pose().matrix());
	}

	/** Draws the front of a flat item without depth, lit from above whichever way it faces, as 1.7.10 did with fast graphics. */
	private static void drawSprite(final ItemStack stack, final IBakedModel model) {
		GlStateManager.scale(FLAT_SIZE, FLAT_SIZE, FLAT_SIZE);
		GlStateManager.translate(-0.5F, -0.5F, -SIDE_OF_SPRITE);
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
		for (BakedQuad quad : model.getGeneralQuads()) {
			if (quad.getFace() == EnumFacing.SOUTH) {
				buffer.addVertexData(quad.getVertexData());
				buffer.putColor4(quad.hasTintIndex() ? stack.getItem().getColorFromItemStack(stack, quad.getTintIndex()) | OPAQUE : WHITE);
				buffer.putNormal(0.0F, 1.0F, 0.0F);
			}
		}
		tessellator.draw();
	}

	/** Where the copies of a stack are drawn. */
	static final class Layout {
		final float middle;
		/** The places of the copies' middles from that of the whole. */
		final List<Vec3> copies = new ArrayList<>();

		private Layout(final float middle) {
			this.middle = middle;
		}

		static Layout of(final GameVersion version, final boolean facing, final ItemStack stack, final IBakedModel model) {
			boolean solid = model.isGui3d();
			float size = solid ? SOLID_SIZE : FLAT_SIZE;
			Bounds bounds = Bounds.of(model);
			boolean older = version == GameVersion.V1_7_10;
			float middle = version == GameVersion.VANILLA ? VANILLA_MIDDLE
					: !older ? NEWER_GAP + (0.5F - bounds.lowest) * size : solid ? OLDER_SOLID_MIDDLE : OLDER_FLAT_MIDDLE;
			Layout layout = new Layout(middle);
			Random random = new Random(version == GameVersion.V26_4_1 ? Item.getIdFromItem(stack.getItem()) + stack.getItemDamage() : OLDER_SEED);
			if (facing) {
				layout.scatter(copies(stack, OLDER_LIMITS), random, SPREAD);
			} else if (older && solid) {
				layout.scatter(copies(stack, OLDER_LIMITS), random, OLDER_SPREAD);
			} else if (older) {
				layout.lineUp(copies(stack, OLDER_FLAT_LIMITS), OLDER_SPACING, OLDER_SHIFT, random, 0.0F);
			} else if (bounds.depth * size > FLAT_DEPTH) {
				layout.scatter(copies(stack, LIMITS), random, SPREAD);
			} else {
				layout.lineUp(copies(stack, LIMITS), bounds.depth * size * NEWER_SPACING, 0.0F, random, NEWER_FLAT_SPREAD);
			}
			return layout;
		}

		/** One copy, and one more for each of {@code limits} that the count is above. */
		private static int copies(final ItemStack stack, final int... limits) {
			return 1 + (int) Arrays.stream(limits).filter(limit -> stack.stackSize > limit).count();
		}

		/** The first copy is in the middle, the others up to {@code spread} away along each axis. */
		private void scatter(final int count, final Random random, final float spread) {
			for (int i = 0; i < count; i++) {
				this.copies.add(i == 0 ? new Vec3(0.0, 0.0, 0.0)
						: new Vec3(offset(random, spread), offset(random, spread), offset(random, spread)));
			}
		}

		/** The copies are one behind the other, all but the first shifted by up to {@code spread}. */
		private void lineUp(final int count, final float spacing, final float shift, final Random random, final float spread) {
			for (int i = 0; i < count; i++) {
				double ahead = (i - (count - 1) / 2.0F) * spacing + shift;
				this.copies.add(i == 0 ? new Vec3(0.0, 0.0, ahead) : new Vec3(offset(random, spread), offset(random, spread), ahead));
			}
		}

		private static double offset(final Random random, final float spread) {
			return (random.nextFloat() * 2.0F - 1.0F) * spread;
		}
	}

	/** The lowest point of a model and how deep it is, in blocks. */
	private static final class Bounds {
		private float lowest = Float.MAX_VALUE;
		private float front = Float.MAX_VALUE;
		private float back = -Float.MAX_VALUE;
		private float depth;

		static Bounds of(final IBakedModel model) {
			Bounds bounds = new Bounds();
			if (!model.isBuiltInRenderer()) {
				for (EnumFacing side : EnumFacing.values()) {
					bounds.add(model.getFaceQuads(side));
				}
				bounds.add(model.getGeneralQuads());
			}
			if (bounds.front > bounds.back) {
				// Chests, skulls, and banners have no quads; the game draws them in the space of a whole block.
				bounds.lowest = 0.0F;
				bounds.front = 0.0F;
				bounds.back = 1.0F;
			}
			bounds.depth = bounds.back - bounds.front;
			return bounds;
		}

		private void add(final List<BakedQuad> quads) {
			for (BakedQuad quad : quads) {
				int[] data = quad.getVertexData();
				for (int i = 0; i + VERTEX_SIZE <= data.length; i += VERTEX_SIZE) {
					float z = Float.intBitsToFloat(data[i + 2]);
					this.lowest = Math.min(this.lowest, Float.intBitsToFloat(data[i + 1]));
					this.front = Math.min(this.front, z);
					this.back = Math.max(this.back, z);
				}
			}
		}
	}
}
