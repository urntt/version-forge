package com.urntt.version.client.sound;

import com.google.common.collect.ImmutableMap;
import com.urntt.version.feature.Features;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockNote;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockPressurePlateWeighted;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldProviderHell;

/**
 * {@link Features#SOUNDS}: what 26.4.1 plays where 1.8.9 plays one of its sounds. Many of its sounds are 1.8.9's under other
 * names; only those with other recordings, volumes, or pitches are here. Where one sound of 1.8.9 became several, the block
 * or the entity at its place tells them apart.
 */
final class WorldSounds {
	/** 1.8.9 plays the upper of its two pitches when a button, a plate, or a lever turns on, and the lower when it turns off. */
	private static final float ON_PITCH = 0.55F;
	/** The rain above the player is lower than the rain around them. */
	private static final float RAIN_AROUND_PITCH = 0.75F;
	/** From this volume on, the newer release calls a splash fast. */
	private static final float FAST_SPLASH = 0.25F;
	private static final float THROW_VOLUME = 0.5F;
	private static final float LAUNCH_PITCH = 1.2F;
	private static final float GHAST_VOLUME = 0.5F;
	private static final int WITHER_SKELETON = 1;
	/** What a hoe makes of the sound of gravel's steps. */
	private static final float HOE_VOLUME = 1.0F;
	private static final float HOE_PITCH = 0.8F;
	/** Volumes and pitches come from the server in bytes. */
	private static final float PRECISION = 0.03F;
	/** An animal that was just hurt: the server tells so right before the sound. */
	private static final int HURT_TICKS = 2;

	private static final Map<Block, String> INSTRUMENTS = ImmutableMap.<Block, String>builder()
			.put(Blocks.wool, "guitar").put(Blocks.gold_block, "bell").put(Blocks.iron_block, "iron_xylophone")
			.put(Blocks.clay, "flute").put(Blocks.soul_sand, "cow_bell").put(Blocks.glowstone, "pling")
			.put(Blocks.emerald_block, "bit").put(Blocks.hay_block, "banjo").put(Blocks.packed_ice, "chime")
			.put(Blocks.pumpkin, "didgeridoo").build();

	private final Map<String, BiFunction<PlayedSound, SoundPlace, PlayedSound>> rules = new HashMap<>();

	WorldSounds() {
		this.addBlocks();
		this.addAnimals();
		this.addMonsters();
		this.addPlayers();
	}

	/** What the newer release plays instead of {@code sound}, or {@code null} if the same. */
	PlayedSound newer(final PlayedSound sound, final SoundPlace place) {
		BiFunction<PlayedSound, SoundPlace, PlayedSound> rule = this.rules.get(sound.name());
		return rule == null ? null : rule.apply(sound, place);
	}

	private void add(final String older, final BiFunction<PlayedSound, SoundPlace, PlayedSound> rule) {
		this.rules.put(older, rule);
	}

	private void rename(final String older, final String newer) {
		this.add(older, (sound, place) -> sound.asNewer(newer));
	}

	private void addBlocks() {
		this.add("ambient.weather.rain", (sound, place) -> sound.asNewer(sound.pitch() < RAIN_AROUND_PITCH ? "weather.rain.above" : "weather.rain"));
		this.add("ambient.cave.cave", (sound, place) -> PlayedSound.newer(
				place.world().provider instanceof WorldProviderHell ? "ambient.nether_wastes.mood" : "ambient.cave", 1.0F, 1.0F));
		this.rename("tile.piston.out", "block.piston.extend");
		this.rename("tile.piston.in", "block.piston.contract");
		this.add("random.click", WorldSounds::click);
		this.add("random.chestopen", (sound, place) -> sound.asNewer(chest(place) + ".open"));
		this.add("random.chestclosed", (sound, place) -> sound.asNewer(chest(place) + ".close"));
		this.add("random.door_open", (sound, place) -> sound.asNewer(door(place) + ".open"));
		this.add("random.door_close", (sound, place) -> sound.asNewer(door(place) + ".close"));
		this.rename("random.anvil_break", "block.anvil.destroy");
		this.rename("random.anvil_use", "block.anvil.use");
		this.rename("random.anvil_land", "block.anvil.land");
		for (String note : new String[] {"harp", "bd", "snare", "hat", "bassattack"}) {
			this.add("note." + note, (sound, place) -> note(sound, place, note));
		}
		this.rename("dig.grass", "block.grass.break");
		this.rename("dig.gravel", "block.gravel.break");
		this.rename("dig.sand", "block.sand.break");
		this.rename("step.wood", "block.wood.step");
		this.add("step.gravel", (sound, place) -> isClose(sound.volume(), HOE_VOLUME) && isClose(sound.pitch(), HOE_PITCH)
				? PlayedSound.newer("item.hoe.till", 1.0F, 1.0F) : sound.asNewer("block.gravel.step"));
	}

