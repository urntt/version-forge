package com.urntt.version.client.hand;

import com.urntt.version.client.animation.HeldItems;
import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/**
 * The arms of players seen from outside. 1.8.9's model already holds something in the left one if told so, but only blocks,
 * aims, and swings with the right one ({@code HumanoidModel.setupAnim}).
 */
public final class ArmPoses {
	private static final float PI = (float) Math.PI;
	/** What the model calls an arm with nothing, with an item, and one that blocks. */
	private static final int EMPTY = 0;
	private static final int ITEM = 1;
	private static final int BLOCK = 3;
	private static final float BLOCKING_TURN = PI / 6.0F;
	/** How far the arms of a bow turn with the hand that holds it. */
	private static final float AIMING_TURN = 0.4F;
	private static final float SHOULDER = 5.0F;

	private ArmPoses() {
	}

	/** Tells the model what is in the hands, after 1.8.9 told it about the right one. */
	public static void hold(final ModelPlayer model, final AbstractClientPlayer player) {
		if (DrawnHand.map() == DrawnHand.HeldMap.IN_BOTH_HANDS) {
			return;
		}
		if (DrawnHand.map() == DrawnHand.HeldMap.IN_ONE_HAND) {
			model.heldItemRight = EMPTY;
			model.heldItemLeft = EMPTY;
			return;
		}
		boolean isLeftHanded = Hands.isLeftHanded(player);
		ItemStack offhand = Hands.offhand(player);
		if (player.isSpectator() || !isLeftHanded && offhand == null) {
			return;
		}
		ItemStack main = player.inventory.getCurrentItem();
		boolean isUsing = player.getItemInUseCount() > 0;
		boolean usesOffhand = ((TwoHandedPlayer) player).version$usesOffhand();
		int mainPose = pose(main, isUsing && !usesOffhand);
		int offhandPose = pose(offhand, isUsing && usesOffhand);
		model.heldItemRight = isLeftHanded ? offhandPose : mainPose;
		model.heldItemLeft = isLeftHanded ? mainPose : offhandPose;
		ItemStack used = usesOffhand ? offhand : main;
		model.aimedBow = isUsing && used != null && used.getItemUseAction() == EnumAction.BOW;
	}

	private static int pose(final ItemStack stack, final boolean isUsed) {
		return stack == null ? EMPTY : isUsed && stack.getItemUseAction() == EnumAction.BLOCK ? BLOCK : ITEM;
	}

	/**
	 * Moves the arms of a model that 1.8.9 has posed.
	 *
	 * @param leftSwing how far the left arm swings, which the model does not know
	 */
	public static void finish(final ModelBiped model, final EntityPlayer player, final float leftSwing) {
		if (leftSwing > 0.0F) {
			swingLeft(model, leftSwing);
		}
		if (model.heldItemLeft == BLOCK) {
			model.bipedLeftArm.rotateAngleX += HeldItems.blockingRaise(model.bipedHead.rotateAngleX);
			model.bipedLeftArm.rotateAngleY += HeldItems.blockingTurn(BLOCKING_TURN, model.bipedHead.rotateAngleY);
		}
		if (model.aimedBow && Hands.usesLeft(player)) {
			model.bipedRightArm.rotateAngleY -= AIMING_TURN;
			model.bipedLeftArm.rotateAngleY -= AIMING_TURN;
		}
	}

	/** {@code HumanoidModel.setupAttackAnimation}. */
	private static void swingLeft(final ModelBiped model, final float swing) {
		float turn = -MathHelper.sin(MathHelper.sqrt_float(swing) * PI * 2.0F) * 0.2F;
		model.bipedBody.rotateAngleY = turn;
		model.bipedRightArm.rotationPointZ = MathHelper.sin(turn) * SHOULDER;
		model.bipedRightArm.rotationPointX = -MathHelper.cos(turn) * SHOULDER;
		model.bipedLeftArm.rotationPointZ = -MathHelper.sin(turn) * SHOULDER;
		model.bipedLeftArm.rotationPointX = MathHelper.cos(turn) * SHOULDER;
		if (model.aimedBow) {
			// As for a swing of the right arm, the bow holds the arms.
			return;
		}
		float rest = (1.0F - swing) * (1.0F - swing);
		float raise = MathHelper.sin((1.0F - rest * rest) * PI) * 1.2F
				+ MathHelper.sin(swing * PI) * -(model.bipedHead.rotateAngleX - 0.7F) * 0.75F;
		model.bipedRightArm.rotateAngleY += turn;
		model.bipedLeftArm.rotateAngleY += turn * 3.0F;
		model.bipedLeftArm.rotateAngleX += turn - raise;
		model.bipedLeftArm.rotateAngleZ += MathHelper.sin(swing * PI) * -0.4F;
	}

	/** Lets 1.8.9 draw the item of a left hand as if that was the right one, in a mirrored view. {@link #endHand} ends it. */
	public static void startHand(final ModelBiped model) {
		if (DrawnHand.isLeft()) {
			GlStateManager.pushMatrix();
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
			mirrorArms(model);
		}
	}

	public static void endHand(final ModelBiped model) {
		if (DrawnHand.isLeft()) {
			mirrorArms(model);
			GlStateManager.popMatrix();
		}
	}

	/** Gives each arm the mirrored pose of the other. Doing it twice changes nothing. */
	private static void mirrorArms(final ModelBiped model) {
		ModelRenderer right = model.bipedRightArm;
		ModelRenderer left = model.bipedLeftArm;
		float x = right.rotationPointX;
		float y = right.rotationPointY;
		float z = right.rotationPointZ;
		float angleX = right.rotateAngleX;
		float angleY = right.rotateAngleY;
		float angleZ = right.rotateAngleZ;
		place(right, left.rotationPointX, left.rotationPointY, left.rotationPointZ, left.rotateAngleX, left.rotateAngleY, left.rotateAngleZ);
		place(left, x, y, z, angleX, angleY, angleZ);
	}

	private static void place(final ModelRenderer arm, final float x, final float y, final float z, final float angleX, final float angleY,
			final float angleZ) {
		arm.rotationPointX = -x;
		arm.rotationPointY = y;
		arm.rotationPointZ = z;
		arm.rotateAngleX = angleX;
		arm.rotateAngleY = -angleY;
		arm.rotateAngleZ = -angleZ;
	}
}
