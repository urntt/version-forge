package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.VersionMod;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnItems.DrawnItem;
import com.urntt.version.gametest.DrawnVertices.Batch;
import com.urntt.version.gametest.DrawnVertices.Vertex;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntityPickupFX;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/** Checks how items look that shimmer, lie on the ground, or fly, and the fishing line and the color of hurt mobs. */
final class VersionItemLooksGameTest implements ClientGameTest {
	private static final double PRECISION = 5.0E-4;
	private static final float SCALE = 0.0625F;
	/** Forge makes flat items a thousandth of a block thicker than the newer game. */
	private static final double COPY_PRECISION = 2.0E-3;
	private static final float CAMERA_YAW = 25.0F;
	private static final float CAMERA_PITCH = 35.0F;
	private static final long SIDEWAYS_PERIOD = 27_500L;
	private static final long UPWARDS_PERIOD = 7_500L;
	private static final ResourceLocation OLDER_GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
	private static final ResourceLocation NEWER_ITEM_GLINT = new ResourceLocation(VersionMod.MOD_ID, "textures/misc/enchanted_glint_item.png");
	private static final ResourceLocation NEWER_ARMOR_GLINT =
			new ResourceLocation(VersionMod.MOD_ID, "textures/misc/enchanted_glint_armor.png");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkItemGlint(context);
		checkArmorGlint(context);
		checkHurtTint(context);
		checkFishingLine(context);
		checkPickup(context);
		checkThrown(context);
		checkFireballs(context);
		checkDropped(context);
		checkFlatDropped(context);
		takeScreenshots(context);
		context.leaveWorld();
	}

	private static void checkItemGlint(final ClientGameTestContext context) {
		int[] purple = {97, 48, 155};
		int[] bright = {128, 64, 204};
		int[] gray = {191, 191, 191};
		ItemStack sword = enchanted(new ItemStack(Items.diamond_sword));
		ItemStack stone = enchanted(new ItemStack(Blocks.stone));
		for (boolean inScreen : new boolean[] {false, true}) {
			List<Layer> vanilla = glint(context, sword, inScreen);
			check(vanilla.size() == 2 && vanilla.get(0).texture == texture(context, OLDER_GLINT), "1.8.9's glint should have two layers");

			Settings.choose(context, Features.GLINT, GameVersion.V26_4_1);
			long before = context.computeOnClient(client -> Minecraft.getSystemTime());
			Layer newer = only(glint(context, sword, inScreen));
			long after = context.computeOnClient(client -> Minecraft.getSystemTime());
			newer.check("a sword in 26.4.1", texture(context, NEWER_ITEM_GLINT), 768, 1, gray, turned(0.125, 10.0), turned(0.25, 100.0));
			check(newer.filter == GL11.GL_LINEAR, "the newer glint should be blurred");
			check(isBetween(-newer.start.xCoord, before, after, SIDEWAYS_PERIOD) && isBetween(newer.start.yCoord, before, after, UPWARDS_PERIOD),
					"the newer glint should have moved by its time, but was at " + newer.start);
			only(glint(context, stone, inScreen)).check("a block in 26.4.1", texture(context, NEWER_ITEM_GLINT), 768, 1, gray,
					turned(0.0625, 10.0), turned(0.0625, 100.0));

			checkGlintOptions(context, sword, inScreen);

			Settings.choose(context, Features.GLINT, GameVersion.V1_7_10);
			List<Layer> older = glint(context, sword, inScreen);
			check(older.size() == 2, "1.7.10's glint should have two layers, not " + older.size());
			if (inScreen) {
				older.get(0).check("a sword in 1.7.10's screens", texture(context, OLDER_GLINT), 772, 1, bright, new Vec3(0.0625, 0.0, 0.0),
						new Vec3(0.25, 0.0625, 0.0));
				older.get(1).check("a sword in 1.7.10's screens", texture(context, OLDER_GLINT), 772, 1, bright, new Vec3(0.0625, 0.0, 0.0),
						new Vec3(-0.0625, 0.0625, 0.0));
			} else {
				older.get(0).check("a sword in 1.7.10", texture(context, OLDER_GLINT), 768, 1, purple, turned(0.125, 130.0), turned(0.125, 40.0));
				older.get(1).check("a sword in 1.7.10", texture(context, OLDER_GLINT), 768, 1, purple, turned(0.125, 190.0), turned(0.125, 100.0));
			}
			Settings.choose(context, Features.GLINT, GameVersion.VANILLA);
		}
	}

	/** The newer game's options for how fast and how strong its glint is. */
	private static void checkGlintOptions(final ClientGameTestContext context, final ItemStack sword, final boolean inScreen) {
		Settings.configure(context, config -> {
			config.setOption(NewerOption.GLINT_SPEED, 100);
			config.setOption(NewerOption.GLINT_STRENGTH, 40);
		});
		long before = context.computeOnClient(client -> Minecraft.getSystemTime());
		Layer fast = only(glint(context, sword, inScreen));
		long after = context.computeOnClient(client -> Minecraft.getSystemTime());
		int[] weak = {102, 102, 102};
		fast.check("a sword with a weak glint", texture(context, NEWER_ITEM_GLINT), 768, 1, weak, turned(0.125, 10.0), turned(0.25, 100.0));
		// The periods are those of the default, which is half as fast.
		check(isBetween(-fast.start.xCoord, 2 * before, 2 * after, SIDEWAYS_PERIOD)
				&& isBetween(fast.start.yCoord, 2 * before, 2 * after, UPWARDS_PERIOD),
				"a glint of twice the speed should have moved twice as far, but was at " + fast.start);
		Settings.configure(context, config -> {
			config.setOption(NewerOption.GLINT_SPEED, NewerOption.GLINT_SPEED.defaultValue());
			config.setOption(NewerOption.GLINT_STRENGTH, NewerOption.GLINT_STRENGTH.defaultValue());
		});
	}

	private static ItemStack enchanted(final ItemStack stack) {
		stack.addEnchantment(Enchantment.unbreaking, 1);
		return stack;
	}

	private static Vec3 turned(final double length, final double degrees) {
		return new Vec3(length * Math.cos(Math.toRadians(degrees)), length * Math.sin(Math.toRadians(degrees)), 0.0);
	}

	private static boolean isBetween(final double part, final long before, final long after, final long period) {
		double early = part * period - before % period;
		return Math.floorMod(Math.round(early), period) <= after - before + 5 || Math.abs(early) <= 5;
	}

	private static int texture(final ClientGameTestContext context, final ResourceLocation location) {
		return context.computeOnClient(client -> client.getTextureManager().getTexture(location).getGlTextureId());
	}

	/** What is drawn over {@code stack} after itself. */
	private static List<Layer> glint(final ClientGameTestContext context, final ItemStack stack, final boolean inScreen) {
		return context.computeOnClient(client -> {
			TextureAtlasSprite sprite = client.getRenderItem().getItemModelMesher().getItemModel(stack).getParticleTexture();
			List<Batch> batches = DrawnVertices.batches(() -> ModelView.of(() -> {
				if (inScreen) {
					client.getRenderItem().renderItemIntoGUI(stack, 0, 0);
				} else {
					client.getRenderItem().renderItem(stack, TransformType.NONE);
				}
			}));
			check(batches.size() > 1, "an enchanted item should have a glint");
			return batches.subList(1, batches.size()).stream().map(batch -> new Layer(batch, sprite)).collect(Collectors.toList());
		});
	}

	private static <T> T only(final List<T> elements) {
		check(elements.size() == 1, "there should be one element, not " + elements.size());
		return elements.get(0);
	}

	/** The newer game draws its glint over armor once, 1.8.9 and 1.7.10 theirs twice. */
	private static void checkArmorGlint(final ClientGameTestContext context) {
		for (GameVersion version : GameVersion.values()) {
			Settings.choose(context, Features.GLINT, version);
			List<GlState> states = context.computeOnClient(client -> {
				List<GlState> drawn = new ArrayList<>();
				ModelBase model = new ModelBase() {
					@Override
					public void render(final Entity entity, final float limbSwing, final float limbSwingAmount, final float age, final float yaw,
							final float pitch, final float scale) {
						drawn.add(new GlState());
					}
				};
				Class<?> number = float.class;
				Method draw = Internals.method(LayerArmorBase.class, "renderGlint", EntityLivingBase.class, ModelBase.class, number, number, number,
						number, number, number, number);
				Internals.call(draw, new LayerBipedArmor(renderer(client)), client.thePlayer, model, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE);
				return drawn;
			});
			boolean newer = version == GameVersion.V26_4_1;
			LOGGER.info("In {}, armor has {} layers of glint with the color {}", version.id(), states.size(), states.get(0).color);
			check(states.size() == (newer ? 1 : 2), "in " + version.id() + ", armor had " + states.size() + " layers of glint");
			if (newer) {
				GlState state = states.get(0);
				Vec3 start = ModelView.transform(state.movement, 0.0, 0.0, 0.0);
				Vec3 across = ModelView.transform(state.movement, 1.0, 0.0, 0.0).subtract(start);
				check(state.texture == texture(context, NEWER_ARMOR_GLINT), "the newer glint of armor should have its texture");
				check(state.source == 768 && state.destination == 1 && state.depth == GL11.GL_EQUAL, "the newer glint should be added to armor");
				check(across.distanceTo(turned(0.16, 10.0)) < PRECISION, "the newer glint of armor should be scaled and turned, but was " + across);
				check(Math.abs(state.color[0] - 0.75) < PRECISION && Math.abs(state.color[2] - 0.75) < PRECISION, "it should be 0.75 strong");
			}
		}
		Settings.choose(context, Features.GLINT, GameVersion.VANILLA);
	}

	private static RenderPlayer renderer(final Minecraft client) {
		Render<?> renderer = client.getRenderManager().getEntityRenderObject(client.thePlayer);
		return (RenderPlayer) renderer;
	}

	private static void checkHurtTint(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.V1_7_10, GameVersion.V1_8_9}) {
			Settings.choose(context, Features.HURT_TINT, version);
			float red = context.computeOnClient(client -> {
				EntityCow cow = new EntityCow(client.theWorld);
				cow.hurtTime = 5;
				Class<?> owner = RendererLivingEntity.class;
				Render<EntityCow> renderer = client.getRenderManager().getEntityRenderObject(cow);
				Internals.call(Internals.method(owner, "setBrightness", EntityLivingBase.class, float.class, boolean.class), renderer, cow, 1.0F, true);
				Internals.call(Internals.method(owner, "unsetBrightness"), renderer);
				return ((FloatBuffer) Internals.get(renderer, owner, "brightnessBuffer")).get(3);
			});
			float expected = version == GameVersion.V1_7_10 ? 0.4F : 0.3F;
			LOGGER.info("In {}, a hurt cow is {} red", version.id(), red);
			// The buffer is filled again with the usual colors by the second call, which leaves the alpha of the first one.
			check(Math.abs(red - expected) < PRECISION, "in " + version.id() + ", a hurt cow should be " + expected + " red, but was " + red);
		}
		Settings.choose(context, Features.HURT_TINT, GameVersion.VANILLA);
	}

	/** Where a fishing line starts, seen from the eyes of a player who looks to the south. */
	private static void checkFishingLine(final ClientGameTestContext context) {
		Vec3 newer = context.computeOnClient(client -> {
			double ahead = 0.05 * 960.0 / client.gameSettings.fovSetting;
			double half = Math.tan(Math.toRadians(client.gameSettings.fovSetting / 2.0)) * ahead;
			return new Vec3(-0.525 * half * client.displayWidth / client.displayHeight, -0.1 * half, ahead);
		});
		checkFishingLine(context, false, false, new Vec3(-0.5, 0.03, 0.8), new Vec3(-0.36, 0.03, 0.35), newer);
		checkFishingLine(context, true, false, new Vec3(-0.35, -0.45, 0.85), new Vec3(-0.35, -0.45, 0.8), new Vec3(-0.35, -0.45, 0.8));
		checkFishingLine(context, true, true, new Vec3(-0.35, -0.45, 0.85), new Vec3(-0.35, -0.6375, 0.8), new Vec3(-0.35, -0.6375, 0.8));
	}

	private static void checkFishingLine(final ClientGameTestContext context, final boolean outside, final boolean sneaking,
			final Vec3... starts) {
		for (GameVersion version : GameVersion.values()) {
			Settings.choose(context, Features.ROD_LINE, version);
			for (int yaw = 0; yaw <= 90; yaw += 90) {
				float turn = yaw;
				Vec3 start = context.computeOnClient(client -> lineStart(client, outside, sneaking, turn));
				Vec3 expected = starts[version.ordinal()].rotateYaw((float) Math.toRadians(-turn));
				LOGGER.info("In {}, the fishing line starts at {} from the eyes (outside: {}, sneaking: {}, yaw: {})", version.id(), start, outside,
						sneaking, yaw);
				check(start.distanceTo(expected) < 2.0E-3, "in " + version.id() + ", the fishing line should start at " + expected
						+ " from the eyes, but was at " + start);
			}
		}
		Settings.choose(context, Features.ROD_LINE, GameVersion.VANILLA);
	}

	private static Vec3 lineStart(final Minecraft client, final boolean outside, final boolean sneaking, final float yaw) {
		EntityPlayerSP player = client.thePlayer;
		int view = client.gameSettings.thirdPersonView;
		client.gameSettings.thirdPersonView = outside ? 1 : 0;
		player.movementInput.sneak = sneaking;
		player.rotationPitch = 0.0F;
		player.prevRotationPitch = 0.0F;
		player.rotationYaw = yaw;
		player.prevRotationYaw = yaw;
		player.renderYawOffset = yaw;
		player.prevRenderYawOffset = yaw;
		player.swingProgress = 0.0F;
		player.prevSwingProgress = 0.0F;
		EntityFishHook hook = new EntityFishHook(client.theWorld, player);
		hook.setPosition(player.posX + 1.0, player.posY + 2.0, player.posZ + 3.0);
		hook.prevPosX = hook.posX;
		hook.prevPosY = hook.posY;
		hook.prevPosZ = hook.posZ;
		List<Vertex> drawn = DrawnVertices.of(() -> client.getRenderManager().getEntityRenderObject(hook).doRender(hook, 0.0, 0.0, 0.0, 0.0F, 1.0F));
		double eyes = player.getEyeHeight();
		player.fishEntity = null;
		player.movementInput.sneak = false;
		client.gameSettings.thirdPersonView = view;
		Vertex last = drawn.get(drawn.size() - 1);
		return new Vec3(1.0 + last.x, 2.0 + last.y - eyes, 3.0 + last.z);
	}

	/** How high above the feet of who picks it up an item ends. */
	private static void checkPickup(final ClientGameTestContext context) {
		checkPickup(context, "the player", client -> client.thePlayer, 1.12, 0.5, 0.81);
		checkPickup(context, "another player", client -> new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, 1L), "Other")),
				-0.5, 0.5, 0.81);
		checkPickup(context, "a cow", client -> new EntityCow(client.theWorld), -0.5, 0.5, new EntityCow(null).getEyeHeight() / 2.0);
	}

	private static void checkPickup(final ClientGameTestContext context, final String description, final Function<Minecraft, Entity> collector,
			final double... heights) {
		for (GameVersion version : GameVersion.values()) {
			Settings.choose(context, Features.PICKUP_ANIM, version);
			double height = context.computeOnClient(client -> {
				Entity entity = collector.apply(client);
				entity.lastTickPosY = entity.posY;
				EntityItem item = new EntityItem(client.theWorld, 0.0, 0.0, 0.0, new ItemStack(Items.apple));
				EntityPickupFX particle = new EntityPickupFX(client.theWorld, item, entity, 0.5F);
				int duration = (Integer) Internals.get(particle, EntityPickupFX.class, "maxAge");
				DrawnMob.of(() -> particle.renderParticle(null, entity, duration, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
				return DrawnMob.position().yCoord + EntityFX.interpPosY - entity.posY;
			});
			double expected = heights[version.ordinal()];
			LOGGER.info("In {}, an item picked up by {} ends {} above their feet", version.id(), description, height);
			check(Math.abs(height - expected) < PRECISION, "in " + version.id() + ", an item picked up by " + description + " should end "
					+ expected + " above their feet, but was " + height);
		}
		Settings.choose(context, Features.PICKUP_ANIM, GameVersion.VANILLA);
	}

	private static void checkThrown(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.THROWN_ITEMS, version);
			double difference = context.computeOnClient(client -> {
				Matrix4f drawn = only(drawFacing(client, new EntitySnowball(client.theWorld))).place;
				Matrix4f expected = version == GameVersion.VANILLA ? ModelView.of(() -> {
					GlStateManager.translate(1.0F, 2.0F, 3.0F);
					GlStateManager.scale(0.5F, 0.5F, 0.5F);
					GlStateManager.rotate(-CAMERA_YAW, 0.0F, 1.0F, 0.0F);
					GlStateManager.rotate(CAMERA_PITCH, 1.0F, 0.0F, 0.0F);
				}) : newerSprite(1.0F);
				return ModelView.difference(drawn, expected);
			});
			LOGGER.info("In {}, a snowball is {} from what is expected", version.id(), difference);
			check(difference < PRECISION, "in " + version.id() + ", a snowball is drawn at the wrong place, by " + difference);
		}
		Settings.choose(context, Features.THROWN_ITEMS, GameVersion.VANILLA);
	}

	/** The newer game's steps: to the position, facing the camera, at {@code size}, and by the item's own transform. */
	private static Matrix4f newerSprite(final float size) {
		return ModelView.of(() -> {
			GlStateManager.translate(1.0F, 2.0F, 3.0F);
			GlStateManager.rotate(180.0F - CAMERA_YAW, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-CAMERA_PITCH, 1.0F, 0.0F, 0.0F);
			GlStateManager.scale(size, size, size);
			GlStateManager.translate(0.0F, 0.125F, 0.0F);
			GlStateManager.scale(0.5F, 0.5F, 0.5F);
		});
	}

	private static void checkFireballs(final ClientGameTestContext context) {
		Settings.choose(context, Features.FIREBALLS, GameVersion.V26_4_1);
		checkFireball(context, "a ghast", client -> new EntityLargeFireball(client.theWorld), 3.0F);
		checkFireball(context, "a blaze", client -> new EntitySmallFireball(client.theWorld), 0.75F);
		Settings.choose(context, Features.FIREBALLS, GameVersion.VANILLA);
		check(context.computeOnClient(client -> drawFacing(client, new EntityLargeFireball(client.theWorld)).isEmpty()),
				"1.8.9's fireballs should not be items");
	}

	private static void checkFireball(final ClientGameTestContext context, final String description, final Function<Minecraft, Entity> fireball,
			final float size) {
		double difference = context.computeOnClient(client -> {
			DrawnItem item = only(drawFacing(client, fireball.apply(client)));
			check(item.stack.getItem() == Items.fire_charge, "a fireball should look like a fire charge");
			return ModelView.difference(item.place, newerSprite(size));
		});
		LOGGER.info("In 26.4.1, the fireball of {} is {} from what is expected", description, difference);
		check(difference < PRECISION, "the fireball of " + description + " is drawn at the wrong place, by " + difference);
	}

	/** Draws {@code entity} at 1, 2, 3 for a camera that is turned. */
	private static List<DrawnItem> drawFacing(final Minecraft client, final Entity entity) {
		RenderManager manager = client.getRenderManager();
		float yaw = manager.playerViewY;
		float pitch = manager.playerViewX;
		manager.playerViewY = CAMERA_YAW;
		manager.playerViewX = CAMERA_PITCH;
		try {
			return DrawnItems.of(() -> manager.getEntityRenderObject(entity).doRender(entity, 1.0, 2.0, 3.0, 0.0F, 1.0F));
		} finally {
			manager.playerViewY = yaw;
			manager.playerViewX = pitch;
		}
	}

	private static void checkDropped(final ClientGameTestContext context) {
		// The item bobs between 0 and 0.2; it is 0.1 up at the start.
		checkDropped(context, GameVersion.V1_8_9, Items.apple, 0.35, 0.5F, new int[] {1, 2, 2, 2, 3, 3, 4, 4, 5});
		checkDropped(context, GameVersion.V1_8_9, Item.getItemFromBlock(Blocks.stone), 0.35, 0.25F, new int[] {1, 2, 2, 2, 3, 3, 4, 4, 5});
		checkDropped(context, GameVersion.V1_7_10, Items.apple, 0.35, 0.5F, new int[] {1, 2, 2, 3, 3, 4, 4, 4, 4});
		checkDropped(context, GameVersion.V1_7_10, Item.getItemFromBlock(Blocks.stone), 0.225, 0.25F, new int[] {1, 2, 3, 3, 3, 4, 4, 5, 5});
		checkDropped(context, GameVersion.V26_4_1, Items.apple, 0.4125, 0.5F, new int[] {1, 2, 2, 2, 3, 3, 4, 4, 5});
		checkDropped(context, GameVersion.V26_4_1, Item.getItemFromBlock(Blocks.stone), 0.2875, 0.25F, new int[] {1, 2, 2, 2, 3, 3, 4, 4, 5});
		// A carpet is a 16th of a block high, and its lowest edge is at the bottom of its model's space.
		checkDropped(context, GameVersion.V26_4_1, Item.getItemFromBlock(Blocks.carpet), 0.2875, 0.25F, new int[] {1, 2, 2, 2, 3, 3, 4, 4, 5});
	}

	private static void checkDropped(final ClientGameTestContext context, final GameVersion version, final Item item, final double height,
			final float size, final int[] copies) {
		int[] counts = {1, 2, 6, 16, 17, 32, 33, 48, 49};
		Settings.choose(context, Features.DROPPED_ITEMS, version);
		int[] drawn = new int[counts.length];
		for (int i = 0; i < counts.length; i++) {
			int count = counts[i];
			List<DrawnItem> items = context.computeOnClient(client -> DrawnItems.of(() -> draw(client, new ItemStack(item, count), 0.0F)));
			drawn[i] = items.size();
			checkCopies(version, item, items, height, size);
		}
		LOGGER.info("In {}, stacks of {} show {} copies at the counts {}", version.id(), item.getRegistryName(), drawn, counts);
		check(Arrays.equals(drawn, copies), "in " + version.id() + ", stacks of " + item.getRegistryName() + " should show "
				+ Arrays.toString(copies) + " copies at the counts " + Arrays.toString(counts) + ", but showed " + Arrays.toString(drawn));
		Settings.choose(context, Features.DROPPED_ITEMS, GameVersion.VANILLA);
	}

	/** Compares where the copies are with the steps of each version's code. */
	private static void checkCopies(final GameVersion version, final Item item, final List<DrawnItem> items, final double height,
			final float size) {
		boolean solid = size == 0.25F;
		Random random = new Random(version == GameVersion.V26_4_1 ? Item.getIdFromItem(item) : 187L);
		double spacing = version == GameVersion.V1_7_10 ? 0.0421875 : 0.046875;
		double first = solid ? 0.0 : (items.size() - 1) * spacing / -2.0 + (version == GameVersion.V1_7_10 ? 0.0421875 / 2.0 - 0.015625 : 0.0);
		for (int i = 0; i < items.size(); i++) {
			double spread = version == GameVersion.V1_7_10 ? solid ? 0.2 : 0.0 : version == GameVersion.V26_4_1 && !solid ? 0.075 : 0.15;
			double x = i == 0 ? 0.0 : (random.nextFloat() * 2.0F - 1.0F) * spread;
			double y = i == 0 ? 0.0 : (random.nextFloat() * 2.0F - 1.0F) * spread;
			double z = first + (i == 0 || !solid && version != GameVersion.V1_8_9 ? 0.0 : (random.nextFloat() * 2.0F - 1.0F) * spread);
			if (!solid && version != GameVersion.V1_8_9) {
				z += i * spacing;
			}
			Vec3 expected = new Vec3(x, height + y, z);
			Matrix4f place = items.get(i).place;
			Vec3 middle = new Vec3(place.m30, place.m31, place.m32);
			check(middle.distanceTo(expected) < COPY_PRECISION && Math.abs(place.m00 - size) < PRECISION, "in " + version.id() + ", copy " + (i + 1)
					+ " of " + items.size() + " of " + item.getRegistryName() + " should be at " + expected + " and " + size + " large, but was at "
					+ middle + " and " + place.m00 + " large");
		}
	}

	private static void draw(final Minecraft client, final ItemStack stack, final float hover) {
		EntityItem item = new EntityItem(client.theWorld, 0.0, 0.0, 0.0, stack);
		item.hoverStart = hover;
		client.getRenderManager().getEntityRenderObject(item).doRender(item, 0.0, 0.0, 0.0, 0.0F, 0.0F);
	}

	/** 1.7.10's flat items on fast graphics are sprites that face the camera; blocks spin as always. */
	private static void checkFlatDropped(final ClientGameTestContext context) {
		for (GameVersion version : GameVersion.values()) {
			Settings.choose(context, Features.DROPPED_ITEMS, version);
			Settings.choose(context, Features.FLAT_DROPPED_ITEMS, GameVersion.V1_7_10);
			List<Batch> sprites = context.computeOnClient(client -> {
				RenderManager manager = client.getRenderManager();
				float yaw = manager.playerViewY;
				manager.playerViewY = CAMERA_YAW;
				List<Batch> drawn = DrawnVertices.batches(() -> ModelView.of(() -> draw(client, new ItemStack(Items.apple, 6), 1.0F)));
				manager.playerViewY = yaw;
				return drawn;
			});
			double bob = Math.sin(1.0) * 0.1 + 0.1;
			double height = version == GameVersion.V26_4_1 ? 0.3125 : 0.25;
			check(sprites.size() == 3, "six flat items should show three copies, not " + sprites.size());
			Batch sprite = sprites.get(0);
			check(sprite.vertices.size() == 4, "a flat item should be a single square");
			Vec3 middle = middle(sprite);
			Matrix4f place = sprite.state.place;
			LOGGER.info("In {}, the middle of a flat item is at {}, turned by {}", version.id(), middle,
					Math.toDegrees(Math.atan2(-place.m02, place.m00)));
			check(middle.distanceTo(new Vec3(0.0, bob + height, 0.0)) < PRECISION, "in " + version.id() + ", the middle of a flat item is at "
					+ middle);
			check(Math.abs(Math.toDegrees(Math.atan2(-place.m02, place.m00)) - (180.0 - CAMERA_YAW)) < 0.01, "a flat item should face the camera");
			List<DrawnItem> stone = context.computeOnClient(client -> DrawnItems.of(() -> draw(client, new ItemStack(Blocks.stone), 1.0F)));
			check(Math.abs(Math.atan2(-only(stone).place.m02, stone.get(0).place.m00) - 1.0) < PRECISION, "a dropped block should spin");
		}
		Settings.choose(context, Features.FLAT_DROPPED_ITEMS, GameVersion.VANILLA);
		Settings.choose(context, Features.DROPPED_ITEMS, GameVersion.VANILLA);
	}

	private static Vec3 middle(final Batch batch) {
		Vec3 sum = new Vec3(0.0, 0.0, 0.0);
		for (Vertex vertex : batch.vertices) {
			Vec3 point = ModelView.transform(batch.state.place, vertex.x, vertex.y, vertex.z);
			sum = sum.addVector(point.xCoord / 4.0, point.yCoord / 4.0, point.zCoord / 4.0);
		}
		return sum;
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		String enchantment = " 1 0 {ench:[{id:34,lvl:1}]}";
		String[] slots = {"hotbar.0 diamond_sword", "hotbar.1 golden_apple", "hotbar.2 bow", "hotbar.3 stone", "hotbar.4 chest",
				"armor.head diamond_helmet", "armor.chest leather_chestplate", "armor.legs diamond_leggings", "armor.feet diamond_boots"};
		for (String slot : slots) {
			context.runCommand("replaceitem entity @p slot." + slot + enchantment);
		}
		context.runCommand("time set 6000");
		String[] drops = {"minecraft:apple", "minecraft:stone", "minecraft:diamond_sword", "minecraft:chest"};
		for (int i = 0; i < drops.length; i++) {
			context.runCommand("execute @p ~ ~ ~ summon Item ~" + (i - 1.5) + " ~ ~3 {Age:-32768,PickupDelay:32767,Item:{id:" + drops[i] + ",Count:40b}}");
		}
		context.waitFor("the player to wear armor", client -> client.thePlayer.getCurrentArmor(0) != null);
		context.waitTicks(20);
		for (GameVersion version : GameVersion.values()) {
			Settings.choose(context, Features.GLINT, version);
			Settings.choose(context, Features.DROPPED_ITEMS, version);
			context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
			context.takeScreenshot("version-glint-screen-" + version.id());
			context.setScreen(() -> null);
			context.runOnClient(client -> client.thePlayer.rotationPitch = 20.0F);
			context.takeScreenshot("version-glint-hand-" + version.id());
			context.runOnClient(client -> client.gameSettings.thirdPersonView = 2);
			context.takeScreenshot("version-glint-armor-" + version.id());
			context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		}
		Settings.choose(context, Features.GLINT, GameVersion.VANILLA);
		Settings.choose(context, Features.DROPPED_ITEMS, GameVersion.VANILLA);
	}

	/** One layer of a glint, by where the corners of the item's picture are in the glint's. */
	private static final class Layer {
		private final int texture;
		private final int filter;
		private final int source;
		private final int destination;
		private final int depth;
		private final int color;
		private final Vec3 start;
		private final Vec3 across;
		private final Vec3 down;

		private Layer(final Batch batch, final TextureAtlasSprite sprite) {
			GlState state = batch.state;
			this.texture = state.texture;
			this.filter = state.filter;
			this.source = state.source;
			this.destination = state.destination;
			this.depth = state.depth;
			this.color = batch.vertices.get(0).color;
			this.start = ModelView.transform(state.movement, sprite.getMinU(), sprite.getMinV(), 0.0);
			this.across = ModelView.transform(state.movement, sprite.getMaxU(), sprite.getMinV(), 0.0).subtract(this.start);
			this.down = ModelView.transform(state.movement, sprite.getMinU(), sprite.getMaxV(), 0.0).subtract(this.start);
		}

		private void check(final String description, final int texture, final int source, final int destination, final int[] color,
				final Vec3 across, final Vec3 down) {
			int[] drawn = {this.color >> 16, this.color >> 8 & 0xFF, this.color & 0xFF};
			LOGGER.info("The glint of {} spans {} and {} of its picture in {}, blended with {} and {}", description, this.across, this.down, drawn,
					this.source, this.destination);
			ClientGameTestContext.check(this.texture == texture, "the glint of " + description + " has the wrong picture");
			ClientGameTestContext.check(this.source == source && this.destination == destination && this.depth == GL11.GL_EQUAL, "the glint of "
					+ description + " is blended with " + this.source + " and " + this.destination + " at depths " + this.depth);
			for (int i = 0; i < color.length; i++) {
				ClientGameTestContext.check(Math.abs(drawn[i] - color[i]) <= 1, "the glint of " + description + " should have the color "
						+ Arrays.toString(color) + ", but had " + Arrays.toString(drawn));
			}
			ClientGameTestContext.check(this.across.distanceTo(across) < 1.0E-3 && this.down.distanceTo(down) < 1.0E-3, "the glint of "
					+ description + " should span " + across + " and " + down + " of its picture, but was " + this.across + " and " + this.down);
		}
	}
}
