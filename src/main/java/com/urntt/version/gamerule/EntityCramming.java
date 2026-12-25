package com.urntt.version.gamerule;

import com.urntt.version.entity.EntityPush;
import com.urntt.version.text.ServerTexts;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;

/**
 * {@link NewerGameRule#MAX_ENTITY_CRAMMING}: an entity that touches at least that many others takes damage in a quarter of
 * the ticks. As in 26.4.1, only real contact counts, although 1.8.9 pushes entities apart that are 0.2 blocks away.
 */
public final class EntityCramming {
	private static final float DAMAGE = 6.0F;
	private static final int ONE_IN_TICKS = 4;
	private static final DamageSource DAMAGE_SOURCE = new CrammingDamage();

	private EntityCramming() {
	}

	/** Harms {@code entity} if too many others are in its way. */
	public static void check(final EntityLivingBase entity) {
		int limit = NewerGameRule.MAX_ENTITY_CRAMMING.number(entity.worldObj);
		if (limit == 0) {
			return;
		}
		List<Entity> touching = entity.worldObj.getEntitiesInAABBexcluding(entity, entity.getEntityBoundingBox(),
				other -> EntityPush.isPushableBy(entity, other));
		if (touching.size() < limit || entity.getRNG().nextInt(ONE_IN_TICKS) != 0) {
			return;
		}
		int withoutRiders = 0;
		for (Entity other : touching) {
			if (!other.isRiding()) {
				withoutRiders++;
			}
		}
		if (withoutRiders >= limit) {
			entity.attackEntityFrom(DAMAGE_SOURCE, DAMAGE);
		}
	}

	private static final class CrammingDamage extends DamageSource {
		private CrammingDamage() {
			super("cramming");
			this.setDamageBypassesArmor();
		}

		@Override
		public IChatComponent getDeathMessage(final EntityLivingBase dead) {
			EntityLivingBase killer = dead.getAttackingEntity();
			MinecraftServer server = MinecraftServer.getServer();
			return killer == null
					? ServerTexts.forEveryone(server, ServerTexts.DEATH_BY_CRAMMING, dead.getDisplayName())
					: ServerTexts.forEveryone(server, ServerTexts.DEATH_BY_CRAMMING_AND_KILLER, dead.getDisplayName(),
							killer.getDisplayName());
		}
	}
}
