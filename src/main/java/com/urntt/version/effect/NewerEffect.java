package com.urntt.version.effect;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

/**
 * A status effect that 1.8.9 lacks. Forge lets clients without it join, but a client that is told of an effect it does not
 * know crashes, so the server only tells those with the mod. While its feature follows 1.8.9, commands do not know the
 * effect and it does nothing.
 */
public final class NewerEffect extends Potion {
	/** The numbers and colors of the newer release, where only {@link #SLOW_FALLING} is beneficial. */
	public static final NewerEffect GLOWING = new NewerEffect(Features.GLOWING, 24, "glowing", true, 9740385);
	public static final NewerEffect LEVITATION = new NewerEffect(Features.LEVITATION, 25, "levitation", true, 13565951);
	public static final NewerEffect SLOW_FALLING = new NewerEffect(Features.LEVITATION, 28, "slow_falling", false, 15978425);
	private static final List<NewerEffect> ALL = Arrays.asList(GLOWING, LEVITATION, SLOW_FALLING);

	private static final double GRAVITY = 0.08;
	private static final double SLOW_GRAVITY = 0.01;
	private static final double LEVITATION_SPEED = 0.05;
	/** How much of the way to that speed an entity gets in each tick. */
	private static final double LEVITATION_PULL = 0.2;

	private final Feature feature;
	private final ResourceLocation icon;

	private NewerEffect(final Feature feature, final int id, final String name, final boolean isBad, final int color) {
		super(id, new ResourceLocation(name), isBad, color);
		this.setPotionName("effect.version." + name);
		this.feature = feature;
		this.icon = new ResourceLocation(VersionMod.MOD_ID, "textures/mob_effect/" + name + ".png");
	}

	/** Loads this class and so registers the effects. */
	public static void register() {
	}

	/** Its picture, 18 pixels wide. */
	public ResourceLocation icon() {
		return this.icon;
	}

	/** Whether commands know {@code effect}, which may be null. */
	public static boolean exists(final Potion effect) {
		return !(effect instanceof NewerEffect) || VersionRules.server(((NewerEffect) effect).feature) == GameVersion.V26_4_1;
	}

	/** Whether 1.8.9 lacks the effect with this number. */
	public static boolean isNewer(final int id) {
		return id >= 0 && id < potionTypes.length && potionTypes[id] instanceof NewerEffect;
	}

	/** The effects that commands know, by their numbers. */
	public static Potion[] known(final Potion[] all) {
		if (ALL.stream().allMatch(NewerEffect::exists)) {
			return all;
		}
		return Arrays.stream(all).map(effect -> exists(effect) ? effect : null).toArray(Potion[]::new);
	}

	/** The names of {@link #known}. */
	public static Set<ResourceLocation> known(final Set<ResourceLocation> names) {
		return names.stream().filter(name -> exists(getPotionFromResourceLocation(name.toString()))).collect(Collectors.toSet());
	}

	/** Whether {@code entity} has the effect, and it does something. */
	public boolean isActive(final EntityLivingBase entity) {
		// The number is another one if another mod has it.
		return entity.isPotionActive(this.id) && VersionRules.version(this.feature, entity) == GameVersion.V26_4_1;
	}

	/** What pulls {@code entity} down in the air in this tick, which is {@code vanilla} without an effect. */
	public static double gravity(final EntityLivingBase entity, final double vanilla) {
		if (LEVITATION.isActive(entity)) {
			PotionEffect effect = entity.getActivePotionEffect(LEVITATION);
			return (entity.motionY - LEVITATION_SPEED * (effect.getAmplifier() + 1)) * LEVITATION_PULL;
		}
		return fallsSlowly(entity) ? Math.min(vanilla, SLOW_GRAVITY) : vanilla;
	}

	/** How strong gravity is for {@code entity} in a fluid, where nothing levitates. */
	public static double fluidGravity(final EntityLivingBase entity) {
		return fallsSlowly(entity) ? SLOW_GRAVITY / GRAVITY : 1.0;
	}

	private static boolean fallsSlowly(final EntityLivingBase entity) {
		return entity.motionY <= 0.0 && SLOW_FALLING.isActive(entity);
	}

	/** Neither whoever levitates nor whoever falls slowly gets hurt when they land. */
	public static boolean endsFall(final EntityLivingBase entity) {
		return LEVITATION.isActive(entity) || SLOW_FALLING.isActive(entity);
	}
}
