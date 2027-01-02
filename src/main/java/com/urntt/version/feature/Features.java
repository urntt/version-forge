package com.urntt.version.feature;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The registry of every feature, in the order the settings screen lists them. It is the only place that lists them:
 * the configuration, the settings screen, the network sync, the command, and the tests all read it. {@code
 * docs/behavior.md} records how each one behaves in each version and where that behavior lives in the game's code. The
 * ids are those of urntt/version, so that both mods understand each other's suggestions.
 */
public final class Features {
	/**
	 * When a small velocity counts as zero: each axis below 0.005 in 1.8.9, a horizontal speed below 0.003 now. It sets
	 * the highest jump (1.24919 blocks in 1.8.9, 1.25220 now) and how far the player slides after letting go.
	 */
	public static final Feature VELOCITY_CUTOFF = Feature.of("velocity_cutoff", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_9);

	/**
	 * The order in which a player's movement is resolved against blocks: always Y, X, Z in 1.8.9; Y and then the larger
	 * horizontal axis first now. It decides where a player ends up after moving diagonally into a corner.
	 */
	public static final Feature COLLISION_ORDER = Feature.of("collision_order", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_14);

	/**
	 * How a player steps up: 1.8.9 raises the whole box from where it was before the move by the step height, which lets a
	 * player who lands next to a full block step onto it; now the tops of nearby blocks are tried from where the player
	 * lands. 1.7.10 raised the box too, but only by 0.5 blocks instead of 0.6.
	 */
	public static final Feature STEP_UP = Feature.ofAll("step_up", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_21);

	/**
	 * How sneaking keeps a player on an edge: 1.8.9 only checks on the ground, with the whole box lowered by one block; now
	 * a thin layer below the feet is checked down to the step height, also just after leaving the ground.
	 */
	public static final Feature SNEAK_EDGE = Feature.of("sneak_edge", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_11);

	/**
	 * The block whose friction slows a player on the ground: in 1.8.9 the one under the player's center, now the one that
	 * holds the player up.
	 */
	public static final Feature MOVEMENT_BLOCK = Feature.of("movement_block", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_15);

	/** Whether holding jump climbs a ladder: only walking into it climbs in 1.8.9; now jumping does too. */
	public static final Feature LADDER_JUMP = Feature.of("ladder_jump", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_14);

	/** How far the player moves before the client tells the server: 0.03 blocks in 1.8.9, 0.0002 now. */
	public static final Feature POSITION_PACKETS = Feature.of("position_packets", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_18_2);

	/** Whether brushing a wall stops sprinting: any wall does in 1.8.9; now only one that is run into. */
	public static final Feature SPRINT_WALLS = Feature.of("sprint_walls", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_18);

	/**
	 * Whether sneaking or using an item stops sprinting: both slow the forward input below 0.8 in 1.8.9, which stops it; now
	 * they only keep it from starting.
	 */
	public static final Feature SPRINT_SLOW_INPUT = Feature.of("sprint_slow_input", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_14_2);

	/**
	 * Whether blindness and shallow water stop sprinting: neither does in 1.8.9, where blindness only keeps it from
	 * starting; now both stop it and keep it from starting.
	 */
	public static final Feature SPRINT_BLIND_WATER = Feature.of("sprint_blind_water", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_21_5);

	/**
	 * Starting to sprint by double-tapping forward: in 1.8.9 only on the ground, and only using an item cancels a first tap;
	 * now also in the air, and walking backward or sneaking cancels it too. In 1.7.10, letting go of the sneak key while
	 * forward was held counted as a tap.
	 */
	public static final Feature SPRINT_START = Feature.ofAll("sprint_start", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_21_5);

	/** How long a sprint lasts: 600 ticks in 1.8.9, after which only a held sprint key starts the next one; now forever. */
	public static final Feature SPRINT_LIMIT = Feature.of("sprint_limit", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_9);

	/**
	 * When sneaking slows the player: in 1.8.9 exactly while the sneak key is held, also while flying; now while the player
	 * crouches, which starts and ends a tick after the key, and never while flying.
	 */
	public static final Feature SNEAK_SLOWDOWN = Feature.of("sneak_slowdown", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_15);

	/**
	 * The eye height while sneaking: 1.54 in 1.8.9 (1.62 minus 0.08), 1.27 in 26.4.1. In 1.7.10 only the client lowered the
	 * eyes to 1.54; on the server they stayed at 1.62, so arrows started above the crosshair.
	 */
	public static final Feature SNEAK_EYE = Feature.ofAll("sneak_eye", Category.MOVEMENT, Kind.SERVER_RULE, Protocol.V1_14);

	/** The player's box while sneaking: 0.6 x 1.8 in 1.8.9, where sneaking does not change it, 0.6 x 1.5 in 26.4.1. */
	public static final Feature SNEAK_BOX = Feature.of("sneak_box", Category.MOVEMENT, Kind.SERVER_RULE, Protocol.V1_14);

	/** Whether players swim when they sprint under water, and crawl in gaps one block high, as in 26.4.1. */
	public static final Feature POSES = Feature.of("poses", Category.MOVEMENT, Kind.SERVER_RULE, Protocol.V1_14);

