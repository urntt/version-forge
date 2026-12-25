package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.combat.PlayerConnectionAccessor;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@link Features#WATER_FALL}: whether a player's last movement went through water, as 26.4.1 finds out ({@code
 * ServerPlayer.fallDamageResettingHack}, {@code Entity.collidedWithFluid}).
 */
public final class WaterPath {
	private WaterPath() {
	}

	/**
	 * Whether the water {@code player} passed since their last movement packet takes away their fall. They have to be where
	 * the new one put them.
	 */
	public static boolean endsFall(final EntityPlayerMP player) {
		if (VersionRules.server(Features.WATER_FALL) != GameVersion.V26_4_1) {
			return false;
		}
		PlayerConnectionAccessor connection = (PlayerConnectionAccessor) player.playerNetServerHandler;
		Vec3 from = new Vec3(connection.version$lastX(), connection.version$lastY(), connection.version$lastZ());
		World world = player.worldObj;
		AxisAlignedBB end = player.getEntityBoundingBox();
		Vec3 movement = new Vec3(player.posX - from.xCoord, player.posY - from.yCoord, player.posZ - from.zCoord);
		AxisAlignedBB path = end.addCoord(-movement.xCoord, -movement.yCoord, -movement.zCoord);
		BlockPos first = new BlockPos(path.minX, path.minY, path.minZ);
		BlockPos last = new BlockPos(path.maxX, path.maxY, path.maxZ);
		if (!world.isAreaLoaded(first, last)) {
			return false;
		}
		for (BlockPos pos : BlockPos.getAllInBox(first, last)) {
			IBlockState state = Waterlogging.fluidAt(world, pos);
			if (state.getBlock().getMaterial() == Material.water
					&& passes(end, movement, pos, FluidContact.height(world, pos, state, Material.water))) {
				return true;
			}
		}
		return false;
	}

	/** Whether a box that ends as {@code end} after {@code movement} touches the water of {@code height} at {@code pos}. */
	private static boolean passes(final AxisAlignedBB end, final Vec3 movement, final BlockPos pos, final double height) {
		double halfWidth = (end.maxX - end.minX) / 2.0;
		double halfHeight = (end.maxY - end.minY) / 2.0;
		double halfDepth = (end.maxZ - end.minZ) / 2.0;
		Vec3 middle = new Vec3(end.minX + halfWidth, end.minY + halfHeight, end.minZ + halfDepth);
		// Where the middle of the box is while the box touches the water.
		AxisAlignedBB water = new AxisAlignedBB(pos.getX() - halfWidth, pos.getY() - halfHeight, pos.getZ() - halfDepth,
				pos.getX() + 1.0 + halfWidth, pos.getY() + height + halfHeight, pos.getZ() + 1.0 + halfDepth);
		return water.isVecInside(middle) || water.calculateIntercept(middle.subtract(movement), middle) != null;
	}
}
