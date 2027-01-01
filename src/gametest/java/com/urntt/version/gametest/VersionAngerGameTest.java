package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.function.Function;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

/** Tests whom neutral mobs go for with {@link NewerGameRule#UNIVERSAL_ANGER} and {@link NewerGameRule#FORGIVE_DEAD_PLAYERS}. */
final class VersionAngerGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final int TICKS = 100;
	/** Mobs look for players at random moments. None stays angry for a shorter time than this. */
	private static final int LONGEST_TICKS = 390;
	private static final String NOBODY = "nobody";

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		// Endermen forget about everyone in the sun.
		context.runCommand("time set 18000");
		GameRuleValues.moveToOrigin(context);
		context.runCommand("difficulty normal");
		for (Kind kind : Kind.values()) {
			checkAnger(context, kind);
		}
		for (Kind kind : Kind.values()) {
			checkForgiving(context, kind);
		}
		checkRevenge(context);
		context.leaveWorld();
	}

	/** Who the two mobs go for after the player has hit one of them and is then out of reach. */
	private static void checkAnger(final ClientGameTestContext context, final Kind kind) {
		GameRuleValues.reset(context, NewerGameRule.UNIVERSAL_ANGER);
		String usual = fight(context, kind, true, kind.usual);
		String hunting = fight(context, kind, false, "");
		GameRuleValues.set(context, NewerGameRule.UNIVERSAL_ANGER, true);
		String angry = fight(context, kind, true, kind.angry);
		GameRuleValues.reset(context, NewerGameRule.UNIVERSAL_ANGER);
		LOGGER.info("Anger of {}: {} and {} by default, {} with the rule", kind, hunting, usual, angry);
		check(hunting.startsWith("player"), "a " + kind + " should go for the player who hit it, but it has " + hunting);
		check(usual.equals(kind.usual), "the two " + kind + "s should have " + kind.usual + " by default, but have " + usual);
		check(angry.equals(kind.angry), "the two " + kind + "s should have " + kind.angry + " with the rule, but have " + angry);
	}

	/**
	 * Hits the first of two mobs. Another player who did nothing stands close to both.
	 *
	 * @param isGone whether the player who hit it cannot be attacked any more
	 * @param expected what to wait for a bit longer, or nothing
	 * @return the targets of both mobs, while nobody can really be hurt
	 */
	private static String fight(final ClientGameTestContext context, final Kind kind, final boolean isGone, final String expected) {
		// Whoever fought before may have knocked the player out of reach.
		GameRuleValues.moveToOrigin(context);
		int other = SecondPlayer.join(context, player -> lookDown(player));
		int[] mobs = context.computeOnServer(server -> {
			invincible(player(server));
			invincible(SecondPlayer.get(server, other));
			return new int[] {spawn(server, kind, 4.5, 7.5), spawn(server, kind, 6.5, 7.5)};
		});
		GameRuleValues.waitForServer(context, 10);
		context.runOnServer(server -> {
			mob(server, mobs[0]).attackEntityFrom(DamageSource.causePlayerDamage(player(server)), 1.0F);
			if (isGone) {
				player(server).setGameType(WorldSettings.GameType.CREATIVE);
			}
		});
		String[] found = {NOBODY, NOBODY};
		for (int i = 0; i < TICKS || i < LONGEST_TICKS && !expected.isEmpty() && !expected.equals(found[0] + " " + found[1]); i++) {
			GameRuleValues.waitForServer(context, 1);
			context.runOnServer(server -> {
				for (int j = 0; j < mobs.length; j++) {
					EntityLivingBase target = mob(server, mobs[j]).getAttackTarget();
					if (target != null && !target.isDead && !(isGone && target == player(server))) {
						String name = target == player(server) ? "player" : target.getEntityId() == other ? "other" : target.getName();
						if (!name.equals(found[j])) {
							LOGGER.info("{} {} goes for {} at {}", kind, j + 1, name, mob(server, mobs[j]).ticksExisted);
						}
						found[j] = name;
					}
				}
			});
		}
		context.runOnServer(server -> {
			for (int mob : mobs) {
				mob(server, mob).setDead();
			}
			player(server).setGameType(WorldSettings.GameType.SURVIVAL);
		});
		SecondPlayer.leave(context, other);
		return found[0] + " " + found[1];
	}

	/** In the sun, spiders go for nobody but who hit them, and with the rule for nobody at all. */
	private static void checkRevenge(final ClientGameTestContext context) {
		context.runCommand("time set 6000");
		String usual = hitSpider(context);
		GameRuleValues.set(context, NewerGameRule.UNIVERSAL_ANGER, true);
		String angry = hitSpider(context);
		GameRuleValues.reset(context, NewerGameRule.UNIVERSAL_ANGER);
		LOGGER.info("A spider goes for {} by default after the player has hit it, and for {} with the rule", usual, angry);
		check(usual.equals("nobody player"), "a spider should go for the player after they have hit it, but goes for " + usual);
		check(angry.equals("nobody nobody"), "with the rule, a spider should go for nobody, but goes for " + angry);
	}

	/** @return whom a spider goes for before and after the player has hit it */
	private static String hitSpider(final ClientGameTestContext context) {
		GameRuleValues.moveToOrigin(context);
		int id = context.computeOnServer(server -> {
			invincible(player(server));
			return spawn(server, new EntitySpider(world(server)), 4.5, 7.5);
		});
		GameRuleValues.waitForServer(context, 30);
		String before = goesFor(context, id);
		context.runOnServer(server -> mob(server, id).attackEntityFrom(DamageSource.causePlayerDamage(player(server)), 1.0F));
		String after = NOBODY;
		// In the sun, a spider gives up one time in a hundred in each tick.
		for (int tick = 0; tick < 10 && after.equals(NOBODY); tick++) {
			GameRuleValues.waitForServer(context, 1);
			after = goesFor(context, id);
		}
		context.runOnServer(server -> mob(server, id).setDead());
		return before + " " + after;
	}

	private static String goesFor(final ClientGameTestContext context, final int id) {
		return context.computeOnServer(server -> {
			EntityLivingBase target = mob(server, id).getAttackTarget();
			return target == null ? NOBODY : target == player(server) ? "player" : target.getName();
		});
	}

	/** Endermen attack who looks at them. */
	private static void lookDown(final EntityPlayerMP player) {
		player.setPositionAndRotation(4.5, GROUND, 4.5, 0.0F, 90.0F);
	}

	private static void invincible(final EntityPlayerMP player) {
		player.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(1000.0);
		player.setHealth(1000.0F);
	}

	private static int spawn(final MinecraftServer server, final Kind kind, final double x, final double z) {
		return spawn(server, kind.create.apply(world(server)), x, z);
	}

	private static int spawn(final MinecraftServer server, final EntityCreature mob, final double x, final double z) {
		mob.setPosition(x, GROUND, z);
		mob.enablePersistence();
		world(server).spawnEntityInWorld(mob);
		return mob.getEntityId();
	}

	private static EntityCreature mob(final MinecraftServer server, final int id) {
		return (EntityCreature) world(server).getEntityByID(id);
	}

	/** Whether a mob still wants the player after they have died. */
	private static void checkForgiving(final ClientGameTestContext context, final Kind kind) {
		boolean usual = remembersTheDead(context, kind);
		GameRuleValues.set(context, NewerGameRule.FORGIVE_DEAD_PLAYERS, true);
		boolean forgiving = remembersTheDead(context, kind);
		GameRuleValues.reset(context, NewerGameRule.FORGIVE_DEAD_PLAYERS);
		LOGGER.info("The {} remembers who has died: {} by default, {} with the rule", kind, usual, forgiving);
		check(usual == (kind == Kind.PIGMAN), "the " + kind + " should" + (kind == Kind.PIGMAN ? "" : " not") + " remember a dead player by default");
		check(!forgiving, "the " + kind + " should forgive a dead player with the rule");
	}

	private static boolean remembersTheDead(final ClientGameTestContext context, final Kind kind) {
		int other = SecondPlayer.join(context, player -> lookDown(player));
		int id = context.computeOnServer(server -> spawn(server, kind, 4.5, 7.5));
		GameRuleValues.waitForServer(context, 5);
		context.runOnServer(server -> mob(server, id).attackEntityFrom(DamageSource.causePlayerDamage(SecondPlayer.get(server, other)), 1.0F));
		for (int i = 0; i < TICKS && !context.computeOnServer(server -> mob(server, id).getAttackTarget() != null); i++) {
			GameRuleValues.waitForServer(context, 1);
		}
		check(context.computeOnServer(server -> mob(server, id).getAttackTarget() != null), "the " + kind + " should be angry");
		context.runOnServer(server -> SecondPlayer.get(server, other).attackEntityFrom(DamageSource.outOfWorld, 1000.0F));
		GameRuleValues.waitForServer(context, 2);
		SecondPlayer.leave(context, other);
		GameRuleValues.waitForServer(context, 2);
		// The same player is back at once.
		int again = SecondPlayer.join(context, player -> lookDown(player));
		boolean isAfterThem = false;
		for (int i = 0; i < TICKS / 2; i++) {
			GameRuleValues.waitForServer(context, 1);
			isAfterThem |= context.computeOnServer(server -> {
				EntityLivingBase target = mob(server, id).getAttackTarget();
				return target instanceof EntityPlayer && target.getEntityId() == again;
			});
		}
		context.runOnServer(server -> mob(server, id).setDead());
		SecondPlayer.leave(context, again);
		return isAfterThem;
	}

	/** The neutral mobs of 1.8.9, and whom two of them go for when one has been hit by somebody who is gone. */
	private enum Kind {
		WOLF(EntityWolf::new, "nobody nobody", "other other"),
		GOLEM(EntityIronGolem::new, "nobody nobody", "other nobody"),
		ENDERMAN(EntityEnderman::new, "nobody nobody", "other nobody"),
		/** 1.8.9's go for the nearest player if they cannot reach the one who hit them. */
		PIGMAN(EntityPigZombie::new, "other nobody", "other other");

		private final Function<World, EntityCreature> create;
		private final String usual;
		private final String angry;

		Kind(final Function<World, EntityCreature> create, final String usual, final String angry) {
			this.create = create;
			this.usual = usual;
			this.angry = angry;
		}
	}
}