	/** Whether sprinting doubles the speed of flying: not in 1.7.10; since 1.8 it does. */
	public static final Feature FLY_SPRINT = Feature.ofOldest("fly_sprint", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** How fast a player sinks in water: in 1.8.9, 0.02 per tick after the drag; now a sixteenth of the gravity, 0.005. */
	public static final Feature WATER_SINKING = Feature.of("water_sinking", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** The water's drag on a sprinting player: 0.8 as for walking in 1.8.9; now 0.9, so sprinting is faster in water. */
	public static final Feature WATER_SPRINT_DRAG = Feature.of("water_sprint_drag", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/**
	 * How water currents push a player: in 1.8.9 always with the full 0.014 along the sum of the currents; now with
	 * their average, weaker where the water is shallow or the currents disagree.
	 */
	public static final Feature WATER_CURRENT = Feature.of("water_current", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** Whether the sneak key pulls a player down in water: not in 1.8.9; now by 0.04 more in each tick. */
	public static final Feature WATER_DESCEND = Feature.of("water_descend", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** Whether ladders climb in water: not in 1.8.9, where climbing only happened out of water. */
	public static final Feature WATER_LADDER = Feature.of("water_ladder", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_14);

	/** Whether an open trapdoor above a ladder can be climbed like the ladder: not in 1.8.9, where players stopped below it. */
	public static final Feature TRAPDOOR_LADDER = Feature.of("trapdoor_ladder", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_9);

	/**
	 * Which fluid blocks a player counts as being in. In 1.8.9, any water block that the box shrunk by 0.4 at the top and
	 * bottom touches, whatever the water's height, and any lava block that the box shrunk by 0.4 at the top and bottom
	 * and 0.1 at the sides touches; now any fluid that reaches above the bottom of the whole box. Both sides apply it:
	 * the server decides falling into water and burning in lava with it.
	 */
	public static final Feature FLUID_BOX = Feature.of("fluid_box", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** Jumping in a fluid: in 1.8.9 always swimming up; now a jump from the ground where the fluid is 0.4 blocks deep or less. */
	public static final Feature FLUID_JUMP = Feature.of("fluid_jump", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** The lift of 0.3 out of a fluid at a wall with room above: in 1.8.9 without jumping; now only while jumping or swimming. */
	public static final Feature FLUID_LEDGE = Feature.of("fluid_ledge", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V26_4);

	/** The drag in lava: 0.5 in every direction in 1.8.9; now 0.8 up and down where the lava is 0.4 blocks deep or less. */
	public static final Feature LAVA_MOVEMENT = Feature.of("lava_movement", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_16);

	/** Whether flowing lava pushes a player: not in 1.8.9. */
	public static final Feature LAVA_CURRENT = Feature.of("lava_current", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_16);

	/**
	 * How soul sand slows a player: in 1.8.9, every soul sand block the box touches multiplied the horizontal speed by
	 * 0.4, so walking on a seam slowed twice; now only the block the player stands on counts, once.
	 */
	public static final Feature SOUL_SAND = Feature.of("soul_sand", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_15);

	/**
	 * Which blocks a move touches: in 1.8.9 only the blocks the box is in after the tick's movement, so a fast move
	 * through a cobweb, a vine, or a ladder passes them by; now every block along the move. Both sides apply it: the
	 * server clears the fall distance and deals block damage with it.
	 */
	public static final Feature BLOCK_PATH = Feature.of("block_path", Category.MOVEMENT, Kind.CLIENT_FEEL, Protocol.V1_21_5);

	/**
	 * How entities that touch push each other apart: in 1.8.9 mobs push each other from 0.2 blocks away, and nothing pushes
	 * a player; now they have to touch, and mobs and other players push the player too.
	 */
	public static final Feature ENTITY_PUSH = Feature.of("entity_push", Category.MOVEMENT, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * How the camera follows the player's eye height: at once in 1.8.9; over a few ticks now. In 1.7.10 it moved down within a
	 * tick and back up over a few.
	 */
	public static final Feature SNEAK_CAMERA = Feature.displayAll("sneak_camera", Category.CAMERA);

	/** Whether view bobbing also tilts the camera with the vertical speed in the air: it does in 1.8.9, not now. */
	public static final Feature BOB_PITCH = Feature.display("bob_pitch", Category.CAMERA);

	/**
	 * Which way the camera tilts when the player is hurt: always the same way in 1.8.9, whose client is not told where the hit
	 * came from; now it depends on that.
	 */
	public static final Feature HURT_TILT = Feature.display("hurt_tilt", Category.CAMERA);

	/**
	 * Where the game looks for the block and the entity the player aims at: in 1.8.9 along the head's yaw, which is up to a tick
	 * behind the camera's; along the camera's now, as in 1.7.10.
	 */
	public static final Feature TARGET_LAG = Feature.of("target_lag", Category.CAMERA, Kind.CLIENT_FEEL, Protocol.V1_11)
			.likeNewestIn(GameVersion.V1_7_10);

	/**
	 * How the game reads the mouse: in 1.8.9 through the system's cursor, so the pointer speed and acceleration apply; now the
	 * mouse's own movement.
	 */
	public static final Feature MOUSE_INPUT = Feature.display("mouse_input", Category.CAMERA);

	/** When the cinematic camera follows the mouse: once per tick in 1.8.9, every frame now. */
	public static final Feature CINEMATIC_CAMERA = Feature.display("cinematic_camera", Category.CAMERA);

	/** When view bobbing follows the player's speed: right after the movement in 1.8.9, a tick later now. */
	public static final Feature BOB_TIMING = Feature.display("bob_timing", Category.CAMERA);

	/** How much the water in front of the camera hides while the player's eyes are under water: half in 1.8.9, a tenth now. */
	public static final Feature WATER_OVERLAY = Feature.display("water_overlay", Category.CAMERA);

	/**
	 * How far the player sees under water: a few blocks in 1.8.9, more with Respiration and Water Breathing; now 24 blocks at
	 * first and up to 96 as the eyes get used to it. In 1.7.10, Water Breathing helped less than in 1.8.9.
	 */
	public static final Feature WATER_FOG = Feature.displayAll("water_fog", Category.CAMERA);

	/**
	 * The fog that hides where the world ends: over the last quarter of the view distance in 1.8.9, over the last tenth of
	 * it now, with a little haze before.
	 */
	public static final Feature DISTANCE_FOG = Feature.display("distance_fog", Category.CAMERA);

	/**
	 * Whether rain makes the air foggy: not in 1.8.9; now a little over all of the view, as long as the player sees the sky.
	 */
	public static final Feature RAIN_FOG = Feature.display("rain_fog", Category.CAMERA);

	/**
	 * The fog of the Nether and the End: from the camera to at most 96 blocks away in 1.8.9; now from 10 to 96 blocks in the
	 * Nether, and none in the End unless its dragon lives.
	 */
	public static final Feature NETHER_FOG = Feature.display("nether_fog", Category.CAMERA);

	/**
	 * How far the player sees in lava: about a block in 1.8.9, whatever protects them; now 1 block, 5 with Fire Resistance,
	 * and far for spectators.
	 */
	public static final Feature LAVA_FOG = Feature.display("lava_fog", Category.CAMERA);

	/**
	 * Whether the light around the player darkens the fog: in 1.8.9 it does, the more the shorter the view distance; less in
	 * 1.7.10, and not at all now.
	 */
	public static final Feature DARK_FOG = Feature.displayAll("dark_fog", Category.CAMERA);

	/**
	 * Whether fog closes in on players near the bottom of the world where no light comes from the sky: in 1.7.10 it did,
	 * except in creative mode and superflat worlds; not since 1.8.
	 */
	public static final Feature VOID_FOG = Feature.ofOldest("void_fog", Category.CAMERA, Kind.DISPLAY);

	/** Whether gray specks float in the lowest seven blocks of the world: in 1.7.10 they did; not since 1.8. */
	public static final Feature VOID_PARTICLES = Feature.ofOldest("void_particles", Category.CAMERA, Kind.DISPLAY);

	/**
	 * The colors of light: yellowish light of blocks and gray nights in 1.8.9; now warmer light of blocks, and nights that
	 * are darker and bluer.
	 */
	public static final Feature LIGHTMAP = Feature.display("lightmap", Category.CAMERA);

	/** How high the clouds are: 128 blocks in 1.8.9, 192 since 1.17. */
	public static final Feature CLOUD_HEIGHT = Feature.display("cloud_height", Category.CAMERA);

	/**
	 * What the sky is like below the horizon: a dark blue plane, and black for those below sea level, in 1.8.9; now the
	 * color of the fog, which also hides the sun and the stars there.
	 */
	public static final Feature SKY_BELOW = Feature.display("sky_below", Category.CAMERA);

	/** How much bigger than its box an entity is to aim at: 0.1 blocks on every side in 1.8.9, nothing now. */
	public static final Feature TARGET_MARGIN = Feature.of("target_margin", Category.COMBAT_FEEL, Kind.CLIENT_FEEL, Protocol.V1_9);

	/**
	 * How far a player in creative mode reaches entities: 5 blocks now; in 1.8.9 up to where they look into the last block of
	 * those 5, which is up to a block closer.
	 */
	public static final Feature CREATIVE_REACH = Feature.of("creative_reach", Category.COMBAT_FEEL, Kind.CLIENT_FEEL, Protocol.V1_20_5);

	/**
	 * What follows a click that hits nothing: 1.8.9 ignores the attack key for 10 ticks or until it is let go, so mining a block
	 * after a miss starts late and a second click within the same tick is lost; 1.7.10 went on.
	 */
	public static final Feature MISS_DELAY = Feature.ofOldest("miss_delay", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/**
	 * What the player targets when an entity too far away to hit is in front of a block within reach: nothing in 1.8.9; the block
	 * in 1.7.10, which only looked for entities within reach.
	 */
	public static final Feature TARGET_BEHIND = Feature.ofOldest("target_behind", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/**
	 * Whether the client moves mobs by their speed itself: 1.8.9 only follows the server's positions; in 1.7.10 it did, with
	 * gravity, friction, and collisions, so a mob flew off at once when it was hit.
	 */
	public static final Feature MOB_MOTION = Feature.ofOldest("mob_motion", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/**
	 * How players and mobs follow the positions the server sends: in 1.8.9 straight to the newest one within 3 ticks; now along
	 * every one of them.
	 */
	public static final Feature ENTITY_LERP = Feature.of("entity_lerp", Category.COMBAT_FEEL, Kind.CLIENT_FEEL, Protocol.V26_3);

	/**
	 * Whether the first-person hand dips after every swing and rises as the attack charges: not in 1.8.9, which had no
	 * cooldown to show.
	 */
	public static final Feature HAND_DIP = Feature.display("hand_dip", Category.COMBAT_FEEL);

	/**
	 * Whether a hit's damage depends on how long the attacker waited: not in 1.8.9; now attacks have to charge, which a bar
	 * below the crosshair shows.
	 */
	public static final Feature ATTACK_COOLDOWN = Feature.of("attack_cooldown", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether a sword's hit also hurts those next to the target: not in 1.8.9; now it does, on the ground. */
	public static final Feature SWEEP = Feature.of("sweep", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether a sprinting player can land a critical hit: yes in 1.8.9, no now. */
	public static final Feature CRITS = Feature.of("crits", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * How hits push their target: in 1.8.9 also upwards in the air, with knockback resistance as a chance to ignore it, and
	 * the extra knockback of sprinting and the Knockback enchantment added with a little lift on top; now resistance weakens
	 * it, and only targets on the ground are lifted. 1.7.10 did as 1.8.9, but kept a hit player's speed on the server, so
	 * that the next hit added to it.
	 */
	public static final Feature KNOCKBACK = Feature.ofAll("knockback", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_16);

	/** The exhaustion a hit costs the attacker: 0.3 in 1.8.9, 0.1 now. */
	public static final Feature ATTACK_EXHAUSTION = Feature.of("attack_exhaustion", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);

	/**
	 * What jumping, swimming, walking, mining, damage, and the Hunger effect cost: a fraction of it since 1.11, and walking
	 * nothing.
	 */
	public static final Feature EXHAUSTION = Feature.of("exhaustion", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);

	/**
	 * The damage of swords, axes, pickaxes, and shovels: in 1.8.9, 4, 3, 2, and 1 plus the material's bonus of 0 to 3, on top
	 * of the wielder's own; now swords deal 1 less and axes the most.
	 */
	public static final Feature WEAPONS = Feature.of("weapons", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Sharpness's damage: 1.25 for each level in 1.8.9; now 1, and 0.5 for each further level. */
	public static final Feature SHARPNESS = Feature.of("sharpness", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * Strength and Weakness: in 1.8.9, Strength multiplied the damage of attacks by 1 + 1.3 for each level, and Weakness took
	 * 0.5 for each; now Strength adds 3 and Weakness takes 4.
	 */
	public static final Feature STRENGTH = Feature.of("strength", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** How armor reduces damage: by 4 percent for each point in 1.8.9; now by less for harder hits, against which toughness helps. */
	public static final Feature ARMOR = Feature.of("armor", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** How the armor's protection enchantments add up: with a random part in 1.8.9; now by a fixed amount for each level. */
	public static final Feature PROTECTION = Feature.of("protection", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * Natural regeneration: in 1.8.9, 1 health every 80 ticks from 18 food on for 3 exhaustion; now for 6, and players who are
	 * full heal quickly from their saturation.
	 */
	public static final Feature REGEN = Feature.of("regen", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);

	/** What the enchanted golden apple gives: Regeneration V and Absorption I in 1.8.9, Regeneration II and Absorption IV now. */
	public static final Feature NOTCH_APPLE = Feature.of("notch_apple", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * How long splash potions last and whom they reach: three quarters of the time in 1.8.9, by how far the feet are; now
	 * all of it, by how far the body is.
	 */
	public static final Feature SPLASH_POTIONS = Feature.of("splash_potions", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** How long Poison II and the extended Poison and Regeneration last: shorter since 1.9. */
	public static final Feature POTION_TIMES = Feature.of("potion_times", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether a sword can block: in 1.8.9 it can, which halves the damage taken (plus a half); now it cannot. */
	public static final Feature SWORD_BLOCK = Feature.of("sword_block", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** What a bobber does to those it hits: in 1.8.9, 0 damage with knockback before it hooks them; now it only hooks them. */
	public static final Feature ROD_HIT = Feature.of("rod_hit", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);

	/** Whether the bobber of a fishing rod hooks dropped items, which reeling in then pulls to the player: not in 1.8.9. */
	public static final Feature HOOK_ITEMS = Feature.of("hook_items", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_10);

	/**
	 * Where fishing rods catch treasure: in any water in 1.8.9, only with open water around the bobber since 1.16.
	 */
	public static final Feature OPEN_WATER = Feature.of("open_water", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_16);

	/** How far an arrow of a bow with Punch pushes whoever resists knockback: as far as others in 1.8.9; now less far. */
	public static final Feature PUNCH_RESISTANCE = Feature.of("punch_resistance", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_19);

	/** Whether what a player shoots or throws also has the player's own speed: not in 1.8.9, since 1.9 it does. */
	public static final Feature SHOOTER_MOTION = Feature.of("shooter_motion", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * By how much arrows and thrown items miss: normally distributed in 1.8.9, so without a limit; within a fixed range
	 * since 1.19.
	 */
	public static final Feature PROJECTILE_SPREAD = Feature.of("projectile_spread", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_19);

	/**
	 * Whether water that a player only passes through within a tick takes away their fall: not in 1.8.9, where they have to
	 * be in it at the end of the tick; now it does.
	 */
	public static final Feature WATER_FALL = Feature.of("water_fall", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V26_4);

	/**
	 * How fall damage is rounded: in 1.8.9, the fall distance less 3 blocks was rounded up, so any longer fall hurt; now it is
	 * rounded down.
	 */
	public static final Feature FALL_DAMAGE = Feature.of("fall_damage", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_21_5);

	/**
	 * For how long nothing hurts a player who has just appeared: three seconds in 1.8.9, only while the world loads since
	 * 1.21.4.
	 */
	public static final Feature RESPAWN_PROTECTION = Feature.of("respawn_protection", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_21_4);

	/**
	 * Who turns farmland into dirt by falling on it: any mob or player in 1.8.9, none as small as a chicken since 1.9.
	 */
	public static final Feature TRAMPLING = Feature.of("trampling", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** How air comes back above the water: all of it at once in 1.8.9, within 75 ticks now. */
	public static final Feature AIR_REFILL = Feature.of("air_refill", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);

	/** How much of its speed an arrow keeps in each tick in water: 0.8 in 1.7.10, 0.6 in 1.8.9. */
	public static final Feature ARROW_WATER = Feature.ofOldest("arrow_water", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether peaceful difficulty fills up the food bar: not in 1.7.10, where it only heals; it does both in 1.8.9. */
	public static final Feature PEACEFUL_FOOD = Feature.ofOldest("peaceful_food", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How exactly the server tells where others are: in 32nds of a block and from 1/8 of a block on in 1.8.9; now in 4096ths
	 * of a block, at almost any move.
	 */
	public static final Feature ENTITY_PRECISION = Feature.of("entity_precision", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * How soon a player can throw another ender pearl: at once in 1.8.9; now after a second. Now creative players can throw
	 * them too.
	 */
	public static final Feature PEARL_COOLDOWN = Feature.of("pearl_cooldown", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** How far you fall onto beds and hay: as onto any block in 1.8.9; now beds halve the fall, and hay takes 80 percent of the damage. */
	public static final Feature SOFT_LANDING = Feature.of("soft_landing", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_12);

	/** Whether beds throw players and mobs back up: not in 1.8.9; now they do, unless one sneaks. */
	public static final Feature BED_BOUNCE = Feature.of("bed_bounce", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_12);

	/**
	 * How slime blocks throw back what lands on them: in 1.8.9 as fast as it fell, with the gravity of the whole tick; now
	 * with that of the part before the landing, which is a little higher, and dropped items bounce too.
	 */
	public static final Feature SLIME_BOUNCE = Feature.of("slime_bounce", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V26_2);

	/** When a bed becomes the place to respawn: after sleeping in it in 1.8.9; now with a click at any time. */
	public static final Feature BED_SPAWN = Feature.of("bed_spawn", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_15);

	/** In which light monsters spawn: in 1.8.9 up to 7 from blocks and the sky; now light from blocks keeps them away entirely. */
	public static final Feature SPAWN_DARK = Feature.of("spawn_dark", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_18);

	/**
	 * How skeletons fight with their bows: from where they stand in 1.8.9, walking around their target and at full power
	 * since 1.9.
	 */
	public static final Feature SKELETON_FIGHT = Feature.of("skeleton_fight", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether baby zombies burn in daylight: not in 1.8.9, since 1.13 they do. */
	public static final Feature BABY_ZOMBIE_SUN = Feature.of("baby_zombie_sun", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);

	/** Whether experience orbs of the same value become one: not in 1.8.9; now they do, and are still collected one by one. */
	public static final Feature ORB_MERGE = Feature.of("orb_merge", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_17);

	/** Whether a sign's text can be changed later: not in 1.8.9; now with a click. */
	public static final Feature SIGN_EDIT = Feature.of("sign_edit", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_20);

	/** How long a chat message or command can be: 100 characters in 1.8.9, 256 now. */
	public static final Feature CHAT_LENGTH = Feature.of("chat_length", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);
	/** Whether {@code /locate} finds villages, strongholds, and the other structures. */
	public static final Feature LOCATE_COMMAND = Feature.of("locate_command", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);
	/** Whether {@code /tick} freezes the world, moves it step by step, and changes its speed. */
	public static final Feature TICK_COMMAND = Feature.of("tick_command", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_20_3);

	/** What players can achieve: 1.8.9's fixed list; now trees that data packs can add to. */
	public static final Feature ADVANCEMENTS = Feature.of("advancements", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_12);

	/** Whether {@code /recipe} teaches players recipes and makes them forget them. */
	public static final Feature RECIPE_COMMAND = Feature.of("recipe_command", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_12);

	/**
	 * Commands: since 1.13, {@code /execute} puts together as whom, where, and whether a command runs, and can store what comes
	 * of it. The form of 1.8.9 goes on to work.
	 */
	public static final Feature EXECUTE_COMMAND = Feature.of("execute_command", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: since 1.13, selectors have {@code distance=..5}, {@code limit}, {@code nbt}, {@code @s}, and others. */
	public static final Feature TARGET_SELECTORS = Feature.of("target_selectors", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: since 1.13, {@code ^1 ^ ^3} is a place to the left and in front of whoever runs the command. */
	public static final Feature LOCAL_COORDINATES = Feature.of("local_coordinates", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: the forms of {@code /effect} and {@code /experience}, and blocks like {@code wool[color=red]}, since 1.13. */
	public static final Feature COMMAND_FORMS = Feature.of("command_forms", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: {@code /data}, {@code /item}, and {@code /tag}, which look into and change what things save, since 1.13. */
	public static final Feature DATA_COMMANDS = Feature.of("data_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: {@code /attribute}, {@code /damage}, {@code /ride}, {@code /rotate}, and others, since 1.15. */
	public static final Feature ENTITY_COMMANDS = Feature.of("entity_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_15);
	/** Commands: {@code /fillbiome}, {@code /forceload}, and {@code /place}, since 1.13. */
	public static final Feature WORLD_COMMANDS = Feature.of("world_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: since 1.12, files in data packs can contain commands, which run together. */
	public static final Feature FUNCTION_COMMANDS = Feature.of("function_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_12);
	/** Commands: {@code /team} and {@code /teammsg}, and teams whose members do not push each other, since 1.13. */
	public static final Feature TEAM_COMMANDS = Feature.of("team_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Commands: {@code /bossbar}, {@code /stopsound}, and {@code /stopwatch}, the first of which came with 1.9. */
	public static final Feature DISPLAY_COMMANDS = Feature.of("display_commands", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether the Glowing effect exists and clients outline glowing entities through walls. */
	public static final Feature GLOWING = Feature.of("glowing", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);
	/** Whether the effects Levitation and Slow Falling exist. */
	public static final Feature LEVITATION = Feature.of("levitation", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_13);
	/** Whether the enchantment Mending exists, which repairs items with experience. */
	public static final Feature MENDING = Feature.of("mending", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);
	/** Whether the enchantment Sweeping Edge exists, for {@link #SWEEP}. */
	public static final Feature SWEEPING_EDGE = Feature.of("sweeping_edge", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11_1);
	/** Whether the enchantments Frost Walker, Soul Speed, and Swift Sneak exist, the last of which came with 1.19. */
	public static final Feature WALKER_ENCHANTS = Feature.of("walker_enchants", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_19);
	/** Whether the enchantments Curse of Binding and Curse of Vanishing exist. */
	public static final Feature CURSES = Feature.of("curses", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_11);
	/** Whether splash potions can be marked to leave a cloud behind. */
	public static final Feature LINGERING_POTIONS = Feature.of("lingering_potions", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);
	/** Whether arrows can carry a potion. */
	public static final Feature TIPPED_ARROWS = Feature.of("tipped_arrows", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** A ladder's thickness: 2/16 of a block in 1.8.9; now 3/16. */
	public static final Feature LADDER_SHAPE = Feature.of("ladder_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * A lily pad's shape: in 1.8.9 the whole block wide and 0.25/16 high, and boats passed through it; now 14/16 wide and
	 * 1.5/16 high.
	 */
	public static final Feature LILY_PAD_SHAPE = Feature.of("lily_pad_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_9);

	/** Farmland's collision: a whole block in 1.8.9, although it looks 15/16 high as now. */
	public static final Feature FARMLAND_SHAPE = Feature.of("farmland_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_10);

	/**
	 * The shape of glass panes and iron bars: in 1.8.9 a pane that connects to nothing was a cross the whole block wide, and
	 * a pane with one arm ended at the center; now a lone pane is a post, and every pane has one.
	 */
	public static final Feature PANE_SHAPE = Feature.of("pane_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_9);

	/** The eye on an end portal frame: 6/16 of a block wide in 1.8.9, and not part of the outline; now 8/16. */
	public static final Feature END_PORTAL_FRAME_SHAPE =
			Feature.of("end_portal_frame_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** A brewing stand's shape: in 1.8.9 its base was the whole block wide, and its outline only the base; now 14/16 wide. */
	public static final Feature BREWING_STAND_SHAPE =
			Feature.of("brewing_stand_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** A cauldron's shape: in 1.8.9 its floor was 5/16 high, without legs, and its outline the whole block; now 4/16. */
	public static final Feature CAULDRON_SHAPE = Feature.of("cauldron_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/**
	 * A hopper's shape: in 1.8.9 a base 10/16 high and the whole block wide, and its outline the whole block; now a bowl
	 * with its floor at 11/16 on a narrow funnel.
	 */
	public static final Feature HOPPER_SHAPE = Feature.of("hopper_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** An anvil's shape: one box 12/16 wide in 1.8.9; now a base, a waist, and a top 10/16 wide. */
	public static final Feature ANVIL_SHAPE = Feature.of("anvil_shape", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/**
	 * How much Mining Fatigue slows breaking: by 0.3 to the power of its level now; in 1.8.9 the levels III and IV took
	 * 0.0027 and 0.00081, ten times as slow. In 1.7.10 each level took away 0.2 of the speed, all of it from level V on.
	 */
	public static final Feature MINING_FATIGUE = Feature.ofAll("mining_fatigue", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V26_3);

	/**
	 * What carpets and cakes collide as: in 1.7.10 carpets had no height, so that players stood in them, and cakes were
	 * 7/16 high; since 1.8 as they look, 1/16 and 8/16.
	 */
	public static final Feature CARPET_SHAPE = Feature.ofOldest("carpet_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * Whether all blocks of a type share one box, which parts of the game change at the same time and sometimes forget to
	 * set (MC-73302), or each state of a block has its own.
	 */
	public static final Feature BLOCK_BOXES = Feature.of("block_boxes", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_9);

	/** Where trapdoors hold: only at the side of a block in 1.8.9, without which they fall; now anywhere. */
	public static final Feature FREE_TRAPDOOR = Feature.of("free_trapdoor", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_9);

	/** Whether fence gates, pumpkins, jack o'lanterns, flower pots, and beds need a solid block below them; now not. */
	public static final Feature FREE_PLACING = Feature.of("free_placing", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/**
	 * What holds torches, levers, ladders, rails, and the like: opaque blocks and some that the game lists in 1.8.9; now
	 * every block whose face there is whole, such as glass.
	 */
	public static final Feature ATTACHING = Feature.of("attaching", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** Which chests make up a large one: all that are next to each other, or the ones that a player puts together; now those. */
	public static final Feature CHEST_PAIRS = Feature.of("chest_pairs", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/**
	 * What a full bucket aims at: in 1.8.9 only blocks that stop a player, so it pours behind grass and flowers; now what the
	 * crosshair is at, so it pours next to them.
	 */
	public static final Feature BUCKET_AIM = Feature.of("bucket_aim", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** Whether slabs, stairs, fences, and the like can have water in them. */
	public static final Feature WATERLOGGING = Feature.of("waterlogging", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** How much light a block of water or ice takes away: 3 levels in 1.8.9, 1 since 1.13. */
	public static final Feature WATER_LIGHT = Feature.of("water_light", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/** What the water above soul sand does: nothing in 1.8.9; now it lifts what is in it and lets it breathe. */
	public static final Feature BUBBLE_COLUMNS = Feature.of("bubble_columns", Category.BLOCKS, Kind.SERVER_RULE, Protocol.V1_13);

	/**
	 * How much of a crop the player aims at: in 1.8.9 the lowest 4/16 of the block at any age, and stems 4/16 wide; now as
	 * high as the crop looks, and stems 2/16 wide.
	 */
	public static final Feature CROP_OUTLINE = Feature.of("crop_outline", Category.BLOCKS, Kind.CLIENT_FEEL, Protocol.V1_9);

	/**
	 * What of fences and walls the player aims at: in 1.8.9 one box around the post and everything it connects to, with
	 * the empty corners between them; now only the post and the parts it connects with.
	 */
	public static final Feature FENCE_OUTLINE = Feature.of("fence_outline", Category.BLOCKS, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** What of redstone wire the player aims at: in 1.8.9 the whole block's floor; now the middle and the connections. */
	public static final Feature WIRE_OUTLINE = Feature.of("wire_outline", Category.BLOCKS, Kind.CLIENT_FEEL, Protocol.V1_13);

	/**
	 * Where the player aims at small blocks: in 1.8.9 flowers in the middle of the block although they are drawn beside it,
	 * and bigger torches, levers, tripwire hooks, vines on several sides, and rails on slopes, but lower tripwire on the
	 * ground; now closer to how they look.
	 */
	public static final Feature SMALL_OUTLINE = Feature.of("small_outline", Category.BLOCKS, Kind.CLIENT_FEEL, Protocol.V1_13);

	/** The outline drawn around stairs: in 1.8.9 the whole block, although the player aimed at their shape; now that shape. */
	public static final Feature STAIR_OUTLINE = Feature.display("stair_outline", Category.BLOCKS);

	/**
	 * Whether a player can mine and use an item at the same time: in 1.7.10 holding attack kept breaking a block during an
	 * item's use, swinging the arm, and an item could be used while a block was being broken, so blocking with a sword
	 * and mining went together; 1.8 stopped both, as now.
	 */
	public static final Feature MINING_WHILE_USING = Feature.ofOldest("mining_while_using", Category.BLOCKS, Kind.CLIENT_FEEL);

	/**
	 * How a spawner draws its spinning mob: in 1.8.9 every mob at a scale of 0.4375, tilted around a point 0.4 above the
	 * spawner's bottom, so lower in the cage; now at 0.53125 divided by the mob's largest size.
	 */
	public static final Feature SPAWNER_MOB = Feature.display("spawner_mob", Category.BLOCKS);

	/**
	 * How a beacon draws its beam: in 1.8.9 a glow 0.6 wide turning at 2.149 degrees a tick, the same width from any
	 * distance, up to the top of the world; now a glow 0.5 wide at 2.25 degrees a tick, wider from afar, 2048 blocks up.
	 */
	public static final Feature BEACON_BEAM = Feature.display("beacon_beam", Category.BLOCKS);

	/**
	 * How an end portal draws its surface: in 1.8.9 sixteen layers on its top, whose texture moves with the camera's
	 * height and position as if they lay deeper below; now a pattern fixed on the screen, on its top and its bottom.
	 */
	public static final Feature END_PORTAL = Feature.display("end_portal", Category.BLOCKS);

	/** The sounds of attacking: none in 1.8.9; now strong, sweeping, critical, knockback, and no damage. */
	public static final Feature ATTACK_SOUNDS = Feature.display("attack_sounds", Category.BLOCKS);

	/** The sound of putting on armor: none in 1.8.9; now one for each material. */
	public static final Feature ARMOR_SOUNDS = Feature.display("armor_sounds", Category.BLOCKS);

	/**
	 * What the world sounds like: rain, chests, doors, note blocks, animals, and more. 1.8.9's own; now many newer
	 * recordings.
	 */
	public static final Feature SOUNDS = Feature.display("sounds", Category.BLOCKS);

	/**
	 * What blocks of 1.8.9 sound like that share the sounds of stone, wood, grass, or sand; now they have their own.
	 */
	public static final Feature BLOCK_SOUNDS = Feature.display("block_sounds", Category.BLOCKS);

	/**
	 * What is silent in 1.8.9, such as buckets, placed doors and seeds, item frames, enchanting tables, beacons, squids, and witches;
	 * now most of what happens has a sound.
	 */
	public static final Feature MORE_SOUNDS = Feature.display("more_sounds", Category.BLOCKS);

	/**
	 * The background music, and when it plays: 1.8.9's songs; now more, and other ones in some biomes and under water.
	 */
	public static final Feature MUSIC = Feature.display("music", Category.BLOCKS);

	/**
	 * How items sit in the hand in first person: in 1.8.9, fishing rods are held like other items, 0.1 blocks higher than
	 * in 26.4.1, trapdoors and daylight detectors 0.0125 blocks lower, pressure plates in the middle of their space, and
	 * blocks with a front show a side; 26.4.1 turns those by 90 degrees and fence gates back. 1.7.10 held flat
	 * items at a slightly different place, size, and angle, a sword's handle 0.15 blocks away, turned blocks by 90
	 * degrees, so that furnaces, pumpkins, and chests showed their backs, and stretched a drawn bow another way.
	 */
	public static final Feature FIRST_PERSON_ITEMS = Feature.displayAll("first_person_items", Category.ANIMATIONS);

	/**
	 * How items sit in the hand in third person: in 1.8.9 flat items faced the other way, bows were larger, and fishing
	 * rods, fences, fence gates, buttons, anvils, carpets, and blaze rods sat differently; slim arms held items half a
	 * pixel further out. In 1.7.10 every item sat differently, for example swords up to 0.3 blocks away, and a fishing rod
	 * that was cast looked like a stick. An arm that blocks with a sword did not follow the head in either version, and
	 * 1.7.10 turned the sword instead of the arm.
	 */
	public static final Feature THIRD_PERSON_ITEMS = Feature.displayAll("third_person_items", Category.ANIMATIONS);

	/**
	 * Where a sneaking player's item sits in third person: in 1.8.9 it did not move down with the arm but 0.2 blocks
	 * along it, about half a pixel from the hand; now it stays in the hand.
	 */
	public static final Feature SNEAK_HELD_ITEM =
			Feature.display("sneak_held_item", Category.ANIMATIONS).likeNewestIn(GameVersion.V1_7_10);

	/**
	 * How low sneaking players are drawn: now 2/16 of a block lower; 1.8.9 did not lower the player's own body, in third
	 * person and in the inventory. 1.7.10 did neither, and bent the body over without lowering it, 3/16 higher.
	 */
	public static final Feature OWN_SNEAK_OFFSET = Feature.displayAll("own_sneak_offset", Category.ANIMATIONS);

	/**
	 * When the first-person hand dips as an item is used: in 1.8.9 only when the use changed the item or its count, so not
	 * for blocking, eating, drawing a bow, or casting a rod; now at every use.
	 */
	public static final Feature USE_DIP = Feature.display("use_dip", Category.ANIMATIONS);

	/**
	 * Whether the arm swings when the player uses an item in the air or interacts with an entity: in 1.8.9 only when
	 * casting a fishing rod or lighting a creeper, besides clicks on blocks; now for most uses.
	 */
	public static final Feature USE_SWING = Feature.display("use_swing", Category.ANIMATIONS);

	/** Whether the arm swings when the player drops an item: not in 1.8.9; now it does. */
	public static final Feature DROP_SWING = Feature.display("drop_swing", Category.ANIMATIONS);

	/**
	 * Whether the first-person hand goes down and up again when the item in it changes but stays the same kind: in 1.7.10
	 * not for a different count, name, or enchantment, for example after picking up more of a block; since 1.8 it does.
	 */
	public static final Feature HELD_COUNT = Feature.ofOldest("held_count", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether the first-person hand goes down and up again when only the wear of the item in it changes: in 1.8.9 it does,
	 * which shows when the client and the server disagree about a tool with Unbreaking; in 26.4.1 not.
	 */
	public static final Feature HELD_WEAR = Feature.display("held_wear", Category.ANIMATIONS);

	/**
	 * Where a fishing line starts: in first person, 1.7.10 and 1.8.9 used a fixed point near the eyes that turned with the
	 * head, 0.8 and 0.35 blocks ahead; now it follows the rod on the screen, at any field of view. In third person,
	 * 1.7.10's started 0.05 blocks further ahead and did not move down with a sneaking player.
	 */
	public static final Feature ROD_LINE = Feature.displayAll("rod_line", Category.ANIMATIONS);

	/** How red hurt and dying mobs and players turn: 40% in 1.7.10; 30% since 1.8. */
	public static final Feature HURT_TINT = Feature.ofOldest("hurt_tint", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * The shimmer of enchanted items and armor: upright stripes in two layers that move against each other in 1.8.9, which
	 * 1.7.10 drew twice as wide and dimmer on held items, and brighter in screens; now one slow pattern of crossed stripes.
	 */
	public static final Feature GLINT = Feature.displayAll("glint", Category.ANIMATIONS);
	/** Whether potions with an effect glint as if they were enchanted. */
	public static final Feature POTION_GLINT = Feature.display("potion_glint", Category.ANIMATIONS);
	/** The colors of potions and their particles, some of which hardly differed. */
	public static final Feature POTION_COLORS = Feature.display("potion_colors", Category.ANIMATIONS);
	/**
	 * The particles of someone with several effects: in 1.8.9 all in one mixed color; now each in the color of one of the
	 * effects, and half as many.
	 */
	public static final Feature EFFECT_PARTICLES = Feature.display("effect_particles", Category.ANIMATIONS);

	/**
	 * The textures of the blocks and items that 1.8.9 has: its own, or those that the newer release draws the same blocks
	 * and items with, most of which are from 1.14.
	 */
	public static final Feature BLOCK_ITEM_TEXTURES = Feature.display("block_item_textures", Category.ANIMATIONS);

	/** The same for mobs and the skins of players without one of their own. */
	public static final Feature MOB_TEXTURES = Feature.display("mob_textures", Category.ANIMATIONS);

	/**
	 * Whether the first-person swing shows while the player blocks, eats, drinks, or draws a bow: in 1.7.10 the item
	 * turned with the swing in its pose, the look of block-hitting; 1.8 kept the pose still, as now.
	 */
	public static final Feature SWING_WHILE_USING = Feature.ofOldest("swing_while_using", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Where an item flies when it is picked up: in 1.7.10 1.12 blocks above the player's own feet, and half a block below
	 * others'; in 1.8.9 half a block above the feet; now halfway up to the eyes.
	 */
	public static final Feature PICKUP_ANIM = Feature.displayAll("pickup_anim", Category.ANIMATIONS);

	/**
	 * How thrown items look: in 1.8.9 with their middle where they are, seen from the back; now, as in 1.7.10, an eighth of
	 * a block higher and seen from the front.
	 */
	public static final Feature THROWN_ITEMS =
			Feature.display("thrown_items", Category.ANIMATIONS).likeNewestIn(GameVersion.V1_7_10);

	/**
	 * How fireballs look: in 1.8.9 2 blocks wide, those of blazes half a block, without depth, and as bright from every
	 * side; now three quarters of that, and darker from some sides.
	 */
	public static final Feature FIREBALLS = Feature.display("fireballs", Category.ANIMATIONS);

	/**
	 * How dropped items look: in 1.8.9, flat ones touch the ground and blocks hover an eighth of a block above it; in 1.7.10
	 * both touched it, and stacks showed more or fewer copies; in 26.4.1 everything hovers a 16th above the ground, and
	 * flat copies are closer together than Forge puts them.
	 */
	public static final Feature DROPPED_ITEMS = Feature.displayAll("dropped_items", Category.ANIMATIONS);

	/**
	 * Whether dropped flat items are sprites that face the player, as 1.7.10 drew them with fast graphics; otherwise they
	 * spin and have depth. 1.7.10 only did so with that option, which was off by default, so its preset leaves this alone.
	 */
	public static final Feature FLAT_DROPPED_ITEMS =
			Feature.ofOldest("flat_dropped_items", Category.ANIMATIONS, Kind.DISPLAY).likeNewestIn(GameVersion.V1_7_10);

	/**
	 * Where the bits of a broken block come from: from all of the cube around it in 1.8.9, from its own shape now.
	 */
	public static final Feature BREAK_PARTICLES = Feature.display("break_particles", Category.ANIMATIONS);

	/**
	 * Whether dark hearts jump out of whom a player hits hard: not in 1.8.9, one for each heart of damage since 1.9.
	 */
	public static final Feature DAMAGE_HEARTS = Feature.display("damage_hearts", Category.ANIMATIONS);

	/**
	 * How far players turn their heads before the body follows: up to 75 degrees in 1.8.9, 50 since 1.9, and 15 while
	 * blocking.
	 */
	public static final Feature BODY_TURN = Feature.display("body_turn", Category.ANIMATIONS);

	/**
	 * How capes hang: in 1.8.9 they swing as far as they like, cut into chestplates, and stay behind when their wearer
	 * sneaks.
	 */
	public static final Feature CAPE = Feature.display("cape", Category.ANIMATIONS);

	/**
	 * How names above players and mobs are drawn: larger and hardly seen through blocks in 1.8.9, and lower for those who
	 * sneak.
	 */
	public static final Feature NAME_TAGS = Feature.display("name_tags", Category.ANIMATIONS);

	/**
	 * The air bubbles above the hunger bar: in 1.8.9 only underwater and only those that are left; now also while the air
	 * comes back, with empty ones for the air that is gone and a sound when one pops.
	 */
	public static final Feature AIR_BUBBLES = Feature.display("air_bubbles", Category.HUD);

	/**
	 * The status effect icons in the top right corner of the HUD, which came with 1.9; 1.8.9 only lists effects in the
	 * inventory.
	 */
	public static final Feature HUD_EFFECTS = Feature.display("hud_effects", Category.HUD);

	/**
	 * Where the inventory lists status effects: in 1.8.9 the inventory moves right and the list takes its left side; now the
	 * inventory stays in the middle and the list takes the right side, shortened when narrow.
	 */
	public static final Feature INVENTORY_EFFECTS = Feature.display("inventory_effects", Category.HUD);

	/**
	 * The color of a damaged item's durability bar: in 1.8.9 mixed from red to green, olive halfway, over a dark track; now
	 * by hue, yellow halfway.
	 */
	public static final Feature DURABILITY_BAR = Feature.display("durability_bar", Category.HUD);

	/**
	 * How tooltips list what an item does for its holder: in 1.8.9 as "+N" lines, the modifier's own amount with Sharpness;
	 * now under a heading for the slot, with the player's own damage added, and also for armor.
	 */
	public static final Feature TOOLTIP_ATTRIBUTES = Feature.display("tooltip_attributes", Category.HUD);

	/**
	 * The color of the name that shows when the player switches items: white in 1.8.9; now that of the rarity, as in the
	 * tooltip.
	 */
	public static final Feature ITEM_NAME_COLOR = Feature.display("item_name_color", Category.HUD);

	/** Whether messages above the hotbar, such as what a jukebox plays, have a shadow: not in 1.8.9; now they do. */
	public static final Feature ACTION_BAR_SHADOW = Feature.display("action_bar_shadow", Category.HUD);

	/**
	 * How the hearts flash: in 1.7.10 twice within 10 ticks after damage, never after healing, and without the hearts just
	 * lost; since 1.8 for 20 ticks after damage and 10 after healing, with the lost hearts shown.
	 */
	public static final Feature HEART_FLASH = Feature.ofOldest("heart_flash", Category.HUD, Kind.DISPLAY);

	/** The hunger bar in a vehicle: in 1.8.9 hidden in every one; now only where it gives way to a mount's health. */
	public static final Feature BOAT_FOOD = Feature.display("boat_food", Category.HUD);

	/** The crosshair in third person: 1.8.9 draws it; now it is only drawn in first person. */
	public static final Feature CROSSHAIR_F5 = Feature.display("crosshair_f5", Category.HUD);

	/** How far the chat ends above the bottom of the screen: 28 pixels in 1.8.9; now 40, above the armor bar. */
	public static final Feature CHAT_POSITION = Feature.display("chat_position", Category.HUD);

	/**
	 * The player list: in 1.7.10 a grid with a slot for every player the server has room for, without heads, a header, or a
	 * footer; since 1.8 only the players who are there, sorted, with all of these.
	 */
	public static final Feature TAB_LIST = Feature.ofOldest("tab_list", Category.HUD, Kind.DISPLAY);

	/** Picking a block that is not in the hotbar: does nothing in survival mode in 1.8.9; now it comes from the inventory. */
	public static final Feature PICK_INVENTORY = Feature.of("pick_inventory", Category.HUD, Kind.CLIENT_FEEL, Protocol.V1_9);

	/** Using armor while wearing another piece: does nothing in 1.8.9; now they swap. */
	public static final Feature ARMOR_SWAP = Feature.of("armor_swap", Category.HUD, Kind.CLIENT_FEEL, Protocol.V1_19_4);

	/** The health of bosses at the top of the screen: 1.8.9 has one bar for all of them; now each has its own. */
	public static final Feature BOSS_BARS = Feature.display("boss_bars", Category.HUD);

	/** The pictures of buttons, the title, and icons on screens that the newer release draws differently. */
	public static final Feature SCREEN_TEXTURES = Feature.display("screen_textures", Category.HUD);

	/**
	 * What blocks, items, mobs, effects, and enchantments are called in the player's language: 1.8.9's names; now the newer
	 * ones.
	 */
	public static final Feature NAMES = Feature.display("names", Category.HUD);

	/** The sizes of the interface: three and "auto" in 1.8.9; now every one that fits on the screen, also odd ones in Chinese. */
	public static final Feature GUI_SCALE = Feature.display("gui_scale", Category.HUD);

	/** What F3 does with other keys: since 1.10 it also shows chunk borders, since 1.13 it copies locations, blocks, and entities. */
	public static final Feature DEBUG_KEYS = Feature.display("debug_keys", Category.HUD);

	/** The screen that F3 and F4 open to select a game mode, which came with 1.16. */
	public static final Feature MODE_SWITCHER = Feature.display("mode_switcher", Category.HUD);

	/** The nine hotbars that creative players can save and load with two keys and a number, which came with 1.12. */
	public static final Feature SAVED_HOTBARS = Feature.display("saved_hotbars", Category.HUD);
	/** The pages of the creative inventory. */
	public static final Feature CREATIVE_TABS = Feature.display("creative_tabs", Category.HUD);

	/** The list of a villager's trades next to them, which came with 1.14. */
	public static final Feature TRADE_LIST = Feature.of("trade_list", Category.HUD, Kind.CLIENT_FEEL, Protocol.V1_14);

	/** The book that lists the recipes next to the inventory and the crafting table, which came with 1.12. */
	public static final Feature RECIPE_BOOK = Feature.of("recipe_book", Category.HUD, Kind.CLIENT_FEEL, Protocol.V1_12);

	/** Whether that book only lists what the player has learned and points out what is new, of which a message tells. */
	public static final Feature NEW_RECIPES = Feature.display("new_recipes", Category.HUD);

	/** The list of words that can come next in a command, which opens while the player types since 1.13. */
	public static final Feature COMMAND_HINTS = Feature.display("command_hints", Category.HUD);

	/**
	 * What tells that the game saves the player's own world: nothing in 1.8.9; now a text in the corner of the screen.
	 */
	public static final Feature SAVING_INDICATOR = Feature.display("saving_indicator", Category.HUD);

	/**
	 * The second hand of players, which holds an item of its own, swaps with the main hand, and does something when that
	 * does not. It came with 1.9.
	 */
	public static final Feature OFFHAND = Feature.of("offhand", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/**
	 * Boats: since 1.9, two can sit in one, each of its oars is rowed on its own, it does not break when it hits something, and
	 * whoever rows it moves it on their own client.
	 */
	public static final Feature BOATS = Feature.of("boats", Category.SERVER_RULES, Kind.SERVER_RULE, Protocol.V1_9);

	/** Every feature. */
	public static final List<Feature> ALL = Collections.unmodifiableList(Arrays.asList(
			VELOCITY_CUTOFF, COLLISION_ORDER, STEP_UP, SNEAK_EDGE, MOVEMENT_BLOCK, LADDER_JUMP, POSITION_PACKETS,
			SPRINT_WALLS, SPRINT_SLOW_INPUT, SPRINT_BLIND_WATER, SPRINT_START, SPRINT_LIMIT, SNEAK_SLOWDOWN, SNEAK_EYE,
			SNEAK_BOX, POSES, FLY_SPRINT, WATER_SINKING, WATER_SPRINT_DRAG, WATER_CURRENT, WATER_DESCEND, WATER_LADDER,
			TRAPDOOR_LADDER, FLUID_BOX, FLUID_JUMP, FLUID_LEDGE, LAVA_MOVEMENT, LAVA_CURRENT, SOUL_SAND, BLOCK_PATH, ENTITY_PUSH,
			SNEAK_CAMERA, BOB_PITCH, HURT_TILT, TARGET_LAG, MOUSE_INPUT, CINEMATIC_CAMERA, BOB_TIMING,
			WATER_OVERLAY, WATER_FOG, DISTANCE_FOG, RAIN_FOG, NETHER_FOG, LAVA_FOG, DARK_FOG, VOID_FOG, VOID_PARTICLES, LIGHTMAP, CLOUD_HEIGHT, SKY_BELOW, TARGET_MARGIN, CREATIVE_REACH, MISS_DELAY, TARGET_BEHIND, MOB_MOTION, ENTITY_LERP, HAND_DIP, ATTACK_COOLDOWN, SWEEP, CRITS,
			KNOCKBACK, ATTACK_EXHAUSTION, EXHAUSTION, WEAPONS, SHARPNESS, STRENGTH, ARMOR, PROTECTION, REGEN, NOTCH_APPLE, SPLASH_POTIONS, POTION_TIMES, SWORD_BLOCK,
			ROD_HIT, HOOK_ITEMS, OPEN_WATER, PUNCH_RESISTANCE, SHOOTER_MOTION, PROJECTILE_SPREAD, WATER_FALL, FALL_DAMAGE, RESPAWN_PROTECTION, TRAMPLING, AIR_REFILL, ARROW_WATER, PEACEFUL_FOOD,
			ENTITY_PRECISION, PEARL_COOLDOWN, SOFT_LANDING, BED_BOUNCE, SLIME_BOUNCE, BED_SPAWN, SPAWN_DARK, SKELETON_FIGHT, BABY_ZOMBIE_SUN, ORB_MERGE,
			SIGN_EDIT, CHAT_LENGTH, LOCATE_COMMAND, TICK_COMMAND, ADVANCEMENTS, RECIPE_COMMAND,
			EXECUTE_COMMAND, TARGET_SELECTORS, LOCAL_COORDINATES, COMMAND_FORMS, DATA_COMMANDS, ENTITY_COMMANDS, WORLD_COMMANDS,
			FUNCTION_COMMANDS, TEAM_COMMANDS, DISPLAY_COMMANDS,
			OFFHAND, BOATS, GLOWING, LEVITATION, MENDING, SWEEPING_EDGE, WALKER_ENCHANTS, CURSES, LINGERING_POTIONS,
			TIPPED_ARROWS, LADDER_SHAPE, LILY_PAD_SHAPE,
			FARMLAND_SHAPE, PANE_SHAPE, END_PORTAL_FRAME_SHAPE, BREWING_STAND_SHAPE, CAULDRON_SHAPE, HOPPER_SHAPE,
			ANVIL_SHAPE, MINING_FATIGUE, CARPET_SHAPE, BLOCK_BOXES, FREE_TRAPDOOR, FREE_PLACING, ATTACHING, CHEST_PAIRS,
			BUCKET_AIM, WATERLOGGING, WATER_LIGHT, BUBBLE_COLUMNS, CROP_OUTLINE, FENCE_OUTLINE, WIRE_OUTLINE,
			SMALL_OUTLINE, STAIR_OUTLINE, MINING_WHILE_USING, SPAWNER_MOB, BEACON_BEAM, END_PORTAL, ATTACK_SOUNDS,
			ARMOR_SOUNDS, SOUNDS, BLOCK_SOUNDS, MORE_SOUNDS, MUSIC, FIRST_PERSON_ITEMS, THIRD_PERSON_ITEMS, SNEAK_HELD_ITEM, OWN_SNEAK_OFFSET, USE_DIP, USE_SWING,
			DROP_SWING, HELD_COUNT, HELD_WEAR, ROD_LINE, HURT_TINT, GLINT, POTION_GLINT, POTION_COLORS, EFFECT_PARTICLES, BLOCK_ITEM_TEXTURES,
			MOB_TEXTURES, SWING_WHILE_USING, PICKUP_ANIM, THROWN_ITEMS,
			FIREBALLS, DROPPED_ITEMS, FLAT_DROPPED_ITEMS, BREAK_PARTICLES, DAMAGE_HEARTS, BODY_TURN, CAPE, NAME_TAGS, AIR_BUBBLES, HUD_EFFECTS, INVENTORY_EFFECTS, DURABILITY_BAR,
			TOOLTIP_ATTRIBUTES, ITEM_NAME_COLOR, ACTION_BAR_SHADOW, HEART_FLASH, BOAT_FOOD, CROSSHAIR_F5, CHAT_POSITION, TAB_LIST, PICK_INVENTORY, ARMOR_SWAP,
			BOSS_BARS, SCREEN_TEXTURES, NAMES, GUI_SCALE, DEBUG_KEYS, MODE_SWITCHER, SAVED_HOTBARS, CREATIVE_TABS,
			TRADE_LIST, RECIPE_BOOK, NEW_RECIPES, COMMAND_HINTS, SAVING_INDICATOR));

	private static final Map<String, Feature> BY_ID = byId();

	private Features() {
	}

	public static Optional<Feature> byId(final String id) {
		return Optional.ofNullable(BY_ID.get(id));
	}

	private static Map<String, Feature> byId() {
		Map<String, Feature> features = new LinkedHashMap<>();
		for (Feature feature : ALL) {
			if (features.put(feature.id(), feature) != null) {
				throw new IllegalStateException("Two features have the id " + feature.id());
			}
		}
		return features;
	}
}
