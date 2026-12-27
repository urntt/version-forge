package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ARROW_WATER}, {@link Features#PUNCH_RESISTANCE}, and where arrows are inside a block of {@link BlockShapes}. */
@Mixin(EntityArrow.class)
public abstract class ArrowMixin {
	/** What an arrow of 1.7.10 keeps of its speed in each tick in water. */
	@Unique
	private static final float version$OLDER_DRAG = 0.8F;

	@ModifyConstant(method = "onUpdate", constant = @Constant(floatValue = 0.6F))
	private float version$dragInWater(final float vanilla) {
		return VersionRules.version(Features.ARROW_WATER, (EntityArrow) (Object) this) == GameVersion.V1_7_10
				? version$OLDER_DRAG : vanilla;
	}

	/** The push of a bow's Punch ({@code AbstractArrow.doKnockback}). */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
	private void version$punch(final Entity target, final double x, final double y, final double z) {
		double part = 1.0;
		if (target instanceof EntityLivingBase && VersionRules.version(Features.PUNCH_RESISTANCE, target) == GameVersion.V26_4_1) {
			part -= ((EntityLivingBase) target).getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue();
		}
		// Whoever resists all of it is not lifted either.
		if (part > 0.0) {
			target.addVelocity(x * part, y, z * part);
		}
	}

	/** Vanilla asks this to find out whether the arrow is inside the block it is at. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getCollisionBoundingBox(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Lnet/minecraft/util/AxisAlignedBB;"))
	private AxisAlignedBB version$boxAround(final Block block, final World world, final BlockPos pos, final IBlockState state) {
		EntityArrow arrow = (EntityArrow) (Object) this;
		BlockShape shape = BlockShapes.collision(world, pos, state, arrow);
		return shape == null ? block.getCollisionBoundingBox(world, pos, state) : shape.boxAt(pos, arrow.getPositionVector());
	}
}
