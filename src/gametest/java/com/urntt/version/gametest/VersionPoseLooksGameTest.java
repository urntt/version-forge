package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PlayerPose;
import com.urntt.version.movement.PosedPlayer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;

/** Measures how sneaking, swimming, and crawling players are drawn: where their bodies are, and how the limbs move. */
final class VersionPoseLooksGameTest implements ClientGameTest {
	private static final float EAST = -90.0F;
	private static final float WEST = 90.0F;
	private static final int OTHER_ID = 4711;
	/** Long enough for a body to lie down or get up. */
	private static final int TURN_TICKS = 15;
	private static final float PI = (float) Math.PI;
	private static final BlockPos START = new BlockPos(-10, Course.GROUND, 0);
	private static final int LENGTH = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		Recorder recorder = new Recorder();
		context.runOnClient(recorder::install);
		int view = context.computeOnClient(client -> client.gameSettings.thirdPersonView);
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 1);
		checkOwnBody(context, course, recorder);
		checkOtherPlayer(context, course, recorder);
		checkLimbs(context, course);
		context.runOnClient(client -> client.gameSettings.thirdPersonView = view);
		context.runOnClient(recorder::stop);
		context.leaveWorld();
	}

	private static void checkOwnBody(final ClientGameTestContext context, final Course course, final Recorder recorder) {
		int own = context.computeOnClient(client -> client.thePlayer.getEntityId());
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		Body standing = recorder.next(context, own);
		LOGGER.info("The standing player's body: {}", standing);
		check(standing.head.yCoord > 1.35 && Math.abs(standing.feet.yCoord) < 0.05 && !standing.bent, "the player should stand, was " + standing);

		// Under slabs without the sneak key, the body is as bent and as low as with it.
		course.fill(START.add(0, 1, -1), START.add(LENGTH, 1, 1), Blocks.stone_slab.getStateFromMeta(8));
		Settings.choose(context, Features.SNEAK_BOX, GameVersion.V26_4_1);
		context.holdKey(settings -> settings.keyBindSneak);
		context.waitTicks(5);
		course.put(START.getX() + 4.5, Course.GROUND, START.getZ() + 0.5, EAST);
		context.waitTicks(5);
		Body sneaking = recorder.next(context, own);
		context.releaseKey(settings -> settings.keyBindSneak);
		context.waitTicks(5);
		Body kept = recorder.next(context, own);
		LOGGER.info("The player's body with the sneak key: {}, and kept from standing without it: {}", sneaking, kept);
		check(sneaking.bent && sneaking.head.yCoord < standing.head.yCoord - 0.1, "the player should be bent while sneaking, was " + sneaking);
		check(kept.bent && kept.head.distanceTo(sneaking.head) < 0.001, "a player without room to stand should look like sneaking " + sneaking
				+ ", was " + kept);
		Settings.choose(context, Features.SNEAK_BOX, GameVersion.VANILLA);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START.add(0, 1, -1), START.add(LENGTH, 1, 1));

		// Crawling, whatever way the player looks.
		Settings.choose(context, Features.POSES, GameVersion.V26_4_1);
		course.fill(START.add(0, 1, -1), START.add(LENGTH, 1, 1), Blocks.glass.getDefaultState());
		course.put(START.getX() + 4.5, Course.GROUND, START.getZ() + 0.5, EAST);
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 40.0F;
			face(client.thePlayer);
		});
		context.waitTicks(1);
		Body turning = recorder.next(context, own);
		context.waitTicks(TURN_TICKS);
		Body crawling = recorder.next(context, own);
		context.tryTakeScreenshot("version-crawling");
		LOGGER.info("The crawling player's body: {}, and before that: {}", crawling, turning);
		checkLying(crawling, 0.0);
		check(turning.head.yCoord > crawling.head.yCoord + 0.1, "the player should lie down over a few ticks, but was at " + turning);
		context.runOnClient(client -> client.thePlayer.rotationPitch = 0.0F);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START.add(0, 1, -1), START.add(LENGTH, 1, 1));

		// Swimming, along the way the player looks.
		course.fill(START.add(0, 0, -1), START.add(LENGTH, 4, 1), Blocks.water.getDefaultState());
		context.waitTicks(TURN_TICKS);
		check(recorder.next(context, own).head.distanceTo(standing.head) < 0.05, "the player should stand up again");
		course.hover(START.getX() + 1.0, Course.GROUND + 3.0, START.getZ() + 0.5, EAST);
		course.drop();
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 30.0F;
			face(client.thePlayer);
		});
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(TURN_TICKS);
		Body swimming = recorder.next(context, own);
		context.tryTakeScreenshot("version-swimming");
		context.releaseKey(settings -> settings.keyBindForward);
		context.releaseKey(settings -> settings.keyBindSprint);
		LOGGER.info("The swimming player's body: {}", swimming);
		checkLying(swimming, -Math.sin(Math.toRadians(30.0)));
		context.runOnClient(client -> client.thePlayer.rotationPitch = 0.0F);
		Settings.choose(context, Features.POSES, GameVersion.VANILLA);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
	}

	/** Checks that the head is east of the feet, by nearly the length of the body, and rises by {@code rise} per block of it. */
	private static void checkLying(final Body body, final double rise) {
		Vec3 along = body.head.subtract(body.feet);
		double length = along.lengthVector();
		check(!body.bent && length > 1.35 && Math.abs(along.zCoord) < 0.05 && along.xCoord > 0.0 && Math.abs(along.yCoord / length - rise) < 0.03,
				"the head should lead east and rise by " + rise + " per block, was " + body);
	}

	/** A player who sneaks, and one who swims and holds the sneak key, in the water the first part left. */
	private static void checkOtherPlayer(final ClientGameTestContext context, final Course course, final Recorder recorder) {
		course.stand(0.5, Course.GROUND, 0.5, WEST);
		context.runOnClient(client -> {
			EntityOtherPlayerMP other = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, OTHER_ID), "Other"));
			client.theWorld.addEntityToWorld(OTHER_ID, other);
			place(other, 0.5, Course.GROUND, 2.5);
			other.setSneaking(true);
		});
		for (GameVersion version : Features.POSES.versions()) {
			Settings.choose(context, Features.POSES, version);
			context.runOnClient(client -> {
				Entity other = client.theWorld.getEntityByID(OTHER_ID);
				other.setSprinting(false);
				place(other, 0.5, Course.GROUND, 2.5);
			});
			context.waitTicks(TURN_TICKS);
			Body sneaking = recorder.next(context, OTHER_ID);
			check(sneaking.bent && sneaking.pose == PlayerPose.CROUCHING, "another sneaking player should be bent, was " + sneaking);
			context.runOnClient(client -> {
				Entity other = client.theWorld.getEntityByID(OTHER_ID);
				place(other, START.getX() + 5.0, Course.GROUND + 1.0, START.getZ() + 0.5);
				face((AbstractClientPlayer) other);
				other.setSprinting(true);
			});
			context.waitTicks(TURN_TICKS);
			Body inWater = recorder.next(context, OTHER_ID);
			LOGGER.info("Another player's body while sneaking: {}, and while sprinting and sneaking under water in {}: {}", sneaking, version.id(),
					inWater);
			if (version == GameVersion.V26_4_1) {
				checkLying(inWater, 0.0);
			} else {
				check(inWater.bent && inWater.head.distanceTo(sneaking.head) < 0.05, "another player under water should look like sneaking "
						+ sneaking + ", was " + inWater);
			}
		}
		Settings.choose(context, Features.POSES, GameVersion.VANILLA);
		context.runOnClient(client -> client.theWorld.removeEntityFromWorld(OTHER_ID));
	}

	/** Turns the body to where the player looks, away from where they were moved from. */
	private static void face(final AbstractClientPlayer player) {
		player.renderYawOffset = player.rotationYaw;
		player.prevRenderYawOffset = player.rotationYaw;
	}

	private static void place(final Entity entity, final double x, final double y, final double z) {
		entity.setPositionAndRotation2(x, y, z, EAST, 0.0F, 1, true);
		entity.setLocationAndAngles(x, y, z, EAST, 0.0F);
		entity.motionY = 0.0;
	}

	/** Poses a model for the player, who swims, at different points of the walking animation. */
	private static void checkLimbs(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.POSES, GameVersion.V26_4_1);
		course.hover(START.getX() + 1.0, Course.GROUND + 3.0, START.getZ() + 0.5, EAST);
		course.drop();
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(TURN_TICKS);
		context.runOnClient(client -> {
			ModelPlayer model = new ModelPlayer(0.0F, false);
			AbstractClientPlayer player = client.thePlayer;
			// How far the left arm is spread, and turned forward, at these points; the right one mirrors it.
			checkLimbs(model, player, 0.0F, 0.0F, 0.0F);
			checkLimbs(model, player, 7.0F, 1.8707964F * (65.0F * 7.0F - 49.0F) / (65.0F * 14.0F - 196.0F), 0.0F);
			checkLimbs(model, player, 13.999F, 1.8707964F, 0.0F);
			checkLimbs(model, player, 18.0F, 1.8707964F / 2.0F, PI / 4.0F);
			checkLimbs(model, player, 24.0F, 0.0F, PI / 4.0F);
			checkLimbs(model, player, 26.0F + 18.0F, 1.8707964F / 2.0F, PI / 4.0F);

			// The arm that swings keeps its own angles, and so does the arm of the first-person view.
			ModelPlayer still = new ModelPlayer(0.0F, false);
			AbstractClientPlayer standing = new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, OTHER_ID), "Other"));
			model.swingProgress = 0.3F;
			still.swingProgress = 0.3F;
			model.setRotationAngles(18.0F, 1.0F, player.ticksExisted + 1.0F, 0.0F, 0.0F, 0.0625F, player);
			still.setRotationAngles(18.0F, 1.0F, player.ticksExisted + 1.0F, 0.0F, 0.0F, 0.0625F, standing);
			check(angles(model.bipedRightArm).equals(angles(still.bipedRightArm)) && !angles(model.bipedLeftArm).equals(angles(still.bipedLeftArm)),
					"only the arm that does not swing should move while swimming, but the right one was " + angles(model.bipedRightArm));
			model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, player);
			still.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, standing);
			check(angles(model.bipedRightArm).equals(angles(still.bipedRightArm)), "the arm of the first-person view should not swim");
		});
		context.releaseKey(settings -> settings.keyBindForward);
		context.releaseKey(settings -> settings.keyBindSprint);
		Settings.choose(context, Features.POSES, GameVersion.VANILLA);
		course.stand(0.5, Course.GROUND, -2.5, EAST);
		course.clear(START.add(0, 0, -1), START.add(LENGTH, 4, 1));
	}

	private static void checkLimbs(final ModelPlayer model, final AbstractClientPlayer player, final float limbSwing, final float spread,
			final float pitch) {
		model.setRotationAngles(limbSwing, 1.0F, player.ticksExisted + 1.0F, 20.0F, 30.0F, 0.0625F, player);
		float leg = 0.3F * (float) Math.cos(limbSwing / 3.0F);
		String limbs = "head " + angles(model.bipedHead) + ", left arm " + angles(model.bipedLeftArm) + ", right arm " + angles(model.bipedRightArm)
				+ ", legs " + model.bipedLeftLeg.rotateAngleX + " " + model.bipedRightLeg.rotateAngleX;
		LOGGER.info("A swimming player's limbs at {}: {}", limbSwing, limbs);
		check(isAngle(model.bipedHead.rotateAngleX, -PI / 4.0F) && isAngle(model.bipedLeftArm.rotateAngleX, pitch)
				&& isAngle(model.bipedRightArm.rotateAngleX, pitch) && isAngle(model.bipedLeftArm.rotateAngleY, PI)
				&& isAngle(model.bipedRightArm.rotateAngleY, PI) && isAngle(model.bipedLeftArm.rotateAngleZ, PI + spread)
				&& isAngle(model.bipedRightArm.rotateAngleZ, PI - spread) && isAngle(model.bipedLeftLeg.rotateAngleX, -leg)
				&& isAngle(model.bipedRightLeg.rotateAngleX, leg), "a swimming player's arms should be spread by " + spread + " and turned by " + pitch
						+ " at " + limbSwing + ", with the legs at " + leg + ", was " + limbs);
		check(angles(model.bipedLeftArmwear).equals(angles(model.bipedLeftArm)) && angles(model.bipedHeadwear).equals(angles(model.bipedHead)),
				"the outer layers should follow the limbs");
	}

	private static boolean isAngle(final float angle, final float expected) {
		return Math.abs(Math.sin(angle) - Math.sin(expected)) < 0.002 && Math.abs(Math.cos(angle) - Math.cos(expected)) < 0.002;
	}

	private static String angles(final ModelRenderer part) {
		return String.format("(%.3f, %.3f, %.3f)", part.rotateAngleX, part.rotateAngleY, part.rotateAngleZ);
	}

	/** Where the model's neck and soles were drawn, from the position the game draws the player at. */
	private static final class Body {
		private final Vec3 head;
		private final Vec3 feet;
		private final boolean bent;
		private final PlayerPose pose;

		private Body(final Matrix4f transform, final boolean bent, final PlayerPose pose) {
			this.head = point(transform, 0.0F);
			this.feet = point(transform, 1.5F);
			this.bent = bent;
			this.pose = pose;
		}

		/** The point {@code down} blocks below the model's neck. */
		private static Vec3 point(final Matrix4f transform, final float down) {
			Vector4f point = Matrix4f.transform(transform, new Vector4f(0.0F, down, 0.0F, 1.0F), null);
			return new Vec3(point.x, point.y, point.z);
		}

		@Override
		public String toString() {
			return this.pose + (this.bent ? ", bent," : "") + " from " + this.feet + " to " + this.head;
		}
	}

	/** A layer of the player's model that draws nothing, but remembers how the model was drawn. */
	private static final class Recorder implements LayerRenderer<AbstractClientPlayer> {
		private final Map<Integer, Body> bodies = new HashMap<>();
		private Matrix4f before;

		private void install(final Minecraft client) {
			for (RenderPlayer renderer : client.getRenderManager().getSkinMap().values()) {
				renderer.addLayer(this);
			}
			MinecraftForge.EVENT_BUS.register(this);
		}

		/** The game offers no way to take a layer away again, so this one stays, but does nothing. */
		private void stop(final Minecraft client) {
			MinecraftForge.EVENT_BUS.unregister(this);
			this.before = null;
		}

		private Body next(final ClientGameTestContext context, final int id) {
			context.runOnClient(client -> this.bodies.remove(id));
			context.waitFor("the player to be drawn", client -> this.bodies.containsKey(id));
			return context.computeOnClient(client -> this.bodies.get(id));
		}

		@SubscribeEvent
		public void onRenderPlayer(final RenderPlayerEvent.Pre event) {
			this.before = modelView();
			this.before.translate(new Vector3f((float) event.x, (float) event.y, (float) event.z));
		}

		@Override
		public void doRenderLayer(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks,
				final float age, final float yaw, final float pitch, final float scale) {
			if (this.before == null) {
				return;
			}
			Matrix4f transform = Matrix4f.mul(Matrix4f.invert(this.before, null), modelView(), null);
			ModelBiped model = ((RenderPlayer) Minecraft.getMinecraft().getRenderManager().<AbstractClientPlayer>getEntityRenderObject(player)).getMainModel();
			// Sneaking lowers the parts of the model before drawing them, as the layers do for themselves.
			if (player.isSneaking()) {
				transform.translate(new Vector3f(0.0F, 0.2F, 0.0F));
			}
			this.bodies.put(player.getEntityId(), new Body(transform, model.isSneak, ((PosedPlayer) player).version$pose()));
		}

		@Override
		public boolean shouldCombineTextures() {
			return false;
		}

		private static Matrix4f modelView() {
			FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(16);
			GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, buffer);
			Matrix4f matrix = new Matrix4f();
			matrix.load(buffer);
			return matrix;
		}
	}
}
