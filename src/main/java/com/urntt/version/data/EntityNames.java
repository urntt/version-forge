package com.urntt.version.data;

import com.google.gson.JsonParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.World;

/** What newer versions call the entities of 1.8.9, some of which 1.8.9 has only as variants of another. */
public final class EntityNames {
	private static final String TAG = "#";
	private static final String[] HORSES = {"horse", "donkey", "mule", "zombie_horse", "skeleton_horse"};
	/** What 1.8.9 has no name of its own for. */
	private static final Set<String> KINDS = new HashSet<>(Arrays.asList("player", "wither_skeleton", "elder_guardian", "zombie_villager"));
	private static final String BOAT = "boat";
	/** Those that are not 1.8.9's own names in small letters. */
	private static final Map<String, String> NEWER = new HashMap<>();
	private static final Map<String, Predicate<Entity>> TAGS = new HashMap<>();

	static {
		String[] names = {"XPOrb", "experience_orb", "ThrownEgg", "egg", "LeashKnot", "leash_knot", "SmallFireball", "small_fireball",
				"ThrownEnderpearl", "ender_pearl", "EyeOfEnderSignal", "eye_of_ender", "ThrownPotion", "splash_potion", "ThrownExpBottle",
				"experience_bottle", "ItemFrame", "item_frame", "WitherSkull", "wither_skull", "PrimedTnt", "tnt", "FallingSand",
				"falling_block", "FireworksRocketEntity", "firework_rocket", "ArmorStand", "armor_stand", "Boat", "oak_boat", "MinecartRideable",
				"minecart", "MinecartChest", "chest_minecart", "MinecartFurnace", "furnace_minecart", "MinecartTNT", "tnt_minecart",
				"MinecartHopper", "hopper_minecart", "MinecartSpawner", "spawner_minecart", "MinecartCommandBlock", "command_block_minecart",
				"PigZombie", "zombified_piglin", "CaveSpider", "cave_spider", "LavaSlime", "magma_cube", "EnderDragon", "ender_dragon",
				"WitherBoss", "wither", "MushroomCow", "mooshroom", "SnowMan", "snow_golem", "Ozelot", "ocelot", "VillagerGolem", "iron_golem",
				"EnderCrystal", "end_crystal", "EntityHorse", "horse"};
		for (int index = 0; index < names.length; index += 2) {
			NEWER.put(names[index], names[index + 1]);
		}
		KINDS.addAll(Arrays.asList(HORSES));
		TAGS.put("arrows", entity -> entity instanceof EntityArrow);
		TAGS.put(BOAT, entity -> entity instanceof EntityBoat);
		TAGS.put("skeletons", entity -> entity instanceof EntitySkeleton);
		TAGS.put("zombies", entity -> entity instanceof EntityZombie);
		TAGS.put("undead", entity -> is(entity, EnumCreatureAttribute.UNDEAD));
		TAGS.put("arthropod", entity -> is(entity, EnumCreatureAttribute.ARTHROPOD));
	}

	private EntityNames() {
	}

	private static boolean is(final Entity entity, final EnumCreatureAttribute attribute) {
		return entity instanceof EntityLivingBase && ((EntityLivingBase) entity).getCreatureAttribute() == attribute;
	}

	/** The name without a namespace. */
	public static String of(final Entity entity) {
		if (entity instanceof EntityPlayer) {
			return "player";
		}
		if (entity instanceof EntityHorse) {
			return HORSES[Math.min(Math.max(((EntityHorse) entity).getHorseType(), 0), HORSES.length - 1)];
		}
		if (entity instanceof EntitySkeleton && ((EntitySkeleton) entity).getSkeletonType() == 1) {
			return "wither_skeleton";
		}
		if (entity instanceof EntityGuardian && ((EntityGuardian) entity).isElder()) {
			return "elder_guardian";
		}
		if (entity.getClass() == EntityZombie.class && ((EntityZombie) entity).isVillager()) {
			return "zombie_villager";
		}
		String name = EntityList.getEntityString(entity);
		if (name == null) {
			return entity instanceof EntityMinecart ? "minecart" : "";
		}
		return newer(name);
	}

	/**
	 * What tells whether an entity is one of these, which may also be names of 1.8.9 and groups.
	 *
	 * @throws JsonParseException if there is a name or group that 1.8.9 does not know
	 */
	public static Predicate<Entity> parse(final List<String> names) {
		Predicate<Entity> any = entity -> names.contains(of(entity)) || names.contains(EntityList.getEntityString(entity));
		for (String name : names) {
			// Boats had one name for all kinds of wood until 1.21.2.
			if (name.startsWith(TAG) || name.equals(BOAT)) {
				Predicate<Entity> group = TAGS.get(Fields.plain(name.substring(name.startsWith(TAG) ? TAG.length() : 0)));
				if (group == null) {
					throw new JsonParseException("1.8.9 has no group of entities " + name);
				}
				any = any.or(group);
			} else if (!exists(name)) {
				throw new JsonParseException("1.8.9 has no entity " + name);
			}
		}
		return any;
	}

	/** The newer names of everything that 1.8.9 has. */
	public static List<String> all() {
		return Stream.concat(KINDS.stream(), EntityList.stringToClassMapping.keySet().stream().map(EntityNames::newer)).distinct().sorted()
				.collect(Collectors.toList());
	}

	public static List<String> groups() {
		return TAGS.keySet().stream().sorted().collect(Collectors.toList());
	}

	/** A new entity of the kind with this name, which may also be one of 1.8.9; null if there is no such kind. */
	public static Entity create(final String name, final World world) {
		if (name.equals("lightning_bolt") || name.equals("LightningBolt")) {
			return new EntityLightningBolt(world, 0.0, 0.0, 0.0);
		}
		for (String old : EntityList.stringToClassMapping.keySet()) {
			if (name.equals(old) || name.equals(newer(old))) {
				return EntityList.createEntityByName(old, world);
			}
		}
		if (name.equals("wither_skeleton")) {
			EntitySkeleton skeleton = new EntitySkeleton(world);
			skeleton.setSkeletonType(1);
			return skeleton;
		}
		if (name.equals("elder_guardian")) {
			EntityGuardian guardian = new EntityGuardian(world);
			guardian.setElder(true);
			return guardian;
		}
		if (name.equals("zombie_villager")) {
			EntityZombie zombie = new EntityZombie(world);
			zombie.setVillager(true);
			return zombie;
		}
		int type = Arrays.asList(HORSES).indexOf(name);
		if (type < 0) {
			return null;
		}
		EntityHorse horse = new EntityHorse(world);
		horse.setHorseType(type);
		return horse;
	}

	/** The newer name of what 1.8.9 calls {@code name}. */
	public static String newer(final String name) {
		return NEWER.getOrDefault(name, name.toLowerCase(Locale.ROOT));
	}

	private static boolean exists(final String name) {
		return KINDS.contains(name) || EntityList.stringToClassMapping.keySet().stream()
				.anyMatch(old -> name.equals(old) || name.equals(newer(old)));
	}
}
