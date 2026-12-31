package com.urntt.version.mixin.mob;

import com.urntt.version.feature.Features;
import com.urntt.version.mob.Footing;
import com.urntt.version.mob.Strafing;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets mobs circle around someone, for {@link Features#SKELETON_FIGHT} ({@code MoveControl.strafe} and {@code tick}). */
@Mixin(EntityMoveHelper.class)
public abstract class StrafingMixin implements Strafing {
	@Unique
	private static final float version$SPEED = 0.25F;

	@Shadow
	protected EntityLiving entity;
	@Shadow
	protected boolean update;

	@Unique
	private boolean version$isStrafing;
	@Unique
	private float version$forward;
	@Unique
	private float version$sideways;

	@Override
	public void version$strafe(final float forward, final float sideways) {
		this.version$isStrafing = true;
		this.version$forward = forward;
		this.version$sideways = sideways;
	}

	@Inject(method = "onUpdateMoveHelper", at = @At("HEAD"), cancellable = true)
	private void version$move(final CallbackInfo info) {
		if (!this.version$isStrafing) {
			return;
		}
		this.version$isStrafing = false;
		this.update = false;
		float speed = version$SPEED * (float) this.entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
		float length = Math.max(MathHelper.sqrt_float(this.version$forward * this.version$forward + this.version$sideways * this.version$sideways), 1.0F);
		float forward = this.version$forward * speed / length;
		float sideways = this.version$sideways * speed / length;
		float sin = MathHelper.sin(this.entity.rotationYaw * (float) Math.PI / 180.0F);
		float cos = MathHelper.cos(this.entity.rotationYaw * (float) Math.PI / 180.0F);
		// 26.4.1 takes forward for east here, too.
		BlockPos next = new BlockPos(this.entity.posX + forward * cos - sideways * sin, this.entity.posY, this.entity.posZ + sideways * cos + forward * sin);
		boolean isSafe = Footing.isSafe(this.entity.worldObj, next);
		this.entity.setAIMoveSpeed(speed);
		this.entity.setMoveForward(isSafe ? this.version$forward : 1.0F);
		this.entity.moveStrafing = isSafe ? this.version$sideways : 0.0F;
		info.cancel();
	}
}
