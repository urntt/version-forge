package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.MovedPlayer;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * How the local player moves on the ground and on ladders, against {@code EntityLivingBase.moveEntityWithHeading}.
 *
 * <ul>
 *   <li>{@link Features#MOVEMENT_BLOCK}: vanilla takes the slipperiness of the block below the center of the player, 26.4.1
 *       that of the block that holds the player up.</li>
 *   <li>{@link Features#LADDER_JUMP}: vanilla climbs a ladder when the player is stopped by something; in 26.4.1 holding jump
 *       is enough ({@code LivingEntity.handleRelativeFrictionAndCalculateMovement}).</li>
 * </ul>
 */
@Mixin(EntityLivingBase.class)
public abstract class GroundMovementMixin {
	@Shadow
	protected boolean isJumping;

	/** Vanilla only looks at blocks for their slipperiness here, once for the push and once for the friction. */
	@ModifyArg(method = "moveEntityWithHeading", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private BlockPos version$slipperyBlock(final BlockPos below) {
		return this instanceof MovedPlayer && VersionRules.client(Features.MOVEMENT_BLOCK) == GameVersion.V26_4_1
				? ((MovedPlayer) this).version$supportingBlock().affecting((EntityLivingBase) (Object) this) : below;
	}

	@Redirect(method = "moveEntityWithHeading", at = @At(value = "FIELD",
			target = "Lnet/minecraft/entity/EntityLivingBase;isCollidedHorizontally:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private boolean version$climb(final EntityLivingBase self) {
		return self.isCollidedHorizontally || this.isJumping && this instanceof MovedPlayer
				&& VersionRules.client(Features.LADDER_JUMP) == GameVersion.V26_4_1;
	}
}
