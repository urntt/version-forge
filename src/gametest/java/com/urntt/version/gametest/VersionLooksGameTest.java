package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.animation.NewerCape;
import com.urntt.version.client.combat.HeartParticle;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.mojang.authlib.GameProfile;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.util.vector.Matrix4f;

/** Checks the bits of broken blocks, the hearts of who is hurt, how bodies turn, capes, and names, with both versions of each. */
final class VersionLooksGameTest implements ClientGameTest {
	/** Made from 26.4.1's code by a separate program: what a player does, and where three corners of the cape are. */
	private static final String CAPES = "/version-gametest/cape.txt";
	private static final double PRECISION = 1.0E-4;
	private static final double CAPE_PRECISION = 2.0E-3;
	private static final double X = 0.5;
	private static final double Z = 0.5;
	private static final double PIXEL = 0.0625;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.stand(X, Course.GROUND, Z, 0.0F);
		checkBits(context, course);
		checkHearts(context);
		context.runOnClient(VersionLooksGameTest::checkBody);
		checkTurning(context);
		context.runOnClient(VersionLooksGameTest::checkCape);
		context.runOnClient(VersionLooksGameTest::checkNames);
		context.leaveWorld();
	}

	// Particles of Broken Blocks

	private static void checkBits(final ClientGameTestContext context, final Course course) {
		BlockPos pos = new BlockPos(4, Course.GROUND, 4);
		checkBits(context, course, pos, Blocks.stone.getDefaultState(), 4, 4, 4, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
		checkBits(context, course, pos, Blocks.stone_slab.getDefaultState().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP), 4, 2, 4,
				0.0, 0.5, 0.0, 1.0, 1.0, 1.0);
		checkBits(context, course, pos, Blocks.carpet.getDefaultState(), 4, 2, 4, 0.0, 0.0, 0.0, 1.0, PIXEL, 1.0);
		checkBits(context, course, pos, Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.UP), 2, 3, 2,
				0.375, 0.0, 0.375, 0.625, 0.625, 0.625);
		checkBits(context, course, pos, Blocks.oak_fence.getDefaultState(), 2, 4, 2, 0.375, 0.0, 0.375, 0.625, 1.0, 0.625);
		IBlockState stairs = Blocks.stone_stairs.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST).withProperty(BlockStairs.HALF,
				BlockStairs.EnumHalf.BOTTOM);
		List<String> expected = bits(4, 2, 4, 0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
		expected.addAll(bits(2, 2, 4, 0.5, 0.5, 0.0, 1.0, 1.0, 1.0));
		checkBits(context, course, pos, stairs, expected);
		checkBits(context, course, pos, Blocks.barrier.getDefaultState(), new ArrayList<>());
	}

	private static void checkBits(final ClientGameTestContext context, final Course course, final BlockPos pos, final IBlockState state, final int countX,
			final int countY, final int countZ, final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
		checkBits(context, course, pos, state, bits(countX, countY, countZ, minX, minY, minZ, maxX, maxY, maxZ));
	}

	/** Where in its block every bit starts, in the middles of equal parts of a box. */
	private static List<String> bits(final int countX, final int countY, final int countZ, final double minX, final double minY, final double minZ,
			final double maxX, final double maxY, final double maxZ) {
		List<String> places = new ArrayList<>();
		for (int x = 0; x < countX; x++) {
			for (int y = 0; y < countY; y++) {
				for (int z = 0; z < countZ; z++) {
					places.add(place(minX + (maxX - minX) * (x + 0.5) / countX, minY + (maxY - minY) * (y + 0.5) / countY,
							minZ + (maxZ - minZ) * (z + 0.5) / countZ));
				}
			}
		}
		return places;
	}

	private static String place(final double x, final double y, final double z) {
		return String.format("%.4f %.4f %.4f", x, y, z);
	}

	private static void checkBits(final ClientGameTestContext context, final Course course, final BlockPos pos, final IBlockState state,
			final List<String> newer) {
		course.place(pos, state);
		String name = Block.blockRegistry.getNameForObject(state.getBlock()).getResourcePath();
		context.runOnClient(client -> {
			List<String> older = bits(4, 4, 4, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
			for (GameVersion version : Features.BREAK_PARTICLES.versions()) {
				Settings.chooseNow(Features.BREAK_PARTICLES, version);
				client.effectRenderer.clearEffects(client.theWorld);
				client.effectRenderer.addBlockDestroyEffects(pos, client.theWorld.getBlockState(pos));
				List<String> found = particles(client).stream().map(bit -> place(bit.posX - pos.getX(), bit.posY - pos.getY(), bit.posZ - pos.getZ()))
						.sorted().collect(Collectors.toList());
				List<String> expected = (version == GameVersion.V26_4_1 ? newer : older).stream().sorted().collect(Collectors.toList());
				LOGGER.info("A broken {} makes {} bits in {}", name, found.size(), version.id());
				check(found.equals(expected), "a broken " + name + " should make " + expected.size() + " bits at " + expected + " in " + version.id()
						+ ", but made " + found.size() + " at " + found);
			}
			Settings.chooseNow(Features.BREAK_PARTICLES, GameVersion.VANILLA);
			client.effectRenderer.clearEffects(client.theWorld);
		});
		course.place(pos, Blocks.air.getDefaultState());
	}

	private static List<EntityFX> particles(final Minecraft client) {
		return Arrays.stream((List<?>[][]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers")).flatMap(Arrays::stream)
				.flatMap(List::stream).map(EntityFX.class::cast).collect(Collectors.toList());
	}

	// Hearts of Who Is Hurt

	private static void checkHearts(final ClientGameTestContext context) {
		Settings.choose(context, Features.DAMAGE_HEARTS, GameVersion.V26_4_1);
		double[] damages = {1.0, 2.0, 2.5, 3.9, 4.0, 9.0};
		int[] hearts = {0, 0, 1, 1, 2, 4};
		for (int i = 0; i < damages.length; i++) {
			checkHearts(context, damages[i], 20.0F, false, hearts[i]);
		}
		// What is left of the hit counts: 26.4.1 gives leather armor the same 7 points, which take 28 percent.
		checkHearts(context, 9.0, 20.0F, true, 3);
		// Nobody loses more than they have.
		checkHearts(context, 9.0, 5.0F, false, 2);
		Settings.choose(context, Features.DAMAGE_HEARTS, GameVersion.VANILLA);
		checkHearts(context, 9.0, 20.0F, false, 0);
	}

	private static void checkHearts(final ClientGameTestContext context, final double damage, final float health, final boolean isPlayer, final int expected) {
		context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
		int id = isPlayer ? SecondPlayer.join(context, player -> {
			player.setPosition(X, Course.GROUND, Z + 2.0);
			player.inventory.armorInventory[0] = new ItemStack(Items.leather_boots);
			player.inventory.armorInventory[1] = new ItemStack(Items.leather_leggings);
			player.inventory.armorInventory[2] = new ItemStack(Items.leather_chestplate);
			player.inventory.armorInventory[3] = new ItemStack(Items.leather_helmet);
			player.onUpdate();
		}) : context.computeOnServer(server -> {
			EntityPig pig = new EntityPig(GameRuleValues.world(server));
			pig.setPosition(X, Course.GROUND, Z + 2.0);
			pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0);
			pig.setHealth(health);
			GameRuleValues.world(server).spawnEntityInWorld(pig);
			return pig.getEntityId();
		});
		context.waitFor("the target", client -> client.theWorld.getEntityByID(id) != null);
		context.runOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			EntityLivingBase target = (EntityLivingBase) GameRuleValues.world(server).getEntityByID(id);
			double before = player.getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
			player.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(damage);
			target.hurtResistantTime = 0;
			if (isPlayer) {
				// Nothing hurts players who have just joined.
				Internals.set(target, EntityPlayerMP.class, "respawnInvulnerabilityTicks", 0);
			}
			player.attackTargetEntityWithCurrentItem(target);
			player.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(before);
		});
		context.waitTicks(3);
		context.runOnClient(client -> {
			List<EntityFX> hearts = particles(client).stream().filter(HeartParticle.class::isInstance).collect(Collectors.toList());
			LOGGER.info("A hit of {} on {} with a health of {} makes {} hearts, at {}", damage, isPlayer ? "a player in leather armor" : "a pig", health,
					hearts.size(), hearts.stream().map(heart -> place(heart.posX, heart.posY, heart.posZ)).collect(Collectors.toList()));
			check(hearts.size() == expected, "a hit of " + damage + " should make " + expected + " hearts, but made " + hearts.size());
			double middle = Course.GROUND + (isPlayer ? 0.9 : 0.45);
			for (EntityFX heart : hearts) {
				check(Math.hypot(heart.posX - X, heart.posZ - Z - 2.0) < 1.5 && heart.posY > middle + 0.3 && heart.posY < middle + 1.3,
						"the hearts should jump out of the target, but one is at " + place(heart.posX, heart.posY, heart.posZ));
				// It turns from gray to red, and is three quarters as large as others.
				float scale = (float) Internals.get(heart, EntityFX.class, "particleScale");
				check(heart.getRedColorF() > heart.getGreenColorF() && heart.getGreenColorF() > heart.getBlueColorF() && scale >= 0.75F && scale <= 1.5F,
						"the heart should turn red and be small, but is " + scale + " large and " + heart.getRedColorF() + " " + heart.getGreenColorF());
			}
		});
		if (isPlayer) {
			SecondPlayer.leave(context, id);
		} else {
			context.runOnServer(server -> GameRuleValues.world(server).removeEntity(GameRuleValues.world(server).getEntityByID(id)));
		}
		context.waitFor("the target to be gone", client -> client.theWorld.getEntityByID(id) == null);
	}

	// Turning Bodies

	/** What the body does by itself, tick for tick, while the head points somewhere. */
	private static void checkBody(final Minecraft client) {
		checkBody(client, Double.NaN, 60.0F, false, new double[] {12.0, 12.0, 12.0}, new double[] {10.0, 10.0, 10.0});
		checkBody(client, Double.NaN, 170.0F, false, new double[] {110.0, 122.0, 122.0}, new double[] {120.0, 120.0, 120.0});
		checkBody(client, Double.NaN, -100.0F, false, new double[] {-40.0, -52.0, -52.0}, new double[] {-50.0, -50.0, -50.0});
		// Someone who walks sideways.
		checkBody(client, 90.0, 0.0F, false, new double[] {27.0, 45.9, 47.304}, new double[] {27.0, 45.9, 50.0});
		checkBody(client, Double.NaN, 60.0F, true, new double[] {12.0, 12.0, 12.0}, new double[] {45.0, 45.0, 45.0});
		// Someone who walks straight backwards, and backwards to the side.
		checkBody(client, -180.0, 0.0F, false, new double[] {-43.2, -60.0, -60.0}, new double[] {0.0, 0.0, 0.0});
		checkBody(client, 135.0, 0.0F, false, new double[] {40.5, 55.08, 60.0}, new double[] {-13.5, -22.95, -29.565});
		Settings.chooseNow(Features.BODY_TURN, GameVersion.VANILLA);
	}

	/** @param target where the body turns to, or not a number for where it is */
	private static void checkBody(final Minecraft client, final double target, final float head, final boolean isBlocking, final double[] older,
			final double[] newer) {
		Method update = Internals.method(EntityLivingBase.class, "updateDistance", float.class, float.class);
		for (GameVersion version : Features.BODY_TURN.versions()) {
			Settings.chooseNow(Features.BODY_TURN, version);
			EntityOtherPlayerMP player = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, 2L), "Turning"));
			player.rotationYaw = head;
			// Who has a way to turn to walks, a tenth of a block in each tick.
			player.prevPosX = Double.isNaN(target) ? player.posX : player.posX - 0.1;
			if (isBlocking) {
				player.inventory.mainInventory[0] = new ItemStack(Items.iron_sword);
				player.setItemInUse(player.inventory.mainInventory[0], 1000);
				check(player.isBlocking(), "the player should block");
			}
			double[] expected = version == GameVersion.V26_4_1 ? newer : older;
			for (int tick = 0; tick < expected.length; tick++) {
				float step = (float) Internals.call(update, player, Double.isNaN(target) ? player.renderYawOffset : (float) target, 1.0F);
				check(Math.abs(player.renderYawOffset - expected[tick]) < 0.01, "the body should be at " + expected[tick] + " degrees after tick " + tick
						+ " in " + version.id() + " with the head at " + head + ", was " + player.renderYawOffset);
				// Whose head is behind them walks backwards. 1.8.9 turned the body of who does by that far in the third tick, and then back.
				boolean isBehind = Math.abs(head) > 90.0F ? tick == 0 : target == -180.0 && tick == 2 && version != GameVersion.V26_4_1;
				float walked = isBehind ? -1.0F : 1.0F;
				check(step == walked, "the legs should go by " + walked + ", but went by " + step);
			}
		}
	}

	/** The same with the player of the game. */
	private static void checkTurning(final ClientGameTestContext context) {
		for (GameVersion version : Features.BODY_TURN.versions()) {
			Settings.choose(context, Features.BODY_TURN, version);
			context.runOnClient(client -> {
				client.thePlayer.rotationYaw = 0.0F;
				client.thePlayer.renderYawOffset = 0.0F;
			});
			context.waitTicks(2);
			context.runOnClient(client -> client.thePlayer.rotationYaw = 170.0F);
			context.waitTicks(10);
			float body = context.computeOnClient(client -> client.thePlayer.renderYawOffset);
			LOGGER.info("After turning the head by 170 degrees, the body is at {} in {}", body, version.id());
			check(Math.abs(body - (version == GameVersion.V26_4_1 ? 120.0 : 122.0)) < 0.01, "the body should follow the head, but is at " + body);
		}
		Settings.choose(context, Features.BODY_TURN, GameVersion.VANILLA);
		context.runOnClient(client -> client.thePlayer.rotationYaw = 0.0F);
	}

	// Capes

	private static void checkCape(final Minecraft client) {
		RenderPlayer renderer = (RenderPlayer) client.getRenderManager().<AbstractClientPlayer>getEntityRenderObject(client.thePlayer);
		SeenCape model = new SeenCape();
		Object real = Internals.get(renderer, RendererLivingEntity.class, "mainModel");
		Internals.set(renderer, RendererLivingEntity.class, "mainModel", model);
		LayerCape layer = new LayerCape(renderer);
		int differing = 0;
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(VersionLooksGameTest.class.getResourceAsStream(CAPES),
				StandardCharsets.UTF_8))) {
			for (String line : (Iterable<String>) lines.lines()::iterator) {
				String[] parts = line.split(" ");
				CapeWearer player = new CapeWearer(client, parts);
				boolean isSneaking = parts[8].equals("1");
				model.swingProgress = Float.parseFloat(parts[9]);
				String[] found = new String[2];
				double off = 0.0;
				for (int i = 0; i < found.length; i++) {
					Settings.chooseNow(Features.CAPE, i == 0 ? GameVersion.VANILLA : GameVersion.V26_4_1);
					model.isSneak = isSneaking;
					model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) PIXEL, player);
					model.place = null;
					ModelView.of(() -> layer.doRenderLayer(player, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F, 0.0F, (float) PIXEL));
					check(model.place != null, "the cape should be drawn");
					// Vanilla's model has the cape of who sneaks two pixels lower.
					double lower = isSneaking ? 2.0 * PIXEL : 0.0;
					Vec3[] corners = {ModelView.transform(model.place, -5.0 * PIXEL, lower, 0.0), ModelView.transform(model.place, 5.0 * PIXEL, 1.0 + lower, 0.0),
							ModelView.transform(model.place, -5.0 * PIXEL, 1.0 + lower, -PIXEL)};
					found[i] = Arrays.stream(corners).map(corner -> place(corner.xCoord, corner.yCoord, corner.zCoord)).collect(Collectors.joining(" "));
					off = off(corners, parts);
				}
				differing += off(found[0], parts) > CAPE_PRECISION ? 1 : 0;
				LOGGER.info("The corners of the cape of someone {} are at {} in 26.4.1, off by {}, and at {} in 1.8.9", parts[0], found[1], off, found[0]);
				check(off <= CAPE_PRECISION, "the corners of the cape of someone " + parts[0] + " should be at "
						+ String.join(" ", Arrays.copyOfRange(parts, parts.length - 9, parts.length)) + ", but are at " + found[1]);
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		check(differing == 8, "the cape should differ from 1.8.9's in 8 situations, but does in " + differing);
		CapeWearer invisible = new CapeWearer(client, "none 0 0 0 0 0 0 0 0 0".split(" "));
		invisible.setInvisible(true);
		model.place = null;
		NewerCape.draw(renderer, invisible, 1.0F);
		check(model.place == null, "invisible players should have no cape");
		Internals.set(renderer, RendererLivingEntity.class, "mainModel", real);
		Settings.chooseNow(Features.CAPE, GameVersion.VANILLA);
	}

	private static double off(final Vec3[] corners, final String[] parts) {
		return off(Arrays.stream(corners).map(corner -> corner.xCoord + " " + corner.yCoord + " " + corner.zCoord).collect(Collectors.joining(" ")), parts);
	}

	/** How far the numbers are at most from the last ones of {@code parts}. */
	private static double off(final String numbers, final String[] parts) {
		String[] found = numbers.split(" ");
		double most = 0.0;
		for (int i = 0; i < found.length; i++) {
			most = Math.max(most, Math.abs(Double.parseDouble(found[i]) - Double.parseDouble(parts[parts.length - found.length + i])));
		}
		return most;
	}

	/** Notes where the cape is drawn. */
	private static final class SeenCape extends ModelPlayer {
		private Matrix4f place;

		private SeenCape() {
			super(0.0F, false);
		}

		@Override
		public void renderCape(final float scale) {
			this.place = ModelView.current();
		}
	}

	/** A player with a cape who has moved. */
	private static final class CapeWearer extends EntityOtherPlayerMP {
		/** @param parts after a name: how far the cape is behind, the body's angle, the bobbing, the way walked, whether there is a chestplate, whether they sneak, the swing */
		private CapeWearer(final Minecraft client, final String[] parts) {
			super(client.theWorld, new GameProfile(new UUID(0L, 3L), "Cape"));
			this.setPosition(3.0, 50.0, 4.0);
			this.prevPosX = this.posX;
			this.prevPosY = this.posY;
			this.prevPosZ = this.posZ;
			this.chasingPosX = this.posX + Double.parseDouble(parts[1]);
			this.prevChasingPosX = this.chasingPosX;
			this.chasingPosY = this.posY + Double.parseDouble(parts[2]);
			this.prevChasingPosY = this.chasingPosY;
			this.chasingPosZ = this.posZ + Double.parseDouble(parts[3]);
			this.prevChasingPosZ = this.chasingPosZ;
			this.renderYawOffset = Float.parseFloat(parts[4]);
			this.prevRenderYawOffset = this.renderYawOffset;
			this.cameraYaw = Float.parseFloat(parts[5]);
			this.prevCameraYaw = this.cameraYaw;
			this.distanceWalkedModified = Float.parseFloat(parts[6]);
			this.prevDistanceWalkedModified = this.distanceWalkedModified;
			if (parts[7].equals("1")) {
				this.inventory.armorInventory[2] = new ItemStack(Items.iron_chestplate);
			}
		}

		@Override
		public boolean hasPlayerInfo() {
			return true;
		}

		@Override
		protected NetworkPlayerInfo getPlayerInfo() {
			return null;
		}

		@Override
		public boolean isWearing(final EnumPlayerModelParts part) {
			return true;
		}

		@Override
		public ResourceLocation getLocationCape() {
			return new ResourceLocation("textures/entity/creeper/creeper.png");
		}
	}

	// Names

	private static void checkNames(final Minecraft client) {
		// A place that is almost dark, with fog.
		client.entityRenderer.enableLightmap();
		GlStateManager.enableFog();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 0.0F, 16.0F);
		EntityPig pig = new EntityPig(client.theWorld);
		pig.setPosition(X, Course.GROUND, Z + 3.0);
		pig.setCustomNameTag("Pig");
		// Mobs only show their name to those who look at them.
		client.getRenderManager().pointedEntity = pig;
		checkName(client, "a pig", pig, 0.9 + 0.5, 0.9 + 0.5, 1, "Pig");
		pig.setGrowingAge(-1000);
		// 1.8.9 took a half of their height away from that of children, which already is a half.
		checkName(client, "a piglet", pig, 0.45 + 0.5 - 0.225, 0.45 + 0.5, 1, "Pig");
		client.getRenderManager().pointedEntity = null;
		EntityOtherPlayerMP player = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, 4L), "Named"));
		player.setPosition(X, Course.GROUND, Z + 3.0);
		checkName(client, "a player", player, 1.8 + 0.5, 1.8 + 0.5, 1, "Named");
		Scoreboard scoreboard = client.theWorld.getScoreboard();
		scoreboard.setObjectiveInDisplaySlot(2, scoreboard.addScoreObjective("points", IScoreObjectiveCriteria.DUMMY));
		scoreboard.getValueFromObjective("Named", scoreboard.getObjective("points")).setScorePoints(7);
		// The score takes the name's place, which moves up by 1.15 lines of 9 pixels.
		checkName(client, "a player with a score", player, 2.3 + 9.0 * 1.15 * 0.02666667, 2.3 + 9.0 * 1.15 * 0.025, 2, "7 points", "Named");
		player.setSneaking(true);
		// 1.8.9 did not show the score of who sneaks. 26.4.1 does, and players who sneak are 1.5 blocks high there.
		checkName(client, "a sneaking player with a score", player, 2.3 - 0.25, 2.0 + 9.0 * 1.15 * 0.025, 1, "7 points", "Named");
		scoreboard.removeObjective(scoreboard.getObjective("points"));
		checkName(client, "a sneaking player", player, 2.3 - 0.25, 2.0, 1, "Named");
		Settings.chooseNow(Features.NAME_TAGS, GameVersion.VANILLA);
		GlStateManager.disableFog();
		client.entityRenderer.disableLightmap();
	}

	/**
	 * Checks the size and the height of a name, and how it is drawn.
	 *
	 * @param olderCount how many of the texts there are in 1.8.9, counted from the last one
	 */
	private static void checkName(final Minecraft client, final String who, final EntityLivingBase entity, final double older, final double newer,
			final int olderCount, final String... names) {
		RendererLivingEntity<EntityLivingBase> renderer = (RendererLivingEntity<EntityLivingBase>) client.getRenderManager()
				.<EntityLivingBase>getEntityRenderObject(entity);
		for (GameVersion version : Features.NAME_TAGS.versions()) {
			Settings.chooseNow(Features.NAME_TAGS, version);
			boolean isNewer = version == GameVersion.V26_4_1;
			List<DrawnTexts.DrawnText> texts = new ArrayList<>();
			// The name comes after the score.
			List<DrawnVertices.Batch> plates = new ArrayList<>();
			ModelView.of(() -> texts.addAll(DrawnTexts.of(() -> plates.addAll(DrawnVertices.batches(() -> renderer.renderName(entity, 0.0, 0.0, 0.0))))));
			check(!plates.isEmpty(), "the name of " + who + " should have a background");
			Matrix4f place = plates.get(plates.size() - 1).state.place;
			double size = Math.sqrt(place.m00 * place.m00 + place.m01 * place.m01 + place.m02 * place.m02);
			double height = ModelView.transform(place, 0.0, 0.0, 0.0).yCoord;
			// The background from its left to its right and from its top to its bottom, and where the texts start.
			List<String> steps = new ArrayList<>();
			for (int i = 0; i <= plates.size(); i++) {
				int before = i;
				texts.stream().filter(text -> text.batchesBefore == before)
						.forEach(text -> steps.add(String.format("%s from %.1f with %02x%s", text.text, text.x, text.alpha, conditions(text.state))));
				if (i < plates.size()) {
					List<DrawnVertices.Vertex> corners = plates.get(i).vertices;
					steps.add(String.format("a background of %02x from %.1f to %.1f and from %.1f to %.1f%s", corners.get(0).alpha, corners.get(0).x, corners.get(2).x,
							corners.get(0).y, corners.get(2).y, conditions(plates.get(i).state)));
				}
			}
			List<String> expected = new ArrayList<>();
			for (String name : isNewer ? names : Arrays.copyOfRange(names, names.length - olderCount, names.length)) {
				expected.addAll(isNewer ? newerSteps(name, client.fontRendererObj.getStringWidth(name), entity.isSneaking())
						: olderSteps(name, client.fontRendererObj.getStringWidth(name), entity.isSneaking()));
			}
			LOGGER.info("The name of {} in {} is {} per pixel large, at {}, and drawn as {}", who, version.id(), size, height, steps);
			check(Math.abs(size - (isNewer ? 0.025 : 0.0266667)) < PRECISION, "a pixel of the name of " + who + " should be " + (isNewer ? 0.025 : 0.0266667)
					+ " large in " + version.id() + ", was " + size);
			check(Math.abs(height - (isNewer ? newer : older)) < 1.0E-3, "the name of " + who + " should be at " + (isNewer ? newer : older) + " in "
					+ version.id() + ", was at " + height);
			check(steps.equals(expected), "the name of " + who + " should be drawn as " + expected + " in " + version.id() + ", was as " + steps);
			GlState left = new GlState();
			check(left.light.equals("0 16") && left.hasFog && left.hasDepth, "drawing the name of " + who + " should leave the light, the fog, and the depth on");
		}
	}

	private static String conditions(final GlState state) {
		return (state.hasDepth ? "" : ", through blocks") + (state.hasFog ? ", in fog" : "") + ", light " + state.light;
	}

	private static List<String> newerSteps(final String name, final int width, final boolean isSneaking) {
		String conditions = isSneaking ? ", in fog, light 0 16" : ", through blocks, light none";
		String background = String.format("a background of 3f from %.1f to %.1f and from -1.0 to 9.0%s", -width / 2.0 - 1.0, width / 2.0, conditions);
		String text = String.format("%s from %.1f with 7f%s", name, -width / 2.0, conditions);
		return isSneaking ? Arrays.asList(background, text)
				: Arrays.asList(String.format("%s from %.1f with ff, in fog, light 32 32", name, -width / 2.0), background, text);
	}

	private static List<String> olderSteps(final String name, final int width, final boolean isSneaking) {
		int half = width / 2;
		String conditions = isSneaking ? ", in fog, light 0 16" : ", through blocks, in fog, light 0 16";
		String background = String.format("a background of 3f from %d.0 to %d.0 and from -1.0 to 8.0%s", -half - 1, half + 1, conditions);
		String text = String.format("%s from %d.0 with 20%s", name, -half, conditions);
		return isSneaking ? Arrays.asList(background, text) : Arrays.asList(background, text, String.format("%s from %d.0 with ff, in fog, light 0 16", name, -half));
	}
}
