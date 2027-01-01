package com.urntt.version.gamerule;

import net.minecraft.world.GameRules;
import net.minecraft.world.World;

/**
 * The game rules that newer versions have and 1.8.9 lacks: their names in {@code /gamerule}, spelled like 1.8.9's own as
 * they were before 26.4.1's underscores, and their defaults, with which the game behaves like 1.8.9, along with 26.4.1's
 * where those differ. This is the single source of the rules; {@code docs/behavior.md} describes them.
 *
 * <p>Like 1.8.9's own rules, they belong to the world, are saved with it, and only the server follows them. The world a
 * client shows always has the defaults.
 */
public enum NewerGameRule {
	ALLOW_ENTERING_NETHER_USING_PORTALS("allowEnteringNetherUsingPortals", true),
	BLOCK_EXPLOSION_DROP_DECAY("blockExplosionDropDecay", true),
	COMMAND_BLOCKS_ENABLED("commandBlocksEnabled", true),
	/** The most blocks one {@code /fill} or {@code /clone} may cover. */
	COMMAND_MODIFICATION_BLOCK_LIMIT("commandModificationBlockLimit", 32768, 1),
	DISABLE_PLAYER_MOVEMENT_CHECK("disablePlayerMovementCheck", false),
	DO_IMMEDIATE_RESPAWN("doImmediateRespawn", false),
	/** Whether players can only craft what they have unlocked. */
	DO_LIMITED_CRAFTING("doLimitedCrafting", false),
	DO_VINES_SPREAD("doVinesSpread", true),
	DO_WEATHER_CYCLE("doWeatherCycle", true),
	DROWNING_DAMAGE("drowningDamage", true),
	ENDER_PEARLS_VANISH_ON_DEATH("enderPearlsVanishOnDeath", true),
	FALL_DAMAGE("fallDamage", true),
	FIRE_DAMAGE("fireDamage", true),
	/** How close a player has to be for fire to spread; {@link #EVERYWHERE} needs none. */
	FIRE_SPREAD_RADIUS_AROUND_PLAYER("fireSpreadRadiusAroundPlayer", NewerGameRule.EVERYWHERE, 128, NewerGameRule.EVERYWHERE),
	/** Whether neutral mobs leave a player alone who has died. */
	FORGIVE_DEAD_PLAYERS("forgiveDeadPlayers", false, true),
	GLOBAL_SOUND_EVENTS("globalSoundEvents", true),
	LAVA_SOURCE_CONVERSION("lavaSourceConversion", false),
	/** Whether players with the mod see where the others are. */
	LOCATOR_BAR("locatorBar", false, true),
	/** How many entities may push against each other before they suffocate; 0 never harms them. */
	MAX_ENTITY_CRAMMING("maxEntityCramming", 0, 24, 0),
	MOB_EXPLOSION_DROP_DECAY("mobExplosionDropDecay", true),
	PLAYERS_NETHER_PORTAL_CREATIVE_DELAY("playersNetherPortalCreativeDelay", 0, 0),
	PLAYERS_NETHER_PORTAL_DEFAULT_DELAY("playersNetherPortalDefaultDelay", 80, 0),
	/** The share of the players that has to sleep to skip the night; above 100, nobody can. */
	PLAYERS_SLEEPING_PERCENTAGE("playersSleepingPercentage", NewerGameRule.EVERYONE, 0),
	PVP("pvp", true),
	/** The most layers of snow that pile up while it snows. */
	SNOW_ACCUMULATION_HEIGHT("snowAccumulationHeight", 1, 0),
	SPAWN_MONSTERS("spawnMonsters", true),
	/** How far from the world's spawn point players appear; {@link #FORGE_AREA} keeps the area Forge 1.8.9 uses. */
	SPAWN_RADIUS("spawnRadius", NewerGameRule.FORGE_AREA, 10, NewerGameRule.FORGE_AREA),
	SPAWNER_BLOCKS_ENABLED("spawnerBlocksEnabled", true),
	/** Whether the world loads and makes chunks for players who only watch. */
	SPECTATORS_GENERATE_CHUNKS("spectatorsGenerateChunks", true),
	TNT_EXPLODES("tntExplodes", true),
	TNT_EXPLOSION_DROP_DECAY("tntExplosionDropDecay", true, false),
	/** Whether neutral mobs that a player hurts attack any player. */
	UNIVERSAL_ANGER("universalAnger", false),
	WATER_SOURCE_CONVERSION("waterSourceConversion", true);

	public static final int EVERYWHERE = -1;
	public static final int EVERYONE = 100;
	public static final int FORGE_AREA = -1;

	private final String id;
	private final String defaultValue;
	private final String newerDefaultValue;
	private final GameRules.ValueType type;
	private final int minimum;

	NewerGameRule(final String id, final boolean defaultValue) {
		this(id, defaultValue, defaultValue);
	}

	NewerGameRule(final String id, final boolean defaultValue, final boolean newerDefaultValue) {
		this(id, Boolean.toString(defaultValue), Boolean.toString(newerDefaultValue), GameRules.ValueType.BOOLEAN_VALUE, 0);
	}

	NewerGameRule(final String id, final int defaultValue, final int minimum) {
		this(id, defaultValue, defaultValue, minimum);
	}

	NewerGameRule(final String id, final int defaultValue, final int newerDefaultValue, final int minimum) {
		this(id, Integer.toString(defaultValue), Integer.toString(newerDefaultValue), GameRules.ValueType.NUMERICAL_VALUE, minimum);
	}

	NewerGameRule(final String id, final String defaultValue, final String newerDefaultValue, final GameRules.ValueType type, final int minimum) {
		this.id = id;
		this.defaultValue = defaultValue;
		this.newerDefaultValue = newerDefaultValue;
		this.type = type;
		this.minimum = minimum;
	}

	/** The rule's name in {@code /gamerule} and in the saved world. */
	public String id() {
		return this.id;
	}

	public String defaultValue() {
		return this.defaultValue;
	}

	/** The default of 26.4.1's rule. */
	public String newerDefaultValue() {
		return this.newerDefaultValue;
	}

	public boolean isNumber() {
		return this.type == GameRules.ValueType.NUMERICAL_VALUE;
	}

	/** The smallest number the rule accepts. */
	public int minimum() {
		return this.minimum;
	}

	/** Whether the rule is on in {@code world}. */
	public boolean isOn(final World world) {
		return world.getGameRules().getBoolean(this.id);
	}

	/** The rule's number in {@code world}. */
	public int number(final World world) {
		return Math.max(world.getGameRules().getInt(this.id), this.minimum);
	}

	/** Adds every rule with its default to {@code rules}, so that a saved world's values get their types. */
	public static void addTo(final GameRules rules) {
		for (NewerGameRule rule : values()) {
			rules.addGameRule(rule.id, rule.defaultValue, rule.type);
		}
	}

	/** The rule named {@code id}, or {@code null} for one of 1.8.9's or another mod's. */
	public static NewerGameRule byId(final String id) {
		for (NewerGameRule rule : values()) {
			if (rule.id.equals(id)) {
				return rule;
			}
		}
		return null;
	}
}
