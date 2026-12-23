package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PlayerCollision;
import com.urntt.version.movement.ResolvedMovement;
import com.urntt.version.movement.SneakEdge;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * {@link Features#COLLISION_ORDER}, {@link Features#STEP_UP}, and {@link Features#SNEAK_EDGE} for players, on both sides: the
 * client moves the local player, and the server moves them again to check the position they report.
 *
 * <p>Vanilla's {@code moveEntity} first shortens a sneaking player's movement towards an edge, then asks the boxes in the
 * way how far it gets, and then steps up. For the first two features, {@link PlayerCollision} works out the result, vanilla
 * gets it from {@link ResolvedMovement}, and does not step up again.
 */
@Mixin(Entity.class)
public abstract class PlayerCollisionMixin {
	private static final String BOXES = "Lnet/minecraft/world/World;getCollidingBoundingBoxes(Lnet/minecraft/entity/Entity;"
			+ "Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;";

	@Unique
	private boolean version$resolved;

	/** Whether a sneaking player is held on edges; vanilla only does so on the ground. */
	@Redirect(method = "moveEntity",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;onGround:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private boolean version$heldOnEdges(final Entity self, final double x, final double y, final double z) {
		return version$hasNewerEdges(self) && self.isSneaking() ? SneakEdge.holds((EntityPlayer) self, y) : self.onGround;
	}

	/** The ground under the place the player would get to; vanilla looks for it with the whole box one block lower. */
	@Redirect(method = "moveEntity", at = @At(value = "INVOKE", target = BOXES),
			slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/util/AxisAlignedBB;addCoord(DDD)Lnet/minecraft/util/AxisAlignedBB;",
					ordinal = 0)))
	private List<AxisAlignedBB> version$ground(final World world, final Entity self, final AxisAlignedBB lowered) {
		if (!version$hasNewerEdges(self)) {
			return world.getCollidingBoundingBoxes(self, lowered);
		}
		AxisAlignedBB box = self.getEntityBoundingBox();
		return SneakEdge.ground((EntityPlayer) self, lowered.minX - box.minX, lowered.minZ - box.minZ, self.stepHeight);
	}

	/** The boxes in the way of the plain movement. The movement is what the sneaking rule left of it by now. */
	@Redirect(method = "moveEntity", at = @At(value = "INVOKE", target = BOXES, ordinal = 3))
	private List<AxisAlignedBB> version$collide(final World world, final Entity self, final AxisAlignedBB reach, final double x,
			final double y, final double z) {
		List<AxisAlignedBB> colliders = world.getCollidingBoundingBoxes(self, reach);
		this.version$resolved = PlayerCollision.applies(self);
		return this.version$resolved
				? ResolvedMovement.to(PlayerCollision.collide(self, new Vec3(x, y, z), colliders)) : colliders;
	}

	@Redirect(method = "moveEntity",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;stepHeight:F", opcode = Opcodes.GETFIELD, ordinal = 0))
	private float version$stepHeight(final Entity self) {
		return this.version$resolved ? 0.0F : self.stepHeight;
	}

	@Unique
	private static boolean version$hasNewerEdges(final Entity entity) {
		return entity instanceof EntityPlayer && VersionRules.version(Features.SNEAK_EDGE, entity) == GameVersion.V26_4_1;
	}
}
