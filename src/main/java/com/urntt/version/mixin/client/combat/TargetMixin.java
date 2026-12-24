package com.urntt.version.mixin.client.combat;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.urntt.version.VersionRules;
import com.urntt.version.boat.Boats;
import com.urntt.version.client.combat.TargetReach;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** What the player aims at; see {@link TargetReach}. */
@Mixin(EntityRenderer.class)
public abstract class TargetMixin {
	@Shadow
	private Minecraft mc;

	/** Vanilla only leaves out what the player rides on. */
	@Redirect(method = "getMouseOver", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/WorldClient;getEntitiesInAABBexcluding(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;Lcom/google/common/base/Predicate;)Ljava/util/List;"))
	private List<Entity> version$leaveOutBoat(final WorldClient world, final Entity viewer, final AxisAlignedBB area,
			final Predicate<Entity> filter) {
		return world.getEntitiesInAABBexcluding(viewer, area, Boats.of(viewer) == null ? filter
				: Predicates.and(filter, entity -> !Boats.share(viewer, entity)));
	}

	@Redirect(method = "getMouseOver", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getCollisionBorderSize()F"))
	private float version$margin(final Entity entity) {
		return TargetReach.margin(entity);
	}

	@ModifyConstant(method = "getMouseOver", constant = @Constant(doubleValue = 6.0))
	private double version$creativeReach(final double vanilla) {
		return TargetReach.creative(vanilla);
	}

	/** The first distance is that of the block. */
	@Redirect(method = "getMouseOver", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Vec3;distanceTo(Lnet/minecraft/util/Vec3;)D", ordinal = 0))
	private double version$reachToBlock(final Vec3 block, final Vec3 eyes) {
		return TargetReach.toBlock(this.mc.objectMouseOver, eyes, this.mc.playerController.extendedReach());
	}

	/**
	 * {@link Features#TARGET_BEHIND}: an entity out of reach is in front of everything else. 1.7.10 only looked for entities
	 * within reach, so whatever block the player aims at stays the target.
	 */
	@Redirect(method = "getMouseOver", at = @At(value = "NEW",
			target = "(Lnet/minecraft/util/MovingObjectPosition$MovingObjectType;Lnet/minecraft/util/Vec3;Lnet/minecraft/util/EnumFacing;Lnet/minecraft/util/BlockPos;)Lnet/minecraft/util/MovingObjectPosition;"))
	private MovingObjectPosition version$hidden(final MovingObjectPosition.MovingObjectType type, final Vec3 position, final EnumFacing side,
			final BlockPos block) {
		return VersionRules.client(Features.TARGET_BEHIND) == GameVersion.V1_7_10 ? this.mc.objectMouseOver
				: new MovingObjectPosition(type, position, side, block);
	}
}
