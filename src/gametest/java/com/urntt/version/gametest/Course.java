package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.Blocks;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Small courses that make a difference in movement measurable. Their blocks stand on the flat ground around the origin,
 * whose surface is at the height {@link #GROUND}, and the player is put at an exact place in front of them.
 */
final class Course {
	/** Where the feet are on the flat ground. */
	static final int GROUND = 4;
	private static final int SETTLE_TICKS = 3;
	private static final double PRECISION = 1.0E-6;
	private static final Field TICKS_SINCE_REPORT = GameRuleValues.field(EntityPlayerSP.class, "positionUpdateTicks");
	private static final Field HAS_MOVED = GameRuleValues.field(NetHandlerPlayServer.class, "hasMoved");
	/** How far a player may have fallen or drifted since the server put them somewhere. */
	private static final double NEAR = 0.5;
	private static final int ANSWER_TICKS = 100;
	/** After this many ticks, the client tells the server the position even if the player has not moved. */
	private static final int REPORT_TICKS = 20;

	private final ClientGameTestContext context;

	Course(final ClientGameTestContext context) {
		this.context = context;
		GameRuleValues.moveToOrigin(context);
	}

	/** Fills the box between the two corners and waits until the client sees it. */
	void fill(final BlockPos from, final BlockPos to, final IBlockState state) {
		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
			blocks.put(pos, state);
		}
		this.place(blocks);
	}

	/** Places the blocks and waits until the client sees them. */
	void place(final Map<BlockPos, IBlockState> blocks) {
		this.context.runOnServer(server -> {
			World world = GameRuleValues.world(server);
			// To the client, but without telling the neighbors, so that nothing falls off or flows.
			blocks.forEach((pos, state) -> world.setBlockState(pos, state, 2));
			// A new rail turns to its neighbors, one that only changes does not.
			blocks.forEach((pos, state) -> world.setBlockState(pos, state, 2));
		});
		this.context.waitFor("the course", client -> blocks.entrySet().stream()
				.allMatch(block -> isSeen(client.theWorld.getBlockState(block.getKey()), block.getValue())));
	}

	private static boolean isSeen(final IBlockState seen, final IBlockState wanted) {
		Material material = wanted.getBlock().getMaterial();
		// By their ids: the client gets stairs of any shape, which it works out itself. A liquid may have flowed on by then.
		return Block.getStateId(seen) == Block.getStateId(wanted) || material.isLiquid() && seen.getBlock().getMaterial() == material;
	}

	void place(final BlockPos pos, final IBlockState state) {
		this.fill(pos, pos, state);
	}

	/** Restores the flat ground and the air above it. */
	void clear(final BlockPos from, final BlockPos to) {
		BlockPos low = new BlockPos(Math.min(from.getX(), to.getX()), GROUND, Math.min(from.getZ(), to.getZ()));
		BlockPos high = new BlockPos(Math.max(from.getX(), to.getX()), GROUND, Math.max(from.getZ(), to.getZ()));
		this.fill(low, high.up(Math.max(from.getY(), to.getY()) - GROUND), Blocks.air.getDefaultState());
		this.fill(low.down(), high.down(), Blocks.grass.getDefaultState());
		this.fill(low.down(3), high.down(2), Blocks.dirt.getDefaultState());
	}

	/** Puts the player at rest on the ground, without any key, at this place, and waits until both sides know it. */
	void stand(final double x, final double y, final double z, final float yaw) {
		this.put(x, y, z, yaw);
		this.context.waitTicks(SETTLE_TICKS);
		this.context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			check(isAt(player, x, y, z) && player.onGround, "the player should stand at " + x + " " + y + " " + z + ", was at "
					+ player.getPositionVector() + (player.onGround ? "" : " in the air"));
			player.motionX = 0.0;
			player.motionZ = 0.0;
		});
	}

	/**
	 * Puts the player at this place, wherever they fall to from there, and waits until both sides know it. A server that has
	 * not heard from the client for a second repeats where it put the player, which would undo a movement measured then, so
	 * this waits until the client's answer and all packets the server sent before it have arrived. It also waits until the
	 * client updates the player, which it does not while chunks around them are missing.
	 */
	void put(final double x, final double y, final double z, final float yaw) {
		this.context.runOnServer(server -> GameRuleValues.player(server).playerNetServerHandler.setPlayerLocation(x, y, z, yaw, 0.0F));
		this.context.waitFor("the player at " + x + " " + y + " " + z, client -> isNear(client.thePlayer, x, y, z));
		for (int tick = 0; !this.context.computeOnServer(Course::knowsPlayer); tick++) {
			check(tick < ANSWER_TICKS, "the server should hear from the client where it put the player");
			this.context.waitTick();
		}
		GameRuleValues.waitForAnswer(this.context, 1);
		int updates = this.context.computeOnClient(client -> client.thePlayer.ticksExisted);
		this.context.waitFor("the client to update the player", client -> client.thePlayer.ticksExisted > updates);
	}

	/** Puts the player at rest at this place in the air or in a fluid, exactly there on both sides, and holds them until {@link #drop}. */
	void hover(final double x, final double y, final double z, final float yaw) {
		this.put(x, y, z, yaw);
		this.context.runOnClient(client -> {
			client.thePlayer.capabilities.isFlying = true;
			// Landing ends flying.
			client.thePlayer.onGround = false;
		});
		this.stop(x, y, z);
		this.context.waitTicks(SETTLE_TICKS);
		check(isAt(this.context.computeOnClient(client -> client.thePlayer), x, y, z), "the player should hover at " + x + " " + y + " "
				+ z + ", was at " + this.position());
	}

	/** Lets go of a hovering player, who is still at rest. */
	void drop() {
		this.context.runOnClient(client -> client.thePlayer.capabilities.isFlying = false);
	}

	/** Puts the player at rest at this place on the client, from where a current has moved them a little. */
	void stop(final double x, final double y, final double z) {
		this.context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			player.setPosition(x, y, z);
			player.motionX = 0.0;
			player.motionY = 0.0;
			player.motionZ = 0.0;
		});
	}

	/** Whether the server has heard from the client since it put the player somewhere. */
	private static boolean knowsPlayer(final MinecraftServer server) {
		try {
			return HAS_MOVED.getBoolean(GameRuleValues.player(server).playerNetServerHandler);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	private static boolean isNear(final EntityPlayerSP player, final double x, final double y, final double z) {
		return Math.abs(player.posX - x) < NEAR && Math.abs(player.posY - y) < NEAR && Math.abs(player.posZ - z) < NEAR;
	}

	private static boolean isAt(final EntityPlayerSP player, final double x, final double y, final double z) {
		return Math.abs(player.posX - x) < PRECISION && Math.abs(player.posY - y) < PRECISION && Math.abs(player.posZ - z) < PRECISION;
	}

	/** Lifts the player off the ground on the client alone, for the next tick. */
	void lift(final double height) {
		this.context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			player.setPosition(player.posX, player.posY + height, player.posZ);
			player.onGround = false;
		});
	}

	/** Gives the player this speed and returns how far one tick moved them. */
	Vec3 move(final double x, final double y, final double z) {
		Vec3 start = this.context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			player.motionX = x;
			player.motionY = y;
			player.motionZ = z;
			return player.getPositionVector();
		});
		this.context.waitTick();
		return this.position().subtract(start);
	}

	/** The player's speed on the client. */
	Vec3 speed() {
		return this.context.computeOnClient(client -> new Vec3(client.thePlayer.motionX, client.thePlayer.motionY, client.thePlayer.motionZ));
	}

	/** Where the player's feet are on the client. */
	Vec3 position() {
		return this.context.computeOnClient(client -> client.thePlayer.getPositionVector());
	}

	/**
	 * Stops the player, lets them fall for a few ticks, and checks that the server accepts where they end up: it moves them
	 * itself to check a position, and puts them back if it does not get there.
	 */
	void checkServerAgrees(final String situation) {
		this.context.runOnClient(client -> {
			client.thePlayer.motionX = 0.0;
			client.thePlayer.motionZ = 0.0;
		});
		Vec3 before = this.position();
		this.context.waitTicks(SETTLE_TICKS);
		this.context.waitFor("the player to land", client -> client.thePlayer.onGround);
		Vec3 onServer = this.positionOnServer();
		Vec3 onClient = this.position();
		check(Math.abs(onClient.xCoord - before.xCoord) < PRECISION && Math.abs(onClient.zCoord - before.zCoord) < PRECISION,
				"the server should not put the player back " + situation + ", but moved them from " + before + " to " + onClient);
		check(onServer.distanceTo(onClient) < PRECISION, "the server should agree with the client " + situation + ", but has the player at "
				+ onServer + " instead of " + onClient);
	}

	/** Where the player's feet are on the server, once it knows about the client's last movements, however small. */
	Vec3 positionOnServer() {
		this.context.runOnClient(client -> {
			try {
				TICKS_SINCE_REPORT.setInt(client.thePlayer, REPORT_TICKS);
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		});
		this.context.waitTick();
		GameRuleValues.waitForServer(this.context, SETTLE_TICKS);
		return this.context.computeOnServer(server -> GameRuleValues.player(server).getPositionVector());
	}
}
