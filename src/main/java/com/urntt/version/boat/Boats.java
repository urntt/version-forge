package com.urntt.version.boat;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.FluidContact;
import com.urntt.version.water.Waterlogging;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@link Features#BOATS}: who sits where in a newer boat, and how they get in and out of it ({@code AbstractBoat}).
 *
 * <p>An entity of 1.8.9 carries one other, so the second passenger rides on the first one. The game, its packets, and its
 * saved worlds know that, and only the second seat is the mod's. Players without the mod see the second passenger on the
 * first one's head.
 */
public final class Boats {
	public static final float WIDTH = 1.375F;
	public static final float HEIGHT = 0.5625F;
	/** A boat of 1.8.9 points where its right side is. */
	private static final float HEADING = 90.0F;
	private static final double FRONT_SEAT = 0.2F;
	private static final double BACK_SEAT = -0.6F;
	/** How much farther in front animals sit if there are two. */
	private static final double ANIMAL_SEAT = 0.2F;
	/** How far players can look to the side. */
	private static final float WIDEST_LOOK = 105.0F;
	/** How far mobs can turn their heads. */
	private static final float WIDEST_HEAD_TURN = 75.0F;
	private static final float RADIANS = (float) (Math.PI / 180.0);

	private Boats() {
	}

	/** Whether the boats of {@code world} are newer ones. A client has to do as the server does. */
	public static boolean isNewer(final World world) {
		return world.isRemote ? VersionMod.proxy.isServers(Features.BOATS, GameVersion.V26_4_1)
				: VersionRules.server(Features.BOATS) == GameVersion.V26_4_1;
	}

	/** The newer boat that {@code passenger} sits in, or {@code null}. */
	public static EntityBoat of(final Entity passenger) {
		Entity carrier = passenger.ridingEntity;
		if (carrier == null) {
			return null;
		}
		Entity boat = carrier instanceof EntityBoat ? carrier : carrier.ridingEntity;
		return boat instanceof EntityBoat && isNewer(boat.worldObj) ? (EntityBoat) boat : null;
	}

	/** What {@code passenger} rides in the newer game's eyes, or {@code null}. */
	public static Entity vehicle(final Entity passenger) {
		EntityBoat boat = of(passenger);
		return boat == null ? passenger.ridingEntity : boat;
	}

	/** Whether both are the same newer boat or sit in it. */
	public static boolean share(final Entity one, final Entity other) {
		EntityBoat boat = one instanceof EntityBoat ? (EntityBoat) one : of(one);
		return boat != null && (other == boat || of(other) == boat) && isNewer(boat.worldObj);
	}

	/** Whether {@code passenger} is not in the water that their boat floats in. */
	public static boolean keepDry(final Entity passenger) {
		EntityBoat boat = of(passenger);
		return boat != null && !RowedBoat.of(boat).isUnderWater();
	}

	/** Where the front of {@code boat} points, as the yaw of a player who looks there. */
	public static float heading(final EntityBoat boat) {
		return boat.rotationYaw + HEADING;
	}

	/** Turns {@code boat} to where a player with {@code yaw} looks. */
	public static void head(final EntityBoat boat, final float yaw) {
		boat.rotationYaw = yaw - HEADING;
		boat.prevRotationYaw = boat.rotationYaw;
	}

	private static Entity second(final EntityBoat boat) {
		return boat.riddenByEntity == null ? null : boat.riddenByEntity.riddenByEntity;
	}

	/** Who rides {@code vehicle} in the newer game's eyes. The game itself knows the second one in a boat as the first one's rider. */
	public static List<Entity> passengers(final Entity vehicle) {
		if (vehicle instanceof EntityBoat && isNewer(vehicle.worldObj)) {
			return Stream.of(vehicle.riddenByEntity, second((EntityBoat) vehicle)).filter(Objects::nonNull).collect(Collectors.toList());
		}
		EntityBoat boat = of(vehicle);
		return vehicle.riddenByEntity == null || boat != null && boat.riddenByEntity == vehicle ? Collections.emptyList()
				: Collections.singletonList(vehicle.riddenByEntity);
	}

