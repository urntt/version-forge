package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.camera.RawMouseAccess;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.EntityRendererInvoker;
import com.urntt.version.movement.PosedPlayer;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MouseHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.Explosion;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/**
 * Checks the camera and mouse features in singleplayer, through what the game turns and moves the view by, what it picks as
 * the player's target, and how far a movement of the mouse turns the player.
 */
final class VersionCameraGameTest implements ClientGameTest {
	private static final float SOUTH = 0.0F;
	private static final float EAST = -90.0F;
	private static final double X = 0.5;
	private static final double Z = 0.5;
	private static final int SETTLED_TICKS = 25;
	private static final float PRECISION = 1.0E-3F;
	private static final int OTHER_ID = 4712;
	/** How far {@code setAngles} turns the player for one of the mouse's counts at the default sensitivity. */
	private static final float DEGREES_PER_COUNT = 0.15F;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkSneakCamera(context, course);
		checkBobPitch(context, course);
		checkBobTiming(context, course);
		checkSwimmingDoesNotBob(context, course);
		checkTargets(context, course);
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		checkCinematicCamera(context, course);
		checkRawMouse(context, course);
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		checkHurtTilt(context, course);
		context.runOnClient(VersionCameraGameTest::checkWaterOverlay);
		context.leaveWorld();
	}

	private static void checkSneakCamera(final ClientGameTestContext context, final Course course) {
		// Vanilla's 0.08 blocks are few to tell the versions apart by.
		Settings.choose(context, Features.SNEAK_EYE, GameVersion.V26_4_1);
		for (GameVersion version : Features.SNEAK_CAMERA.versions()) {
			Settings.choose(context, Features.SNEAK_CAMERA, version);
			course.stand(X, Course.GROUND, Z, SOUTH);
			context.waitTicks(SETTLED_TICKS);
			float high = eyeHeight(context);
			context.holdKey(settings -> settings.keyBindSneak);
			float[] down = followCamera(context, high);
			context.waitTicks(SETTLED_TICKS);
			float low = eyeHeight(context);
			context.releaseKey(settings -> settings.keyBindSneak);
			float[] up = followCamera(context, low);
			LOGGER.info("Sneaking from {} to {} in {}, the camera goes {} and back {}", high, low, version.id(), Arrays.toString(down),
					Arrays.toString(up));
			check(high - low > 0.3F, "sneaking should lower the eyes, but they went from " + high + " to " + low);
			float way = high - low;
			switch (version) {
				case V26_4_1:
					// It starts a tick after the eyes, and goes half of the way in each.
					checkHeights(version, down, high, high, high - way / 4.0F, high - way / 2.0F, high - way * 5.0F / 8.0F, high - way * 3.0F / 4.0F);
					checkHeights(version, up, low, low, low + way / 4.0F, low + way / 2.0F, low + way * 5.0F / 8.0F, low + way * 3.0F / 4.0F);
					break;
				case V1_7_10:
					checkHeights(version, down, high - way / 2.0F, low, low, low, low, low);
					checkHeights(version, up, low + way * 0.3F, low + way * 0.6F, low + way * 0.72F, low + way * 0.84F, low + way * 0.888F,
							low + way * 0.936F);
					break;
				default:
					checkHeights(version, down, low, low, low, low, low, low);
					checkHeights(version, up, high, high, high, high, high, high);
					break;
			}
		}
		Settings.choose(context, Features.SNEAK_CAMERA, GameVersion.VANILLA);
		Settings.choose(context, Features.SNEAK_EYE, GameVersion.VANILLA);
	}

	private static float eyeHeight(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.thePlayer.getEyeHeight());
	}

	/** The camera's height in the middle and at the end of the tick in which the eyes leave {@code before}, and of the next two. */
	private static float[] followCamera(final ClientGameTestContext context, final float before) {
		int waited = 0;
		do {
			context.waitTick();
			check(++waited < SETTLED_TICKS, "the eyes should move away from " + before);
		} while (eyeHeight(context) == before);
		float[] heights = new float[6];
		for (int tick = 0; tick < heights.length / 2; tick++) {
			if (tick > 0) {
				context.waitTick();
			}
			heights[tick * 2] = cameraHeight(context, 0.5F);
			heights[tick * 2 + 1] = cameraHeight(context, 1.0F);
		}
		return heights;
	}

	/** How high the camera is above the player's feet, who looks straight ahead. */
	private static float cameraHeight(final ClientGameTestContext context, final float partialTicks) {
		return context.computeOnClient(client -> {
			Matrix4f view = ModelView.of(() -> renderer(client).version$orientCamera(partialTicks));
			return (float) ModelView.transform(Matrix4f.invert(view, null), 0.0, 0.0, 0.0).yCoord;
		});
	}

	private static void checkHeights(final GameVersion version, final float[] heights, final float... expected) {
		for (int i = 0; i < heights.length; i++) {
			check(Math.abs(heights[i] - expected[i]) < PRECISION, "the camera should be at " + Arrays.toString(expected) + " in "
					+ version.id() + ", was at " + Arrays.toString(heights));
		}
	}

	private static void checkBobPitch(final ClientGameTestContext context, final Course course) {
		course.hover(X, Course.GROUND + 12.0, Z, SOUTH);
		course.drop();
		context.waitTicks(6);
		for (GameVersion version : Features.BOB_PITCH.versions()) {
			Settings.choose(context, Features.BOB_PITCH, version);
			context.runOnClient(client -> {
				Matrix4f bobbing = ModelView.of(() -> renderer(client).version$setupViewBobbing(1.0F));
				Vec3 ahead = ModelView.transform(bobbing, 0.0, 0.0, -1.0);
				double pitch = Math.toDegrees(Math.atan2(ahead.yCoord, -ahead.zCoord));
				float kept = client.thePlayer.cameraPitch;
				LOGGER.info("Falling with {} per tick, view bobbing turns the view up by {} degrees in {}; the player keeps {}",
						client.thePlayer.motionY, pitch, version.id(), kept);
				check(kept > 1.0F, "a falling player should have a camera pitch, was " + kept);
				float expected = version == GameVersion.V26_4_1 ? 0.0F : kept;
				check(Math.abs(Math.abs(pitch) - expected) < 0.01, "view bobbing should turn the view by " + expected + " degrees in "
						+ version.id() + ", was " + pitch);
			});
		}
		Settings.choose(context, Features.BOB_PITCH, GameVersion.VANILLA);
	}

	/** Compares the bobbing in the first ticks of walking with the speeds before and after each of them. */
	private static void checkBobTiming(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.BOB_TIMING.versions()) {
			Settings.choose(context, Features.BOB_TIMING, version);
			course.stand(X, Course.GROUND, Z, SOUTH);
			context.waitTicks(SETTLED_TICKS);
			context.holdKey(settings -> settings.keyBindForward);
			float bobbing = 0.0F;
			float before = 0.0F;
			for (int tick = 0; tick < 5; tick++) {
				context.waitTick();
				float speed = context.computeOnClient(client -> speed(client.thePlayer));
				float expected = bobbing + (Math.min(0.1F, version == GameVersion.V26_4_1 ? before : speed) - bobbing) * 0.4F;
				bobbing = context.computeOnClient(client -> client.thePlayer.cameraYaw);
				LOGGER.info("In tick {} of walking in {}, the speed went from {} to {}, and the view bobs by {}", tick, version.id(), before,
						speed, bobbing);
				check(Math.abs(bobbing - expected) < 1.0E-6F, "the view should bob by " + expected + " in " + version.id() + ", was " + bobbing);
				before = speed;
			}
			context.releaseKey(settings -> settings.keyBindForward);
			check(before > 0.05F, "the player should walk, was at " + before);
		}
		Settings.choose(context, Features.BOB_TIMING, GameVersion.VANILLA);
	}

	private static float speed(final EntityPlayerSP player) {
		return (float) Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
	}

	/** Moves along the bottom of a pool, where the player is on the ground, walking and swimming. */
	private static void checkSwimmingDoesNotBob(final ClientGameTestContext context, final Course course) {
		BlockPos from = new BlockPos(-2, Course.GROUND, 4);
		BlockPos to = new BlockPos(2, Course.GROUND + 3, 20);
		course.fill(from, to, Blocks.water.getDefaultState());
		for (GameVersion timing : Features.BOB_TIMING.versions()) {
			Settings.choose(context, Features.BOB_TIMING, timing);
			for (GameVersion poses : Features.POSES.versions()) {
				Settings.choose(context, Features.POSES, poses);
				checkBobInPool(context, course, poses == GameVersion.V26_4_1, timing);
			}
		}
		Settings.choose(context, Features.POSES, GameVersion.VANILLA);
		Settings.choose(context, Features.BOB_TIMING, GameVersion.VANILLA);
		course.stand(X, Course.GROUND, Z, SOUTH);
		course.clear(from, to);
	}

	private static void checkBobInPool(final ClientGameTestContext context, final Course course, final boolean swims, final GameVersion timing) {
		course.stand(X, Course.GROUND, 6.5, SOUTH);
		context.runOnClient(client -> client.thePlayer.rotationPitch = 30.0F);
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(12);
		context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			LOGGER.info("At the bottom of the pool, the player {} at {}, and the view bobs by {} in {}", swims ? "swims" : "walks", speed(player),
					player.cameraYaw, timing.id());
			check(player.onGround && speed(player) > 0.02F, "the player should move along the bottom");
			check(((PosedPlayer) player).version$isSwimming() == swims, "the player should " + (swims ? "swim" : "walk"));
			// What it bobbed by before the player swam fades.
			check(swims ? player.cameraYaw < 1.0E-3F : player.cameraYaw > 0.02F, "the view should only bob for a player who walks, but did by "
					+ player.cameraYaw + " in " + timing.id());
		});
		context.releaseKey(settings -> settings.keyBindForward);
		context.releaseKey(settings -> settings.keyBindSprint);
		context.runOnClient(client -> client.thePlayer.rotationPitch = 0.0F);
	}

	/** Turns away from a pillar and from another player, and looks at once what the player aims at. */
	private static void checkTargets(final ClientGameTestContext context, final Course course) {
		BlockPos pillar = new BlockPos(0, Course.GROUND + 1, 3);
		course.place(pillar, Blocks.stone.getDefaultState());
		for (GameVersion version : Features.TARGET_LAG.versions()) {
			Settings.choose(context, Features.TARGET_LAG, version);
			boolean lags = version == GameVersion.VANILLA;
			checkTargetAfterTurn(context, course, version, "the pillar", lags, target -> pillar.equals(target.getBlockPos()));
		}
		course.clear(pillar, pillar);
		context.runOnClient(client -> {
			EntityOtherPlayerMP other = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, OTHER_ID), "Other"));
			client.theWorld.addEntityToWorld(OTHER_ID, other);
			other.setPositionAndRotation2(X, Course.GROUND, Z + 2.0, 0.0F, 0.0F, 1, true);
			other.setLocationAndAngles(X, Course.GROUND, Z + 2.0, 0.0F, 0.0F);
		});
		for (GameVersion version : Features.TARGET_LAG.versions()) {
			Settings.choose(context, Features.TARGET_LAG, version);
			boolean lags = version == GameVersion.VANILLA;
			checkTargetAfterTurn(context, course, version, "the other player", lags,
					target -> target.entityHit != null && target.entityHit.getEntityId() == OTHER_ID);
		}
		context.runOnClient(client -> client.theWorld.removeEntityFromWorld(OTHER_ID));
		Settings.choose(context, Features.TARGET_LAG, GameVersion.VANILLA);
	}

	private static void checkTargetAfterTurn(final ClientGameTestContext context, final Course course, final GameVersion version, final String name,
			final boolean lags, final Predicate<MovingObjectPosition> isTarget) {
		course.stand(X, Course.GROUND, Z, SOUTH);
		context.runOnClient(client -> {
			for (float partialTicks : new float[] {0.3F, 1.0F}) {
				check(isTarget.test(target(client, partialTicks)), "the player should aim at " + name);
			}
			client.thePlayer.setAngles(90.0F / DEGREES_PER_COUNT, 0.0F);
			for (float partialTicks : new float[] {0.3F, 1.0F}) {
				MovingObjectPosition target = target(client, partialTicks);
				LOGGER.info("Right after a turn away from {} in {}, the player aims at {}", name, version.id(), target);
				check(isTarget.test(target) == lags, "the player should " + (lags ? "still" : "no longer") + " aim at " + name + " in "
						+ version.id() + ", but aimed at " + target);
			}
		});
		context.waitTicks(2);
		check(!isTarget.test(context.computeOnClient(client -> target(client, 0.3F))), "after a tick, the player should no longer aim at " + name);
	}

	private static MovingObjectPosition target(final Minecraft client, final float partialTicks) {
		client.entityRenderer.getMouseOver(partialTicks);
		return client.objectMouseOver;
	}

	/** Moves the mouse in one frame, and looks how far the view has turned after that frame, and after one a tick later. */
	private static void checkCinematicCamera(final ClientGameTestContext context, final Course course) {
		ScriptedMouse mouse = new ScriptedMouse();
		for (GameVersion version : Features.CINEMATIC_CAMERA.versions()) {
			Settings.choose(context, Features.CINEMATIC_CAMERA, version);
			course.stand(X, Course.GROUND, Z, SOUTH);
			// Without the cinematic camera, a tick forgets what it has left to turn.
			context.waitTicks(2);
			float[] turned = context.computeOnClient(client -> {
				EntityPlayerSP player = client.thePlayer;
				MouseHelper own = client.mouseHelper;
				client.mouseHelper = mouse;
				client.gameSettings.smoothCamera = true;
				float yaw = player.rotationYaw;
				float pitch = player.rotationPitch;
				client.entityRenderer.updateCameraAndRender(0.5F, System.nanoTime());
				mouse.move(200, 100);
				client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
				float yawAtOnce = player.rotationYaw - yaw;
				float pitchAtOnce = player.rotationPitch - pitch;
				client.entityRenderer.updateRenderer();
				client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
				client.gameSettings.smoothCamera = false;
				client.mouseHelper = own;
				return new float[] {yawAtOnce, pitchAtOnce, player.rotationYaw - yaw, player.rotationPitch - pitch};
			});
			LOGGER.info("The cinematic camera in {} turned by {}: in the frame of the movement, and until one after the next tick", version.id(),
					Arrays.toString(turned));
			for (int frame = 0; frame < turned.length; frame += 2) {
				check(Math.abs(turned[frame] + 2.0F * turned[frame + 1]) < PRECISION, "the view should follow the mouse, which went up half as far"
						+ " as to the right, but turned by " + Arrays.toString(turned) + " in " + version.id());
			}
			check(turned[0] > 0.0F == (version == GameVersion.V26_4_1), "only 26.4.1's view should turn in the frame of the movement, but in "
					+ version.id() + " it turned by " + Arrays.toString(turned));
			check(turned[2] > turned[0] && turned[2] < 200.0F * DEGREES_PER_COUNT, "the view should follow the mouse over a while, but in "
					+ version.id() + " it turned by " + Arrays.toString(turned));
		}
		Settings.choose(context, Features.CINEMATIC_CAMERA, GameVersion.VANILLA);
	}

	/** Lets the mouse itself report a movement that the cursor did not make. */
	private static void checkRawMouse(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.MOUSE_INPUT.versions()) {
			Settings.choose(context, Features.MOUSE_INPUT, version);
			course.stand(X, Course.GROUND, Z, SOUTH);
			float[] turned = context.computeOnClient(client -> {
				client.entityRenderer.updateCameraAndRender(0.5F, System.nanoTime());
				float yaw = client.thePlayer.rotationYaw;
				float pitch = client.thePlayer.rotationPitch;
				RawMouseAccess.report(ClientProxy.rawMouse(), 10, 4);
				client.entityRenderer.updateCameraAndRender(0.6F, System.nanoTime());
				return new float[] {client.thePlayer.rotationYaw - yaw, client.thePlayer.rotationPitch - pitch};
			});
			LOGGER.info("A movement of the mouse by 10 and 4 without the cursor turned the player by {} and {} degrees in {}", turned[0],
					turned[1], version.id());
			float counts = version == GameVersion.V26_4_1 ? DEGREES_PER_COUNT : 0.0F;
			check(Math.abs(turned[0] - 10.0F * counts) < PRECISION && Math.abs(turned[1] - 4.0F * counts) < PRECISION,
					"the player should turn by " + 10.0F * counts + " and " + 4.0F * counts + " degrees in " + version.id() + ", was "
							+ Arrays.toString(turned));
		}
		Settings.choose(context, Features.MOUSE_INPUT, GameVersion.VANILLA);
		context.runOnClient(client -> {
			RawMouseAccess.removeMice(ClientProxy.rawMouse());
			client.thePlayer.rotationPitch = 0.0F;
		});
	}

	private static void checkHurtTilt(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.HURT_TILT.versions()) {
			Settings.choose(context, Features.HURT_TILT, version);
			course.stand(X, Course.GROUND, Z, EAST);
			boolean newer = version == GameVersion.V26_4_1;
			double[] last = new double[1];
			checkHurt(context, version, "a pig in the south", newer ? 90.0 - EAST - 360.0 : 0.0, last, player -> {
				EntityPig pig = new EntityPig(player.worldObj);
				pig.setPosition(X, Course.GROUND, Z + 1.5);
				return DamageSource.causeMobDamage(pig);
			});
			checkHurt(context, version, "an arrow that flies east, already past the player", newer ? 180.0 - EAST - 360.0 : 0.0, last, player -> {
				EntityPig shooter = new EntityPig(player.worldObj);
				shooter.setPosition(X, Course.GROUND, Z + 10.0);
				EntityArrow arrow = new EntityArrow(player.worldObj, X + 0.2, Course.GROUND + 1.0, Z);
				arrow.motionX = 1.0;
				return DamageSource.causeArrowDamage(arrow, shooter);
			});
			// Neither tells the client anything, so the direction of the last hit stays.
			checkHurt(context, version, "falling", newer ? last[0] : 0.0, last, player -> DamageSource.fall);
			checkHurt(context, version, "an explosion", newer ? last[0] : 0.0, last, player -> {
				EntityPig pig = new EntityPig(player.worldObj);
				pig.setPosition(X, Course.GROUND, Z + 1.5);
				return DamageSource.setExplosionSource(new Explosion(player.worldObj, pig, X, Course.GROUND, Z, 1.0F, false, false));
			});
		}
		// The next world has told nothing yet.
		context.leaveWorld();
		context.reopenWorld();
		float direction = context.computeOnClient(client -> ClientProxy.hurtTilt().direction(client.thePlayer));
		check(direction == 0.0F, "a new connection should forget the last hit, was " + direction);
		Settings.choose(context, Features.HURT_TILT, GameVersion.VANILLA);
	}

	/** Draws what 1.8.9 puts in front of the camera under water over a white picture, which shows how opaque it is. */
	private static void checkWaterOverlay(final Minecraft client) {
		int[] missing = new int[2];
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.chooseNow(Features.WATER_OVERLAY, version);
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			GlStateManager.clearColor(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
			GlStateManager.enableTexture2D();
			GlStateManager.disableLighting();
			GlStateManager.disableAlpha();
			Internals.call(Internals.method(ItemRenderer.class, "renderWaterOverlayTexture", float.class), client.entityRenderer.itemRenderer, 1.0F);
			ByteBuffer pixel = BufferUtils.createByteBuffer(4);
			GL11.glReadPixels(client.displayWidth / 2, client.displayHeight / 2, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
			missing[version == GameVersion.V26_4_1 ? 1 : 0] = 255 - (pixel.get(0) & 255);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			GlStateManager.enableAlpha();
		}
		Settings.chooseNow(Features.WATER_OVERLAY, GameVersion.VANILLA);
		LOGGER.info("The water in front of the camera takes {} of 255 of the red with 1.8.9's opacity, and {} with 26.4.1's", missing[0], missing[1]);
		check(missing[0] > 50 && Math.abs(missing[0] / 5.0 - missing[1]) <= 1.0, "26.4.1's water should hide a fifth of what 1.8.9's does, but takes "
				+ missing[1] + " and not a fifth of " + missing[0]);
	}

	private interface Hit {
		DamageSource by(EntityPlayerMP player);
	}

	/** Hurts the player and checks which way the camera leans, in degrees from the way the view leans for 0. */
	private static void checkHurt(final ClientGameTestContext context, final GameVersion version, final String name, final double expected,
			final double[] last, final Hit hit) {
		context.waitFor("the camera to be upright", client -> client.thePlayer.hurtTime == 0);
		context.runOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			player.setHealth(player.getMaxHealth());
			player.hurtResistantTime = 0;
			check(player.attackEntityFrom(hit.by(player), 1.0F), "the player should be hurt by " + name);
		});
		context.waitFor("the client to see the hit", client -> client.thePlayer.hurtTime > 0);
		double lean = context.computeOnClient(client -> {
			Matrix4f tilt = ModelView.of(() -> renderer(client).version$hurtCameraEffect(0.5F));
			Vec3 up = ModelView.transform(tilt, 0.0, 1.0, 0.0);
			check(up.yCoord < 0.9999, "the camera should tilt, was at " + up);
			return Math.toDegrees(Math.atan2(up.zCoord, up.xCoord));
		});
		LOGGER.info("Hurt by {} in {}, the camera leans towards {} degrees", name, version.id(), lean);
		double off = MathHelper.wrapAngleTo180_double(lean - expected);
		check(Math.abs(off) < 0.1, "hurt by " + name + " in " + version.id() + ", the camera should lean towards " + expected + " degrees, was " + lean);
		last[0] = lean;
	}

	private static EntityRendererInvoker renderer(final Minecraft client) {
		return (EntityRendererInvoker) client.entityRenderer;
	}

	/** A mouse that moves only when a test says so. */
	private static final class ScriptedMouse extends MouseHelper {
		private int right;
		private int up;

		private void move(final int newRight, final int newUp) {
			this.right = newRight;
			this.up = newUp;
		}

		@Override
		public void mouseXYChange() {
			this.deltaX = this.right;
			this.deltaY = this.up;
			this.move(0, 0);
		}
	}
}