	private static boolean isClose(final float value, final float expected) {
		return Math.abs(value - expected) < PRECISION;
	}

	/** The newer sounds have the volume and the pitch in themselves. */
	private static PlayedSound click(final PlayedSound sound, final SoundPlace place) {
		Block block = place.block().getBlock();
		String state = sound.pitch() > ON_PITCH ? ".click_on" : ".click_off";
		if (block instanceof BlockButtonWood) {
			return PlayedSound.newer("block.wooden_button" + state, 1.0F, 1.0F);
		}
		if (block instanceof BlockPressurePlateWeighted) {
			return PlayedSound.newer("block.metal_pressure_plate" + state, 1.0F, 1.0F);
		}
		if (block instanceof BlockPressurePlate && block.getMaterial() == Material.wood) {
			return PlayedSound.newer("block.wooden_pressure_plate" + state, 1.0F, 1.0F);
		}
		return sound.asNewer("block.lever.click");
	}

	private static String chest(final SoundPlace place) {
		return place.block().getBlock() instanceof BlockEnderChest ? "block.ender_chest" : "block.chest";
	}

	private static String door(final SoundPlace place) {
		Block block = place.block().getBlock();
		boolean isIron = block.getMaterial() == Material.iron;
		if (block instanceof BlockTrapDoor) {
			return isIron ? "block.iron_trapdoor" : "block.wooden_trapdoor";
		}
		if (block instanceof BlockFenceGate) {
			return "block.fence_gate";
		}
		return isIron && block instanceof BlockDoor ? "block.iron_door" : "block.wooden_door";
	}

	private static PlayedSound note(final PlayedSound sound, final SoundPlace place, final String older) {
		// Servers also play notes where no note block is.
		Block below = place.block().getBlock() instanceof BlockNote ? place.blockBelow().getBlock() : null;
		String newer = below == null ? null : INSTRUMENTS.get(below);
		if (newer == null && older.equals("harp")) {
			newer = older;
		}
		return newer == null ? null : sound.asNewer("block.note_block." + newer);
	}

	/** Cats, chickens, pigs, wolves, and horses have sounds of their own while they are babies. */
	private void addAnimals() {
		this.add("mob.cat.purr", (sound, place) -> cat(sound, "entity.cat.purr"));
		this.add("mob.cat.purreow", (sound, place) -> cat(sound, isBaby(place, EntityOcelot.class) ? "entity.baby_cat.ambient" : "entity.cat.purreow"));
		this.add("mob.cat.meow", (sound, place) -> cat(sound, isBaby(place, EntityOcelot.class) ? "entity.baby_cat.ambient" : "entity.cat.ambient"));
		this.add("mob.cat.hitt", (sound, place) -> {
			EntityOcelot source = place.nearest(EntityOcelot.class);
			if (source != null && !source.isTamed()) {
				return cat(sound, "entity.ocelot.hurt");
			}
			return cat(sound, source != null && source.isChild() ? "entity.baby_cat.hurt" : "entity.cat.hurt");
		});
		this.addBaby("mob.chicken.say", EntityChicken.class, "entity.baby_chicken.ambient", "entity.chicken.ambient");
		this.addBaby("mob.chicken.hurt", EntityChicken.class, "entity.baby_chicken.hurt", null);
		this.addBaby("mob.chicken.step", EntityChicken.class, "entity.baby_chicken.step", "entity.chicken.step");
		this.add("mob.pig.say", (sound, place) -> {
			EntityPig source = place.nearest(EntityPig.class);
			return source == null || !source.isChild() ? null : sound.asNewer(isHurt(source) ? "entity.baby_pig.hurt" : "entity.baby_pig.ambient");
		});
		this.addBaby("mob.pig.death", EntityPig.class, "entity.baby_pig.death", null);
		this.addBaby("mob.pig.step", EntityPig.class, "entity.baby_pig.step", null);
		this.addBaby("mob.wolf.bark", EntityWolf.class, "entity.baby_wolf.ambient", null);
		this.addBaby("mob.wolf.death", EntityWolf.class, "entity.baby_wolf.death", null);
		this.addBaby("mob.wolf.growl", EntityWolf.class, "entity.baby_wolf.growl", null);
		this.addBaby("mob.wolf.hurt", EntityWolf.class, "entity.baby_wolf.hurt", null);
		this.addBaby("mob.wolf.panting", EntityWolf.class, "entity.baby_wolf.pant", null);
		this.addBaby("mob.wolf.whine", EntityWolf.class, "entity.baby_wolf.whine", null);
		this.addBaby("mob.wolf.step", EntityWolf.class, "entity.baby_wolf.step", null);
		this.addBaby("mob.horse.idle", EntityHorse.class, "entity.baby_horse.ambient", null);
		this.addBaby("mob.horse.angry", EntityHorse.class, "entity.baby_horse.angry", null);
		this.addBaby("mob.horse.breathe", EntityHorse.class, "entity.baby_horse.breathe", "entity.horse.breathe");
		this.addBaby("mob.horse.death", EntityHorse.class, "entity.baby_horse.death", null);
		this.addBaby("mob.horse.hit", EntityHorse.class, "entity.baby_horse.hurt", null);
		this.addBaby("mob.horse.land", EntityHorse.class, "entity.baby_horse.land", null);
		this.addBaby("mob.horse.soft", EntityHorse.class, "entity.baby_horse.step", null);
		this.addBaby("eating", EntityHorse.class, "entity.baby_horse.eat", "entity.horse.eat");
		this.rename("mob.horse.armor", "entity.horse.armor");
		this.rename("mob.horse.leather", "entity.horse.saddle");
		this.rename("mob.chickenplop", "entity.donkey.chest");
	}

