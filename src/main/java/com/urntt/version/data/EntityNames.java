package com.urntt.version.data;

import com.google.gson.JsonParseException;
import java.lang.reflect.Modifier;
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
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** What newer versions call the entities of 1.8.9, some of which 1.8.9 has only as variants of another. */
public final class EntityNames {
	private static final String TAG = "#";
	private static final String[] HORSES = {"horse", "donkey", "mule", "zombie_horse", "skeleton_horse"};
	/** What 1.8.9 has no name of its own for. */
	private static final Set<String> KINDS = new HashSet<>(Arrays.asList("player", "wither_skeleton", "elder_guardian", "zombie_villager"));
	private static final String BOAT = "boat";
	private static final String LIGHTNING = "lightning_bolt";
	private static final double SKELETON_DAMAGE = 2.0;
	private static final double WITHERED_DAMAGE = 4.0;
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
		return Stream.concat(KINDS.stream(), olderNames().map(EntityNames::newer)).distinct().sorted()
				.collect(Collectors.toList());
	}

	/** The newer names of everything that a command can bring to a world. */
	public static List<String> summonable() {
		return Stream.concat(Stream.of(LIGHTNING), all().stream()).filter(EntityNames::isSummonable).sorted().collect(Collectors.toList());
	}

	/** Whether 1.8.9 has a kind with this name, which may also be one of its own, other than players. */
	public static boolean isSummonable(final String name) {
		return isLightning(name) || older(name) != null;
	}

	/** Lightning, which 1.8.9 does not count as an entity like the others. */
	public static boolean isLightning(final String name) {
		return name.equals(LIGHTNING) || name.equals("LightningBolt");
	}

	public static List<String> groups() {
		return TAGS.keySet().stream().sorted().collect(Collectors.toList());
	}

	/**
	 * A new entity of the kind with this name, which may also be one of 1.8.9, as {@code /summon} makes it: from data, without
	 * which some have nothing to show. Null if there is no such kind.
	 */
	public static Entity create(final String name, final World world) {
		if (isLightning(name)) {
			return new EntityLightningBolt(world, 0.0, 0.0, 0.0);
		}
		String older = older(name);
		if (older == null) {
			return null;
		}
		NBTTagCompound data = new NBTTagCompound();
		data.setString("id", older);
		Entity entity = EntityList.createEntityFromNBT(data, world);
		if (entity != null) {
			setKind(entity, name);
		}
		return entity;
	}

	/** 1.8.9's name of the kind that is called {@code name} in either version, or null. */
	private static String older(final String name) {
		switch (name) {
			case "wither_skeleton":
				return "Skeleton";
			case "elder_guardian":
				return "Guardian";
			case "zombie_villager":
				return "Zombie";
			default:
				return Arrays.asList(HORSES).contains(name) ? "EntityHorse"
						: olderNames().filter(old -> name.equals(old) || name.equals(newer(old))).findAny().orElse(null);
		}
	}

	/** 1.8.9's names of everything that can be in a world; two of its names are for what several kinds have in common. */
	private static Stream<String> olderNames() {
		return EntityList.stringToClassMapping.entrySet().stream().filter(kind -> !Modifier.isAbstract(kind.getValue().getModifiers()))
				.map(Map.Entry::getKey);
	}

	/**
	 * Makes {@code entity} the kind with this name of 26.4.1, if 1.8.9 has it together with others, one of which it chooses
	 * when they come to a world.
	 */
	public static void setKind(final Entity entity, final String name) {
		switch (name) {
			case "zombie":
			case "zombie_villager":
				((EntityZombie) entity).setVillager(name.equals("zombie_villager"));
				break;
			case "elder_guardian":
				((EntityGuardian) entity).setElder(true);
				break;
			case "skeleton":
			case "wither_skeleton":
				arm((EntitySkeleton) entity, name.equals("wither_skeleton"));
				break;
			default:
				int horse = Arrays.asList(HORSES).indexOf(name);
				if (horse >= 0) {
					((EntityHorse) entity).setHorseType(horse);
				}
				break;
		}
	}

	private static void arm(final EntitySkeleton skeleton, final boolean isWithered) {
		skeleton.setSkeletonType(isWithered ? 1 : 0);
		ItemStack held = skeleton.getHeldItem();
		if (held == null || held.getItem() != (isWithered ? Items.stone_sword : Items.bow)) {
			skeleton.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(isWithered ? WITHERED_DAMAGE : SKELETON_DAMAGE);
			// Which also decides how it fights.
			skeleton.setCurrentItemOrArmor(0, new ItemStack(isWithered ? Items.stone_sword : Items.bow));
		}
	}

	/** The newer name of what 1.8.9 calls {@code name}. */
	public static String newer(final String name) {
		return NEWER.getOrDefault(name, name.toLowerCase(Locale.ROOT));
	}

	private static boolean exists(final String name) {
		return KINDS.contains(name) || older(name) != null;
	}
}
