package com.urntt.version.mixin.block;

import com.urntt.version.block.Aim;
import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import com.urntt.version.water.Waterlogging;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where the world asks blocks what entities collide with, and what looks and projectiles hit, for {@link BlockShapes}. */
@Mixin(World.class)
public abstract class WorldShapesMixin {
	@Redirect(method = {"getCollidingBoundingBoxes", "getCollisionBoxes"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;addCollisionBoxesToList(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/AxisAlignedBB;Ljava/util/List;Lnet/minecraft/entity/Entity;)V"))
	private void version$collide(final Block block, final World world, final BlockPos pos, final IBlockState state, final AxisAlignedBB area,
			final List<AxisAlignedBB> collisions, final Entity entity) {
		BlockShape shape = BlockShapes.collision(world, pos, state, entity);
		if (shape == null) {
			block.addCollisionBoxesToList(world, pos, state, area, collisions, entity);
		} else {
			shape.addCollisions(pos, area, collisions);
		}
	}

	@Redirect(method = "rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;ZZZ)Lnet/minecraft/util/MovingObjectPosition;",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/block/Block;collisionRayTrace(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;)Lnet/minecraft/util/MovingObjectPosition;"))
	private MovingObjectPosition version$hit(final Block block, final World world, final BlockPos pos, final Vec3 start, final Vec3 end,
			final Vec3 from, final Vec3 to, final boolean hitsFluids, final boolean needsCollision, final boolean returnsMiss) {
		BlockShape shape = BlockShapes.hit(world, pos, world.getBlockState(pos), Aim.isAim());
		MovingObjectPosition hit = shape == null ? block.collisionRayTrace(world, pos, start, end) : shape.clip(pos, start, end);
		return hitsFluids ? Waterlogging.hit(world, pos, start, end, hit) : hit;
	}
}
