package com.urntt.version.mixin.movement;

import com.urntt.version.feature.Features;
import com.urntt.version.movement.BlockPath;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BLOCK_PATH} for players, on both sides: the client moves the local player, and the server moves them again to
 * check the position they report.
 */
@Mixin(Entity.class)
public abstract class BlockPathMixin {
	/** The box before a movement that {@link BlockPath} applies to. */
	@Unique
	private AxisAlignedBB version$startOfMove;
	@Unique
	private double version$wantedX;
	@Unique
	private double version$wantedZ;

	@Inject(method = "moveEntity", at = @At("HEAD"))
	private void version$startMove(final double x, final double y, final double z, final CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (BlockPath.applies(self)) {
			this.version$startOfMove = self.getEntityBoundingBox();
			this.version$wantedX = x;
			this.version$wantedZ = z;
		}
	}

	@Shadow
	protected abstract void doBlockCollisions();

	@Redirect(method = "moveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;doBlockCollisions()V"))
	private void version$touchBlocks(final Entity self) {
		AxisAlignedBB start = this.version$startOfMove;
		this.version$startOfMove = null;
		if (start == null) {
			this.doBlockCollisions();
		} else {
			new BlockPath(self, start, this.version$wantedX, this.version$wantedZ).touch();
		}
	}
}
