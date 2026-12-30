package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** A pit one block wide, in which entities cannot get out of each other's way. */
final class PigPit {
	/** The air above the pit's ground. */
	static final BlockPos FLOOR = new BlockPos(20, 4, 20);
	private static final int DEPTH = 3;
	private static final float PIG_HEALTH = 10.0F;

	private PigPit() {
	}

	/** Builds the pit and puts {@code count} pigs into it. */
	static void fill(final World world, final int count) {
		fill(world, count, PIG_HEALTH);
	}

	/** The same with pigs that have more {@code health}, so that they do not all die before something else in the pit does. */
	static void fill(final World world, final int count, final float health) {
		for (BlockPos pos : BlockPos.getAllInBox(FLOOR.add(-1, 0, -1), FLOOR.add(1, DEPTH, 1))) {
			boolean inside = pos.getX() == FLOOR.getX() && pos.getZ() == FLOOR.getZ();
			world.setBlockState(pos, inside ? Blocks.air.getDefaultState() : Blocks.stone.getDefaultState());
		}
		for (int i = 0; i < count; i++) {
			EntityPig pig = new EntityPig(world);
			pig.setPosition(FLOOR.getX() + 0.5, FLOOR.getY(), FLOOR.getZ() + 0.5);
			pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(health);
			pig.setHealth(health);
			world.spawnEntityInWorld(pig);
		}
	}

	/** How many pigs in the pit are alive. */
	static int count(final World world) {
		List<EntityPig> alive = new ArrayList<>();
		for (EntityPig pig : world.getEntitiesWithinAABB(EntityPig.class, new AxisAlignedBB(FLOOR, FLOOR.add(1, DEPTH, 1)))) {
			if (pig.isEntityAlive()) {
				alive.add(pig);
			}
		}
		return alive.size();
	}
}