	/** Seats {@code passenger} in {@code boat} on the server. Answers with whether there was room. */
	public static boolean enter(final Entity passenger, final EntityBoat boat) {
		Entity first = boat.riddenByEntity;
		if (of(passenger) == boat || second(boat) != null || isInWater(boat, boat.getEntityBoundingBox().maxY)) {
			return false;
		}
		if (first == null) {
			passenger.mountEntity(boat);
		} else if (passenger instanceof EntityPlayer && !(first instanceof EntityPlayer)) {
			// Players row.
			first.ridingEntity = null;
			boat.riddenByEntity = null;
			passenger.mountEntity(boat);
			first.mountEntity(boat.riddenByEntity == null ? boat : passenger);
		} else {
			passenger.mountEntity(first);
		}
		return of(passenger) == boat;
	}

	private static boolean isInWater(final EntityBoat boat, final double y) {
		BlockPos pos = new BlockPos(boat.posX, y, boat.posZ);
		return y < pos.getY() + waterHeight(boat.worldObj, pos);
	}

	/** How high the water in a block is, 0 without any. */
	static double waterHeight(final World world, final BlockPos pos) {
		IBlockState state = Waterlogging.fluidAt(world, pos);
		return state.getBlock().getMaterial() == Material.water ? FluidContact.height(world, pos, state, Material.water) : 0.0;
	}

	/** Gets everyone out of {@code boat} on the server. */
	public static void empty(final EntityBoat boat) {
		Entity first = boat.riddenByEntity;
		Entity second = second(boat);
		if (second != null) {
			second.mountEntity(null);
		}
		if (first != null) {
			first.mountEntity(null);
		}
	}

	/** Sets whom {@code vehicle} carries; whoever leaves a vehicle with newer boats does not send away who has taken their seat. */
	public static void changeRider(final Entity vehicle, final Entity mover, final Entity rider) {
		if (rider != null || vehicle.riddenByEntity == mover || !isNewer(vehicle.worldObj)) {
			vehicle.riddenByEntity = rider;
		}
	}

	/** Lets someone who disappears leave the boat to the other passenger. */
	public static void leaveToOther(final Entity passenger) {
		EntityBoat boat = passenger.worldObj.isRemote ? null : of(passenger);
		if (boat != null && second(boat) != null) {
			passenger.mountEntity(null);
		}
	}

	/**
	 * Puts whom {@code carrier} carries on their seat. Answers with false if that is not in a newer boat.
	 *
	 * @param carrier the boat or its first passenger
	 */
	public static boolean seat(final Entity carrier) {
		Entity passenger = carrier.riddenByEntity;
		EntityBoat boat = passenger == null ? null : of(passenger);
		if (boat == null) {
			return false;
		}
		boolean isFull = second(boat) != null;
		double offset = 0.0;
		if (isFull) {
			offset = (carrier == boat ? FRONT_SEAT : BACK_SEAT) + (passenger instanceof EntityAnimal ? ANIMAL_SEAT : 0.0);
		}
		float heading = heading(boat) * RADIANS;
		passenger.setPosition(boat.posX - MathHelper.sin(heading) * offset, boat.posY + HEIGHT / 3.0F - sitting(passenger),
				boat.posZ + MathHelper.cos(heading) * offset);
		if (boat.worldObj.isRemote ? VersionMod.proxy.isOwnPlayer(passenger) : !(passenger instanceof EntityPlayer)) {
			float turn = RowedBoat.of(boat).turn();
			passenger.rotationYaw += turn;
			passenger.setRotationYawHead(passenger.getRotationYawHead() + turn);
		}
		passenger.prevRotationYaw += limitLook(passenger, boat);
		return true;
	}

	/** How much of {@code passenger} is below what they sit on. */
	private static double sitting(final Entity passenger) {
		if (passenger instanceof EntityPlayer) {
			return 0.6;
		} else if (passenger instanceof EntitySkeleton) {
			return ((EntitySkeleton) passenger).getSkeletonType() == 1 ? 0.875 : 0.7F;
		}
		return passenger instanceof EntityZombie ? 0.7F : 0.0;
	}

	/** Called when a player in a newer boat has turned. */
	public static void onTurned(final Entity passenger) {
		EntityBoat boat = of(passenger);
		if (boat != null) {
			passenger.prevRotationYaw += limitLook(passenger, boat);
		}
	}

