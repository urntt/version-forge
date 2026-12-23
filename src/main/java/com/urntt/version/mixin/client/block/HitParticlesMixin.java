package com.urntt.version.mixin.client.block;

import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import net.minecraft.block.Block;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The particles of a block that is being mined come from the sides of its outline, for {@link BlockShapes}. */
@Mixin(EffectRenderer.class)
public abstract class HitParticlesMixin {
	@Shadow
	protected World worldObj;

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMinX()D"))
	private double version$minX(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMinX() : outline.minX;
	}

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMinY()D"))
	private double version$minY(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMinY() : outline.minY;
	}

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMinZ()D"))
	private double version$minZ(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMinZ() : outline.minZ;
	}

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMaxX()D"))
	private double version$maxX(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMaxX() : outline.maxX;
	}

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMaxY()D"))
	private double version$maxY(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMaxY() : outline.maxY;
	}

	@Redirect(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getBlockBoundsMaxZ()D"))
	private double version$maxZ(final Block block, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB outline = this.version$outline(pos);
		return outline == null ? block.getBlockBoundsMaxZ() : outline.maxZ;
	}

	@Unique
	private AxisAlignedBB version$outline(final BlockPos pos) {
		BlockShape shape = BlockShapes.outline(this.worldObj, pos, this.worldObj.getBlockState(pos));
		return shape == null ? null : shape.bounds();
	}
}
