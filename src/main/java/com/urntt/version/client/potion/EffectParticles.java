package com.urntt.version.client.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.effect.ShownEffects;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.EffectsPayload;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

/**
 * {@link Features#EFFECT_PARTICLES}: the particles around whoever has effects ({@code LivingEntity.tickEffects}). A client
 * knows its own player's effects, and those of others from a server with the mod. Otherwise it recognizes what their color
 * was mixed from, see {@link PotionColors}, or shows that color.
 */
public final class EffectParticles {
	/** One in this many ticks has a particle. */
	private static final int TICKS = 4;

	private EffectParticles() {
	}

	/** Called when the server tells which effects of an entity show. */
	public static void onTold(final EffectsPayload told) {
		World world = Minecraft.getMinecraft().theWorld;
		Entity entity = world == null ? null : world.getEntityByID(told.entityId());
		if (entity instanceof ShownEffects) {
			((ShownEffects) entity).version$setShownEffects(told.effects());
		}
	}

	/** The color of the next particle of {@code entity}, whose effects have the color {@code mixed} together, or 0 for none. */
	public static int color(final EntityLivingBase entity, final int mixed) {
		if (mixed > 0 && isNewer()) {
			int[] effects = effects(entity, mixed);
			if (effects.length > 0) {
				return PotionColors.of(effects[entity.getRNG().nextInt(effects.length)], mixed);
			}
		}
		return PotionColors.shown(mixed);
	}

	private static int[] effects(final EntityLivingBase entity, final int mixed) {
		if (entity == Minecraft.getMinecraft().thePlayer) {
			return ShownEffects.of(entity.getActivePotionEffects());
		}
		int[] told = ((ShownEffects) entity).version$shownEffects();
		return told.length > 0 ? told : PotionColors.partsOf(mixed);
	}

	/** Whether a visible entity has a particle in this tick. */
	public static boolean isDue(final Random random) {
		return isNewer() ? random.nextInt(TICKS) == 0 : random.nextBoolean();
	}

	private static boolean isNewer() {
		return VersionRules.client(Features.EFFECT_PARTICLES) == GameVersion.V26_4_1;
	}
}