	/** Turns the body of {@code passenger} to the front, and their look as far as they cannot turn their head. Answers with how far that is. */
	private static float limitLook(final Entity passenger, final EntityBoat boat) {
		float body = heading(boat);
		if (passenger instanceof EntityAnimal && second(boat) != null) {
			body += passenger.getEntityId() % 2 == 0 ? 90.0F : 270.0F;
		}
		if (passenger instanceof EntityLivingBase) {
			((EntityLivingBase) passenger).renderYawOffset = body;
		}
		if (passenger instanceof EntityLiving) {
			passenger.rotationYaw = body;
			passenger.setRotationYawHead(limit(passenger.getRotationYawHead(), body, WIDEST_HEAD_TURN));
			return 0.0F;
		}
		float before = passenger.rotationYaw;
		passenger.rotationYaw = limit(before, body, WIDEST_LOOK);
		return passenger.rotationYaw - before;
	}

	private static float limit(final float yaw, final float middle, final float most) {
		float side = MathHelper.wrapAngleTo180_float(yaw - middle);
		return yaw + MathHelper.clamp_float(side, -most, most) - side;
	}

	/** Where {@code passenger} gets out of {@code boat}: beside it where they look, or else on top of it. */
	public static Vec3 exit(final EntityLivingBase passenger, final EntityBoat boat) {
		if (boat.isDead) {
			return new Vec3(passenger.posX, Math.max(passenger.posY, boat.posY), passenger.posZ);
		}
		double top = boat.getEntityBoundingBox().maxY;
		double x = -MathHelper.sin(passenger.rotationYaw * RADIANS);
		double z = MathHelper.cos(passenger.rotationYaw * RADIANS);
		double distance = (WIDTH * MathHelper.SQRT_2 + passenger.width + 1.0E-5F) / 2.0 / Math.max(Math.abs(x), Math.abs(z));
		BlockPos beside = new BlockPos(boat.posX + x * distance, top, boat.posZ + z * distance);
		if (waterHeight(boat.worldObj, beside.down()) == 0.0) {
			for (BlockPos pos : new BlockPos[] {beside, beside.down()}) {
				double floor = floor(passenger, pos);
				if (floor < 1.0) {
					Vec3 place = new Vec3(boat.posX + x * distance, pos.getY() + floor, boat.posZ + z * distance);
					if (isFree(passenger, place)) {
						return place;
					}
				}
			}
		}
		return new Vec3(boat.posX, top, boat.posZ);
	}

	/** How high in the block at {@code pos} someone stands, or something above 1 if they cannot. */
	private static double floor(final Entity entity, final BlockPos pos) {
		double height = height(entity, pos);
		if (height > 0.0) {
			return height;
		}
		double below = height(entity, pos.down()) - 1.0;
		return below >= 0.0 ? below : Double.POSITIVE_INFINITY;
	}

	private static double height(final Entity entity, final BlockPos pos) {
		return collisions(entity, pos, new AxisAlignedBB(pos, pos.add(1, 2, 1))).stream().mapToDouble(box -> box.maxY - pos.getY()).max().orElse(0.0);
	}

	private static boolean isFree(final Entity entity, final Vec3 place) {
		double half = entity.width / 2.0;
		return entity.worldObj.getCollisionBoxes(new AxisAlignedBB(place.xCoord - half, place.yCoord, place.zCoord - half,
				place.xCoord + half, place.yCoord + entity.height, place.zCoord + half)).isEmpty();
	}

	/** What of the block at {@code pos} {@code entity} collides with in {@code area}. */
	static List<AxisAlignedBB> collisions(final Entity entity, final BlockPos pos, final AxisAlignedBB area) {
		World world = entity.worldObj;
		IBlockState state = world.getBlockState(pos);
		List<AxisAlignedBB> collisions = new ArrayList<>();
		BlockShape shape = BlockShapes.collision(world, pos, state, entity);
		if (shape == null) {
			state.getBlock().addCollisionBoxesToList(world, pos, state, area, collisions, entity);
		} else {
			shape.addCollisions(pos, area, collisions);
		}
		return collisions;
	}

	/** Whether {@code entity}, if it is a newer boat, does not push {@code other} or let itself be pushed by them. */
	public static boolean ignores(final Entity entity, final Entity other) {
		if (share(entity, other)) {
			return true;
		} else if (!(entity instanceof EntityBoat) || !isNewer(entity.worldObj)) {
			return false;
		}
		AxisAlignedBB box = entity.getEntityBoundingBox();
		double feet = other.getEntityBoundingBox().minY;
		return other instanceof EntityBoat ? feet >= box.maxY : feet > box.minY;
	}
}
