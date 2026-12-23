package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.client.entity.RemoteMovement;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.MovePayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Measures how the client follows the positions of others, and how precisely the server tells it about them. */
final class VersionEntitiesGameTest implements ClientGameTest {
	private static final int ID = 4714;
	private static final double X = 8.5;
	private static final double Z = 8.5;
	/** Vanilla's packets tell positions in 32nds of a block. */
	private static final int PARTS = 32;
	private static final double PRECISION = 1.0E-4;
	private static final double EXACT = 1.0 / 4096.0;
	/** Enough for the server to look at a mob, tell the client, and the client to get there. */
	private static final int FOLLOW_TICKS = 12;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.stand(0.5, Course.GROUND, 0.5, 0.0F);
		checkPath(context);
		checkPlayerPath(context);
		checkTurn(context);
		checkSmallTeleport(context);
		checkToldPath(context);
		checkPrecision(context);
		checkBounce(context, course);
		context.leaveWorld();
	}

	/** A mob goes a block east, and a tick later a block south, too: does it take the corner? */
	private static void checkPath(final ClientGameTestContext context) {
		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			List<Vec3> path = follow(context, EntityPig::new, 5, tick -> {
				if (tick == 0) {
					move(PARTS, 0);
				} else if (tick == 1) {
					move(0, PARTS);
				}
			});
			LOGGER.info("In {}, a mob goes {}", version.id(), path);
			if (version == GameVersion.VANILLA) {
				checkPath(version, path, at(1.0 / 3.0, 0.0), at(5.0 / 9.0, 1.0 / 3.0), at(7.0 / 9.0, 2.0 / 3.0), at(1.0, 1.0), at(1.0, 1.0));
			} else {
				// 5 ticks of way are left when it gets the second step, which it goes in 3 ticks.
				checkPath(version, path, at(1.0 / 3.0, 0.0), at(8.0 / 9.0, 0.0), at(1.0, 4.0 / 9.0), at(1.0, 1.0), at(1.0, 1.0));
			}
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
	}

	/** The server looks at players every 2 ticks, so 26.4.1 follows them in as many. */
	private static void checkPlayerPath(final ClientGameTestContext context) {
		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			List<Vec3> path = follow(context, VersionEntitiesGameTest::otherPlayer, 5, tick -> {
				if (tick == 0) {
					move(PARTS, 0);
				} else if (tick == 1) {
					move(0, PARTS);
				}
			});
			LOGGER.info("In {}, a player goes {}", version.id(), path);
			if (version == GameVersion.VANILLA) {
				checkPath(version, path, at(1.0 / 3.0, 0.0), at(5.0 / 9.0, 1.0 / 3.0), at(7.0 / 9.0, 2.0 / 3.0), at(1.0, 1.0), at(1.0, 1.0));
			} else {
				checkPath(version, path, at(0.5, 0.0), at(1.0, 0.25), at(1.0, 1.0), at(1.0, 1.0), at(1.0, 1.0));
			}
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
	}

	/** A position without a turn does not stop the turn before it in 26.4.1. */
	private static void checkTurn(final ClientGameTestContext context) {
		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			float[] yaw = new float[1];
			follow(context, EntityPig::new, 6, tick -> {
				if (tick == 0) {
					client().getNetHandler().handleEntityMovement(new S14PacketEntity.S16PacketEntityLook(ID, (byte) 64, (byte) 0, true));
				} else if (tick == 1) {
					move(PARTS, 0);
				} else if (tick == 5) {
					yaw[0] = client().theWorld.getEntityByID(ID).rotationYaw;
				}
			});
			LOGGER.info("In {}, a mob told to turn by 90 degrees and then to go on has turned by {}", version.id(), yaw[0]);
			float expected = version == GameVersion.VANILLA ? 30.0F : 90.0F;
			check(Math.abs(yaw[0] - expected) < 0.01F, "a mob told to go on during its turn should turn by " + expected + " degrees in " + version.id()
					+ ", turned by " + yaw[0]);
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
	}

	/** 1.8.9 leaves an entity where it is when it is told to move by less than a 32nd of a block. */
	private static void checkSmallTeleport(final ClientGameTestContext context) {
		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			double off = 0.02;
			List<Vec3> path = follow(context, EntityPig::new, 4, tick -> {
				if (tick == 0) {
					Entity pig = client().theWorld.getEntityByID(ID);
					pig.setPosition(X + off, Course.GROUND, Z);
					client().getNetHandler().handleEntityTeleport(new S18PacketEntityTeleport(ID, (int) (X * PARTS), Course.GROUND * PARTS, (int) (Z * PARTS),
							(byte) 0, (byte) 0, true));
				}
			});
			LOGGER.info("In {}, a mob {} blocks off goes {}", version.id(), off, path);
			double expected = version == GameVersion.VANILLA ? off : 0.0;
			check(Math.abs(path.get(3).xCoord - expected) < PRECISION, "a mob should be " + expected + " blocks off in " + version.id() + ", was at " + path);
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
	}

	/** What a server with the mod tells: how long a step took, where the mob bounced, and to start at once. */
	private static void checkToldPath(final ClientGameTestContext context) {
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.V26_4_1);
		List<Vec3> late = follow(context, EntityPig::new, 5, tick -> {
			if (tick == 0) {
				move(PARTS, 0);
			} else if (tick == 1) {
				tell(Collections.emptyList(), 1, false, null, MovePayload.Follows.PACKET);
				move(0, PARTS);
			}
		});
		LOGGER.info("A mob whose second step took one tick goes {}", late);
		// 3 ticks of way are left, which it goes in 3 ticks.
		checkPath(GameVersion.V26_4_1, late, at(1.0 / 3.0, 0.0), at(2.0 / 3.0, 0.0), at(1.0, 0.0), at(1.0, 1.0), at(1.0, 1.0));

		List<Vec3> immediate = follow(context, EntityPig::new, 5, tick -> {
			if (tick == 0) {
				move(PARTS, 0);
			} else if (tick == 1) {
				tell(Collections.emptyList(), 0, true, null, MovePayload.Follows.PACKET);
				move(0, PARTS);
			}
		});
		LOGGER.info("A mob that starts its second step at once goes {}", immediate);
		checkPath(GameVersion.V26_4_1, immediate, at(1.0 / 3.0, 0.0), at(5.0 / 9.0, 1.0 / 3.0), at(7.0 / 9.0, 2.0 / 3.0), at(1.0, 1.0), at(1.0, 1.0));

		List<Vec3> bounced = follow(context, EntityPig::new, 4, tick -> {
			if (tick == 0) {
				tell(Collections.singletonList(new MovePayload.Step(new Vec3(X, Course.GROUND, Z + 1.0), 1)), 2, false, null, MovePayload.Follows.PACKET);
				move(PARTS, 0);
			}
		});
		LOGGER.info("A mob that was at another place on the way goes {}", bounced);
		checkPath(GameVersion.V26_4_1, bounced, at(0.0, 1.0), at(0.5, 0.5), at(1.0, 0.0), at(1.0, 0.0));

		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			Vec3 place = new Vec3(X + 0.01, Course.GROUND, Z);
			List<Vec3> exact = follow(context, EntityPig::new, 4, tick -> {
				if (tick == 0) {
					tell(Collections.emptyList(), 0, false, place, MovePayload.Follows.NOTHING);
				}
			});
			LOGGER.info("A mob that is told an exact place in {} goes {}", version.id(), exact);
			checkPath(version, exact, at(0.01 / 3.0, 0.0), at(0.02 / 3.0, 0.0), at(0.01, 0.0), at(0.01, 0.0));

			List<Vec3> moved = follow(context, EntityPig::new, 6, tick -> {
				if (tick == 0) {
					tell(Collections.emptyList(), 0, false, new Vec3(X + 1.01, Course.GROUND, Z), MovePayload.Follows.PACKET);
					move(PARTS, 0);
				} else if (tick == 3) {
					// Not where the last exact place was, so it no longer counts.
					move(PARTS, 0);
				}
			});
			LOGGER.info("A mob that is told an exact place with a packet in {} goes {}", version.id(), moved);
			checkNear(at(1.01, 0.0), moved.get(2), "the mob after the exact place in " + version.id());
			checkNear(at(2.0, 0.0), moved.get(5), "the mob after the packet without an exact place in " + version.id());
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
	}

	/** A mob that only the client knows; returns how far it was from its start at the end of each tick. */
	private static List<Vec3> follow(final ClientGameTestContext context, final Function<World, EntityLivingBase> factory, final int ticks,
			final Consumer<Integer> onTick) {
		return context.computeOnClient(client -> {
			EntityLivingBase entity = factory.apply(client.theWorld);
			entity.serverPosX = (int) (X * PARTS);
			entity.serverPosY = Course.GROUND * PARTS;
			entity.serverPosZ = (int) (Z * PARTS);
			entity.setLocationAndAngles(X, Course.GROUND, Z, 0.0F, 0.0F);
			client.theWorld.addEntityToWorld(ID, entity);
			List<Vec3> path = new ArrayList<>();
			for (int tick = 0; tick < ticks; tick++) {
				onTick.accept(tick);
				entity.onUpdate();
				path.add(new Vec3(entity.posX - X, entity.posY - Course.GROUND, entity.posZ - Z));
			}
			client.theWorld.removeEntityFromWorld(ID);
			return path;
		});
	}

	private static EntityLivingBase otherPlayer(final World world) {
		return new EntityOtherPlayerMP(world, new GameProfile(new UUID(0L, ID), "Other"));
	}

	private static Minecraft client() {
		return Minecraft.getMinecraft();
	}

	/** Tells the client that the entity moved, in 32nds of a block. */
	private static void move(final int x, final int z) {
		client().getNetHandler().handleEntityMovement(new S14PacketEntity.S15PacketEntityRelMove(ID, (byte) x, (byte) 0, (byte) z, true));
	}

	private static void tell(final List<MovePayload.Step> steps, final int ticks, final boolean immediate, final Vec3 position,
			final MovePayload.Follows follows) {
		RemoteMovement.onTold(new MovePayload(ID, steps, ticks, immediate, position, follows));
	}

	private static Vec3 at(final double x, final double z) {
		return new Vec3(x, 0.0, z);
	}

	private static void checkPath(final GameVersion version, final List<Vec3> path, final Vec3... expected) {
		for (int i = 0; i < expected.length; i++) {
			checkNear(expected[i], path.get(i), "after tick " + (i + 1) + " in " + version.id() + ", the entity");
		}
	}

	private static void checkNear(final Vec3 expected, final Vec3 actual, final String what) {
		check(actual.distanceTo(expected) < PRECISION, what + " should be at " + expected + ", was at " + actual);
	}

	/** The server moves a mob, first by less than it tells of in 1.8.9, then by more. */
	private static void checkPrecision(final ClientGameTestContext context) {
		for (GameVersion version : Features.ENTITY_PRECISION.versions()) {
			Settings.choose(context, Features.ENTITY_PRECISION, version);
			GameRuleValues.waitForAnswer(context, 2);
			boolean exact = version == GameVersion.V26_4_1;
			int id = spawnPig(context, X + 0.013);
			Vec3 spawned = onClient(context, id);
			LOGGER.info("In {}, a mob spawned at {} is at {}", version.id(), X + 0.013, spawned);
			checkOffset(version, exact ? 0.013 : 0.0, spawned, exact ? EXACT : PRECISION, "a mob that was sent");

			movePig(context, id, X + 0.093);
			Vec3 few = onClient(context, id);
			int told = context.computeOnClient(client -> client.theWorld.getEntityByID(id).serverPosX) - (int) (X * PARTS);
			LOGGER.info("In {}, a mob moved by 0.08 blocks is at {}, and vanilla's packets say {}/32", version.id(), few, told);
			checkOffset(version, exact ? 0.093 : 0.0, few, exact ? EXACT : PRECISION, "a mob after a small movement");
			// Clients without the mod get at least that.
			check(told == (exact ? 2 : 0), "vanilla's packets should tell a mob moved by " + (exact ? 2 : 0) + "/32 in " + version.id() + ", told " + told);

			movePig(context, id, X + 1.11);
			Vec3 far = onClient(context, id);
			LOGGER.info("In {}, a mob moved by a block is at {}", version.id(), far);
			checkOffset(version, exact ? 1.11 : 35.0 / PARTS, far, exact ? EXACT : PRECISION, "a mob after a movement");

			movePig(context, id, X + 1.115);
			Vec3 tiny = onClient(context, id);
			LOGGER.info("In {}, a mob moved by 0.005 blocks is at {}", version.id(), tiny);
			checkOffset(version, exact ? 1.115 : 35.0 / PARTS, tiny, exact ? EXACT : PRECISION, "a mob after a tiny movement");

			// The client loses sight of the mob and sees it again, while it stays where it is.
			context.runOnServer(server -> GameRuleValues.world(server).getEntityTracker().removePlayerFromTrackers(GameRuleValues.player(server)));
			context.waitFor("the mob to be out of sight", client -> client.theWorld.getEntityByID(id) == null);
			context.runOnServer(server -> GameRuleValues.world(server).getEntityTracker().func_180245_a(GameRuleValues.player(server)));
			context.waitFor("the mob to be back", client -> client.theWorld.getEntityByID(id) != null);
			Vec3 back = onClient(context, id);
			LOGGER.info("In {}, a mob seen again is at {}", version.id(), back);
			checkOffset(version, exact ? 1.115 : 35.0 / PARTS, back, exact ? EXACT : PRECISION, "a mob seen again");
			context.runOnServer(server -> GameRuleValues.world(server).removeEntity(GameRuleValues.world(server).getEntityByID(id)));
			context.waitFor("the mob to be gone", client -> client.theWorld.getEntityByID(id) == null);
		}
		Settings.choose(context, Features.ENTITY_PRECISION, GameVersion.VANILLA);
	}

	private static void checkOffset(final GameVersion version, final double expected, final Vec3 position, final double precision, final String what) {
		check(Math.abs(position.xCoord - X - expected) <= precision, what + " should be at " + (X + expected) + " in " + version.id() + ", was at " + position);
	}

	/** A mob that does not move on its own. */
	private static int spawnPig(final ClientGameTestContext context, final double x) {
		int id = context.computeOnServer(server -> {
			WorldServer world = GameRuleValues.world(server);
			EntityPig pig = new EntityPig(world);
			pig.tasks.taskEntries.clear();
			pig.setLocationAndAngles(x, Course.GROUND, Z, 0.0F, 0.0F);
			world.spawnEntityInWorld(pig);
			return pig.getEntityId();
		});
		context.waitFor("the mob", client -> client.theWorld.getEntityByID(id) != null);
		GameRuleValues.waitForAnswer(context, FOLLOW_TICKS);
		return id;
	}

	private static void movePig(final ClientGameTestContext context, final int id, final double x) {
		context.runOnServer(server -> {
			Entity pig = GameRuleValues.world(server).getEntityByID(id);
			pig.setPosition(x, pig.posY, pig.posZ);
		});
		GameRuleValues.waitForAnswer(context, FOLLOW_TICKS);
	}

	private static Vec3 onClient(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(client -> client.theWorld.getEntityByID(id).getPositionVector());
	}

	/** A mob that falls on a slime block: does the server tell the client that it touched the block, and after how many ticks? */
	private static void checkBounce(final ClientGameTestContext context, final Course course) {
		BlockPos slime = new BlockPos(8, Course.GROUND, 8);
		course.place(slime, Blocks.slime_block.getDefaultState());
		Settings.choose(context, Features.ENTITY_PRECISION, GameVersion.V26_4_1);
		for (GameVersion version : Features.ENTITY_LERP.versions()) {
			Settings.choose(context, Features.ENTITY_LERP, version);
			GameRuleValues.waitForAnswer(context, 2);
			int touched = 0;
			// Falls from different heights, because the server may happen to look when the mob touches the block.
			double[] heights = {3.0, 3.6, 4.4, 5.0};
			for (double height : heights) {
				List<MovePayload> told = fall(context, height);
				boolean touches = false;
				int ticks = 0;
				for (MovePayload move : told) {
					for (MovePayload.Step step : move.steps()) {
						touches |= isOnSlime(step.position());
						check(!touches || step.ticks() < 3, "a bounce between two looks should take less than 3 ticks, took " + step.ticks());
					}
					touches |= move.position().isPresent() && isOnSlime(move.position().get());
					// What a look tells took 3 ticks in all, unless the server looked early after a hit.
					ticks = move.steps().stream().mapToInt(MovePayload.Step::ticks).sum() + move.ticks();
					check(move.steps().isEmpty() || ticks == 3, "a way with a bounce should take 3 ticks, took " + ticks);
				}
				LOGGER.info("In {}, a mob that falls {} blocks onto a slime block is told to touch it: {}", version.id(), height, touches);
				touched += touches ? 1 : 0;
			}
			check((touched == heights.length) == (version == GameVersion.V26_4_1), "the server should " + (version == GameVersion.V26_4_1 ? "" : "not ")
					+ "tell of every bounce in " + version.id() + ", told of " + touched + " of " + heights.length);
		}
		Settings.choose(context, Features.ENTITY_LERP, GameVersion.VANILLA);
		Settings.choose(context, Features.ENTITY_PRECISION, GameVersion.VANILLA);
		course.clear(slime, slime);
	}

	private static boolean isOnSlime(final Vec3 position) {
		return Math.abs(position.yCoord - Course.GROUND - 1.0) < EXACT;
	}

	/** What the server tells of a mob that falls from {@code height} above a slime block, until it is well on its way up again. */
	private static List<MovePayload> fall(final ClientGameTestContext context, final double height) {
		context.runOnClient(client -> ToldMovements.take());
		Entity[] mob = new Entity[1];
		context.runOnServer(server -> {
			WorldServer world = GameRuleValues.world(server);
			EntityPig pig = new EntityPig(world);
			pig.tasks.taskEntries.clear();
			pig.setLocationAndAngles(X, Course.GROUND + 1.0 + height, Z, 0.0F, 0.0F);
			world.spawnEntityInWorld(pig);
			mob[0] = pig;
		});
		for (int tick = 0; !context.computeOnServer(server -> mob[0].motionY > 0.0); tick++) {
			check(tick < 100, "the mob should bounce");
			context.waitTick();
		}
		GameRuleValues.waitForAnswer(context, 4);
		int id = mob[0].getEntityId();
		context.runOnServer(server -> GameRuleValues.world(server).removeEntity(mob[0]));
		context.waitFor("the mob to be gone", client -> client.theWorld.getEntityByID(id) == null);
		return context.computeOnClient(client -> ToldMovements.take());
	}
}
