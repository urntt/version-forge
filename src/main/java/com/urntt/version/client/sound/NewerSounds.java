package com.urntt.version.client.sound;

import com.urntt.version.VersionMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/**
 * The sound events of the newer release that 1.8.9 lacks, by the names the newer release gives them. {@code sounds.json}
 * lists which sounds of 1.8.9 they play while the newer ones are not there.
 */
public final class NewerSounds {
	public static final String ATTACK_CRITICAL = "entity.player.attack.crit";
	public static final String ATTACK_KNOCKBACK = "entity.player.attack.knockback";
	public static final String ATTACK_NO_DAMAGE = "entity.player.attack.nodamage";
	public static final String ATTACK_STRONG = "entity.player.attack.strong";
	public static final String ATTACK_SWEEP = "entity.player.attack.sweep";
	public static final String ATTACK_WEAK = "entity.player.attack.weak";
	public static final String ARMOR_CHAIN = "item.armor.equip_chain";
	public static final String ARMOR_DIAMOND = "item.armor.equip_diamond";
	public static final String ARMOR_GENERIC = "item.armor.equip_generic";
	public static final String ARMOR_GOLD = "item.armor.equip_gold";
	public static final String ARMOR_IRON = "item.armor.equip_iron";
	public static final String ARMOR_LEATHER = "item.armor.equip_leather";
	public static final String BUBBLES = "block.bubble_column.upwards_ambient";
	public static final String BUBBLE_POP = "ui.hud.bubble_pop";
	public static final String CHALLENGE_COMPLETE = "ui.toast.challenge_complete";
	public static final String COLUMN_POP = "block.bubble_column.bubble_pop";
	public static final String INSIDE_BUBBLES = "block.bubble_column.upwards_inside";
	public static final String INSIDE_WHIRLPOOL = "block.bubble_column.whirlpool_inside";
	public static final String PADDLE_LAND = "entity.boat.paddle_land";
	public static final String PADDLE_WATER = "entity.boat.paddle_water";
	public static final String SOUL_ESCAPE = "particle.soul_escape";
	public static final String TOAST_IN = "ui.toast.in";
	public static final String TOAST_OUT = "ui.toast.out";
	public static final String WHIRLPOOL = "block.bubble_column.whirlpool_ambient";

	private NewerSounds() {
	}

	/** Plays the sound event {@code name} at a place in the world. */
	public static void play(final String name, final double x, final double y, final double z, final float volume,
			final float pitch) {
		Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(
				location(name), volume, pitch, (float) x, (float) y, (float) z));
	}

	/** Events of other mods come with the name of the mod. */
	private static ResourceLocation location(final String name) {
		return name.indexOf(':') < 0 ? new ResourceLocation(VersionMod.MOD_ID, name) : new ResourceLocation(name);
	}

	/** Plays the sound event {@code name} for the interface, which has no place in the world. */
	public static void play(final String name) {
		Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.create(location(name)));
	}
}