	/** @param adult the newer name for grown animals, or {@code null} if they sound as in 1.8.9 */
	private void addBaby(final String older, final Class<? extends EntityAgeable> kind, final String baby, final String adult) {
		this.add(older, (sound, place) -> {
			String newer = isBaby(place, kind) ? baby : adult;
			return newer == null ? null : sound.asNewer(newer);
		});
	}

	private static boolean isBaby(final SoundPlace place, final Class<? extends EntityAgeable> kind) {
		EntityAgeable source = place.nearest(kind);
		return source != null && source.isChild();
	}

	private static boolean isHurt(final EntityLivingBase entity) {
		return entity.hurtTime > 0 && entity.hurtTime > entity.maxHurtTime - HURT_TICKS;
	}

	/** The newer release's cats are not quieter than other animals; its sounds of them are. */
	private static PlayedSound cat(final PlayedSound sound, final String newer) {
		return PlayedSound.newer(newer, 1.0F, sound.pitch());
	}

	private void addMonsters() {
		this.rename("mob.guardian.idle", "entity.guardian.ambient");
		for (String ghast : new String[] {"mob.ghast.moan", "mob.ghast.scream", "mob.ghast.death"}) {
			// As loud, but not as far.
			this.add(ghast, (sound, place) -> sound.times(GHAST_VOLUME, 1.0F));
		}
		this.addZombie("mob.zombie.say", "entity.zombie_villager.ambient");
		this.addZombie("mob.zombie.hurt", "entity.zombie_villager.hurt");
		this.addZombie("mob.zombie.death", "entity.zombie_villager.death");
		this.addSkeleton("mob.skeleton.say", "entity.wither_skeleton.ambient");
		this.addSkeleton("mob.skeleton.hurt", "entity.wither_skeleton.hurt");
		this.addSkeleton("mob.skeleton.death", "entity.wither_skeleton.death");
		this.addSkeleton("mob.skeleton.step", "entity.wither_skeleton.step");
		this.add("mob.attack", (sound, place) -> sound.asNewer(
				place.nearest(EntityRabbit.class) == null ? "entity.slime.attack" : "entity.rabbit.attack"));
	}

	private void addZombie(final String older, final String villager) {
		this.add(older, (sound, place) -> {
			EntityZombie source = place.nearest(EntityZombie.class);
			return source != null && source.isVillager() ? sound.asNewer(villager) : null;
		});
	}

	private void addSkeleton(final String older, final String wither) {
		this.add(older, (sound, place) -> {
			EntitySkeleton source = place.nearest(EntitySkeleton.class);
			return source != null && source.getSkeletonType() == WITHER_SKELETON ? sound.asNewer(wither) : null;
		});
	}

	private void addPlayers() {
		this.rename("game.player.swim", "entity.player.swim");
		this.add("game.player.swim.splash", (sound, place) -> sound.asNewer(
				sound.volume() < FAST_SPLASH ? "entity.player.splash" : "entity.player.splash.high_speed"));
		this.add("random.bow", WorldSounds::bow);
		this.rename("damage.thorns", "enchant.thorns.hit");
	}

	/** 1.8.9 plays the sound of a bow for everything that is thrown. */
	private static PlayedSound bow(final PlayedSound sound, final SoundPlace place) {
		EntityPlayer thrower = place.nearest(EntityPlayer.class);
		ItemStack stack = thrower == null ? null : thrower.getHeldItem();
		Item item = stack == null ? null : stack.getItem();
		if (item == Items.fishing_rod && isClose(sound.volume(), THROW_VOLUME)) {
			return sound.asNewer("entity.fishing_bobber.throw");
		}
		if (item == Items.ender_eye) {
			if (isClose(sound.volume(), THROW_VOLUME)) {
				return PlayedSound.newer("entity.ender_eye.launch", 1.0F, sound.pitch());
			}
			// 1.8.9 plays that of dispensers, too.
			return isClose(sound.pitch(), LAUNCH_PITCH) ? PlayedSound.SILENCE : null;
		}
		return null;
	}
}
