package com.urntt.version.client.movement;

import com.urntt.version.movement.PlayerPose;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/**
 * How swimming and crawling players look in 26.4.1: the body lies ({@code AvatarRenderer.setupRotations}), and the arms and
 * legs move ({@code HumanoidModel.setupSwimAnimation}).
 */
public final class SwimmingModel {
	private static final float PI = (float) Math.PI;
	private static final float HEAD_PITCH = -PI / 4.0F;
	/** The strokes of the arms repeat after this much of the walking animation, and consist of three parts. */
	private static final float STROKE = 26.0F;
	private static final float SPREADING_END = 14.0F;
	private static final float PULLING_END = 22.0F;
	/** How far the arms spread to the sides. */
	private static final float SPREAD = 1.8707964F;
	private static final float LEG_SWING = 0.3F;
	private static final float LEG_SPEED = 0.33333334F;

	private SwimmingModel() {
	}

	/** Lays the body down, in the frame of a standing player who looks south. */
	public static void lay(final EntityPlayer player, final float partialTicks) {
		float amount = ((PosedPlayer) player).version$swimAmount(partialTicks);
		if (amount <= 0.0F) {
			return;
		}
		// Under water, the body follows the way the player looks up or down.
		float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
		float lying = player.isInWater() ? -90.0F - pitch : -90.0F;
		GlStateManager.rotate(lying * amount, 1.0F, 0.0F, 0.0F);
		if (((PosedPlayer) player).version$pose() == PlayerPose.SWIMMING) {
			GlStateManager.translate(0.0F, -1.0F, 0.3F);
		}
	}

	/** Moves the arms, legs, and head of a model that is posed for a standing player. {@code swingsLeft} tells of an attack. */
	public static void pose(final ModelBiped model, final EntityPlayer player, final float limbSwing, final float partialTicks,
			final boolean swingsLeft) {
		float amount = ((PosedPlayer) player).version$swimAmount(partialTicks);
		if (amount <= 0.0F) {
			return;
		}
		model.bipedHead.rotateAngleX = turn(amount, model.bipedHead.rotateAngleX, HEAD_PITCH);
		if (player.getItemInUseCount() <= 0) {
			// An arm that swings keeps doing so.
			poseArms(model, limbSwing % STROKE, swingsLeft ? 0.0F : amount, model.swingProgress > 0.0F ? 0.0F : amount);
		}
		model.bipedLeftLeg.rotateAngleX = move(amount, model.bipedLeftLeg.rotateAngleX,
				LEG_SWING * MathHelper.cos(limbSwing * LEG_SPEED + PI));
		model.bipedRightLeg.rotateAngleX = move(amount, model.bipedRightLeg.rotateAngleX, LEG_SWING * MathHelper.cos(limbSwing * LEG_SPEED));
	}

	private static void poseArms(final ModelBiped model, final float stroke, final float left, final float right) {
		float pitch;
		float leftRoll;
		float rightRoll;
		if (stroke < SPREADING_END) {
			float spread = SPREAD * spreading(stroke) / spreading(SPREADING_END);
			pitch = 0.0F;
			leftRoll = PI + spread;
			rightRoll = PI - spread;
		} else if (stroke < PULLING_END) {
			float progress = (stroke - SPREADING_END) / (PULLING_END - SPREADING_END);
			pitch = PI / 2.0F * progress;
			leftRoll = PI + SPREAD * (1.0F - progress);
			rightRoll = PI - SPREAD * (1.0F - progress);
		} else {
			float progress = (stroke - PULLING_END) / (STROKE - PULLING_END);
			pitch = PI / 2.0F * (1.0F - progress);
			leftRoll = PI;
			rightRoll = PI;
		}
		turn(model.bipedLeftArm, left, pitch, leftRoll);
		// The right arm moves there without taking the shorter way around.
		model.bipedRightArm.rotateAngleX = move(right, model.bipedRightArm.rotateAngleX, pitch);
		model.bipedRightArm.rotateAngleY = move(right, model.bipedRightArm.rotateAngleY, PI);
		model.bipedRightArm.rotateAngleZ = move(right, model.bipedRightArm.rotateAngleZ, rightRoll);
	}

	private static void turn(final ModelRenderer part, final float amount, final float pitch, final float roll) {
		part.rotateAngleX = turn(amount, part.rotateAngleX, pitch);
		part.rotateAngleY = turn(amount, part.rotateAngleY, PI);
		part.rotateAngleZ = turn(amount, part.rotateAngleZ, roll);
	}

	private static float spreading(final float stroke) {
		return -65.0F * stroke + stroke * stroke;
	}

	private static float move(final float amount, final float from, final float to) {
		return from + (to - from) * amount;
	}

	/** Moves an angle towards another one, the shorter way around. */
	private static float turn(final float amount, final float from, final float to) {
		float way = (to - from) % (2.0F * PI);
		if (way < -PI) {
			way += 2.0F * PI;
		} else if (way >= PI) {
			way -= 2.0F * PI;
		}
		return from + way * amount;
	}
}
