package com.urntt.version.effect;

import com.urntt.version.network.EffectsPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.Arrays;
import java.util.Collection;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;

/**
 * Every living entity. 1.8.9 only tells clients the color that the particles of all its effects have together, so the server
 * tells those with the mod which effects show, for {@link com.urntt.version.feature.Features#EFFECT_PARTICLES}.
 */
public interface ShownEffects {
	int[] NONE = {};

	/** The numbers of the effects that show, or none if there are fewer than two, whose color says it all. */
	int[] version$shownEffects();

	void version$setShownEffects(int[] effects);

	/** The numbers of those of {@code effects} that show, in a fixed order. */
	static int[] of(final Collection<PotionEffect> effects) {
		return effects.stream().filter(PotionEffect::getIsShowParticles).mapToInt(PotionEffect::getPotionID).sorted().toArray();
	}

	/** Called on the server when the effects of {@code entity} have changed. */
	static void update(final EntityLivingBase entity, final Collection<PotionEffect> effects) {
		int[] shown = of(effects);
		int[] several = shown.length < 2 ? NONE : shown;
		ShownEffects known = (ShownEffects) entity;
		if (!Arrays.equals(several, known.version$shownEffects())) {
			known.version$setShownEffects(several);
			EffectsPayload payload = new EffectsPayload(entity.getEntityId(), several);
			((WorldServer) entity.worldObj).getEntityTracker().getTrackingPlayers(entity)
					.forEach(player -> VersionNetworking.sendEffects((EntityPlayerMP) player, payload));
		}
	}
}
