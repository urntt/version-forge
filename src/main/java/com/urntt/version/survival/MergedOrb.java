package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Every experience orb. With {@link Features#ORB_MERGE}, one can stand for several of the same value ({@code ExperienceOrb}). */
public interface MergedOrb {
	/** Orbs only merge with those whose ids are a multiple of this apart, so that up to this many of one value are left. */
	int GROUPS = 40;
	double REACH = 0.5;

	/** How many orbs this one stands for. */
	int version$count();

	void version$setCount(int count);

	static boolean applies() {
		return VersionRules.server(Features.ORB_MERGE) == GameVersion.V26_4_1;
	}

	/** Lets an orb in the world take in a new one that is about to appear. Answers with whether one did. */
	static boolean takeIn(final World world, final EntityXPOrb added) {
		AxisAlignedBB box = new AxisAlignedBB(added.posX, added.posY, added.posZ, added.posX, added.posY, added.posZ)
				.expand(REACH, REACH, REACH);
		List<EntityXPOrb> orbs = others(world, box, added, world.rand.nextInt(GROUPS));
		if (orbs.isEmpty()) {
			return false;
		}
		add(orbs.get(0), added);
		orbs.get(0).xpOrbAge = 0;
		return true;
	}

	/** Lets {@code orb} take in those around it. */
	static void takeInOthers(final EntityXPOrb orb) {
		for (EntityXPOrb other : others(orb.worldObj, orb.getEntityBoundingBox().expand(REACH, REACH, REACH), orb, orb.getEntityId())) {
			add(orb, other);
			orb.xpOrbAge = Math.min(orb.xpOrbAge, other.xpOrbAge);
			other.setDead();
		}
	}

	static List<EntityXPOrb> others(final World world, final AxisAlignedBB box, final EntityXPOrb orb, final int id) {
		return world.getEntitiesWithinAABB(EntityXPOrb.class, box, (Entity other) -> other != orb && other.isEntityAlive()
				&& (other.getEntityId() - id) % GROUPS == 0 && ((EntityXPOrb) other).getXpValue() == orb.getXpValue());
	}

	static void add(final EntityXPOrb orb, final EntityXPOrb other) {
		((MergedOrb) orb).version$setCount(((MergedOrb) orb).version$count() + ((MergedOrb) other).version$count());
	}
}
