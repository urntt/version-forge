package com.urntt.version.command;

import com.urntt.version.boat.Boats;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityThrowable;

/** The entities that have something to do with another one, for {@code /execute on}. */
final class Relations {
	private static final Map<String, Function<Entity, Entity>> ONE = new LinkedHashMap<>();
	private static final String PASSENGERS = "passengers";

	static {
		ONE.put("attacker", entity -> entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).getAITarget() : null);
		ONE.put("controller", Relations::controller);
		ONE.put("leasher", entity -> entity instanceof EntityLiving ? ((EntityLiving) entity).getLeashedToEntity() : null);
		ONE.put("origin", Relations::origin);
		ONE.put("owner", entity -> entity instanceof IEntityOwnable ? ((IEntityOwnable) entity).getOwner() : null);
		ONE.put("target", entity -> entity instanceof EntityLiving ? ((EntityLiving) entity).getAttackTarget() : null);
		ONE.put("vehicle", Boats::vehicle);
	}

	private Relations() {
	}

	static String[] names() {
		List<String> names = new ArrayList<>(ONE.keySet());
		names.add(PASSENGERS);
		return names.toArray(new String[0]);
	}

	static List<Entity> find(final Entity entity, final String relation) {
		if (relation.equals(PASSENGERS)) {
			return Boats.passengers(entity);
		}
		Entity found = ONE.get(relation).apply(entity);
		return found == null || found.isDead ? Collections.emptyList() : Collections.singletonList(found);
	}

	private static Entity controller(final Entity vehicle) {
		List<Entity> passengers = Boats.passengers(vehicle);
		Entity rider = passengers.isEmpty() ? null : passengers.get(0);
		boolean isSteered = rider instanceof EntityPlayer
				? vehicle instanceof EntityBoat || vehicle instanceof EntityHorse && ((EntityHorse) vehicle).isHorseSaddled()
						|| vehicle instanceof EntityPig && ((EntityPig) vehicle).canBeSteered()
				: rider instanceof EntityLiving && vehicle instanceof EntityLiving;
		return isSteered ? rider : null;
	}

	/** Who has shot, thrown, dropped, or lit it. */
	private static Entity origin(final Entity entity) {
		if (entity instanceof EntityItem) {
			String thrower = ((EntityItem) entity).getThrower();
			return thrower == null ? null : entity.worldObj.getPlayerEntityByName(thrower);
		}
		return entity instanceof EntityArrow ? ((EntityArrow) entity).shootingEntity
				: entity instanceof EntityThrowable ? ((EntityThrowable) entity).getThrower()
						: entity instanceof EntityFireball ? ((EntityFireball) entity).shootingEntity
								: entity instanceof EntityFishHook ? ((EntityFishHook) entity).angler
										: entity instanceof EntityTNTPrimed ? ((EntityTNTPrimed) entity).getTntPlacedBy() : null;
	}
}
