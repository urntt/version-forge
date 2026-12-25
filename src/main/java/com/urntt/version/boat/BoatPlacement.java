package com.urntt.version.boat;

import com.urntt.version.movement.FluidContact;
import com.urntt.version.water.Waterlogging;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Where players and dispensers put newer boats: right where the player looks and facing away from them ({@code BoatItem.use}). */
public final class BoatPlacement {
	private static final double REACH = 4.5;
	private static final double CREATIVE_REACH = 5.0;
	/** How far apart the points are at which the way to the target is searched for fluids. */
	private static final double STEP = 0.02;
	private static final double DISPENSER_EDGE = 0.5625;
	private static final double DISPENSER_HEIGHT = 1.125F;

	private BoatPlacement() {
	}

	/** Uses a boat in the hand, on both sides. */
	public static void use(final ItemStack stack, final World world, final EntityPlayer player) {
		Vec3 eyes = new Vec3(player.posX, player.posY + player.getEyeHeight(), player.posZ);
		double reach = player.capabilities.isCreativeMode ? CREATIVE_REACH : REACH;
		Vec3 look = player.getLook(1.0F);
		Vec3 place = target(world, eyes, eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach));
		if (place == null || isInEntity(player, eyes, look)) {
			return;
		}
		EntityBoat boat = create(world, place, player.rotationYaw);
		if (!world.getCollidingBoundingBoxes(boat, boat.getEntityBoundingBox()).isEmpty()) {
			return;
		}
		if (!world.isRemote) {
			world.spawnEntityInWorld(boat);
		}
		if (!player.capabilities.isCreativeMode) {
			stack.stackSize--;
		}
		player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(stack.getItem())]);
	}

	private static EntityBoat create(final World world, final Vec3 place, final float yaw) {
		EntityBoat boat = new EntityBoat(world, place.xCoord, place.yCoord, place.zCoord);
		Boats.head(boat, yaw);
		return boat;
	}

	/** Whether the player looks out of an entity that could be clicked. */
	private static boolean isInEntity(final EntityPlayer player, final Vec3 eyes, final Vec3 look) {
		double range = CREATIVE_REACH;
		List<Entity> near = player.worldObj.getEntitiesWithinAABBExcludingEntity(player, player.getEntityBoundingBox()
				.addCoord(look.xCoord * range, look.yCoord * range, look.zCoord * range).expand(1.0, 1.0, 1.0));
		return near.stream().anyMatch(entity -> entity.canBeCollidedWith() && entity.getEntityBoundingBox().isVecInside(eyes));
	}

	/** Where the way from {@code eyes} to {@code end} first meets a block or the surface of a fluid, or {@code null}. */
	private static Vec3 target(final World world, final Vec3 eyes, final Vec3 end) {
		MovingObjectPosition block = world.rayTraceBlocks(eyes, end, false);
		boolean hits = block != null && block.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
		Vec3 last = hits ? block.hitVec : end;
		Vec3 way = last.subtract(eyes);
		double length = way.lengthVector();
		BlockPos searched = null;
		for (double distance = 0.0; distance <= length; distance += STEP) {
			BlockPos pos = new BlockPos(eyes.xCoord + way.xCoord * distance / length, eyes.yCoord + way.yCoord * distance / length,
					eyes.zCoord + way.zCoord * distance / length);
			if (!pos.equals(searched)) {
				searched = pos;
				Vec3 surface = surface(world, pos, eyes, last);
				if (surface != null) {
					return surface;
				}
			}
		}
		return hits ? last : null;
	}

	private static Vec3 surface(final World world, final BlockPos pos, final Vec3 start, final Vec3 end) {
		IBlockState state = world.getBlockState(pos);
		Material fluid = state.getBlock().getMaterial();
		if (!fluid.isLiquid()) {
			return null;
		}
		AxisAlignedBB box = new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0,
				pos.getY() + FluidContact.height(world, pos, state, fluid), pos.getZ() + 1.0);
		if (box.isVecInside(start)) {
			return start;
		}
		MovingObjectPosition hit = box.calculateIntercept(start, end);
		return hit == null ? null : hit.hitVec;
	}

	/** Lets dispensers put newer boats in front of them. */
	public static void registerDispenser() {
		IBehaviorDispenseItem older = BlockDispenser.dispenseBehaviorRegistry.getObject(Items.boat);
		IBehaviorDispenseItem newer = new BehaviorDefaultDispenseItem() {
			@Override
			protected ItemStack dispenseStack(final IBlockSource source, final ItemStack stack) {
				launch(source);
				stack.splitStack(1);
				return stack;
			}
		};
		BlockDispenser.dispenseBehaviorRegistry.putObject(Items.boat,
				(source, stack) -> (Boats.isNewer(source.getWorld()) && isAtWater(source) ? newer : older).dispense(source, stack));
	}

	private static EnumFacing facing(final IBlockSource source) {
		return BlockDispenser.getFacing(source.getBlockMetadata());
	}

	private static boolean isWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos).getBlock().getMaterial() == Material.water;
	}

	/** Elsewhere, a dispenser drops the item in both versions. */
	private static boolean isAtWater(final IBlockSource source) {
		World world = source.getWorld();
		BlockPos front = source.getBlockPos().offset(facing(source));
		Block block = world.getBlockState(front).getBlock();
		return isWater(world, front) || block.getMaterial() == Material.air && isWater(world, front.down());
	}

	private static void launch(final IBlockSource source) {
		World world = source.getWorld();
		EnumFacing facing = facing(source);
		double distance = DISPENSER_EDGE + Boats.WIDTH / 2.0;
		double rise = isWater(world, source.getBlockPos().offset(facing)) ? 1.0 : 0.0;
		Vec3 place = new Vec3(source.getX() + facing.getFrontOffsetX() * distance,
				source.getY() + facing.getFrontOffsetY() * DISPENSER_HEIGHT + rise, source.getZ() + facing.getFrontOffsetZ() * distance);
		// The index is -1 for those that point up or down, whose boats face east.
		world.spawnEntityInWorld(create(world, place, (facing.getHorizontalIndex() & 3) * 90.0F));
	}
}
