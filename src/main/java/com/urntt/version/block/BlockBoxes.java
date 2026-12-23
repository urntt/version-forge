package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;

/**
 * {@link Features#BLOCK_BOXES}: 1.8.9 has one box for all blocks of a type, which code sets for a position and then reads.
 * In 26.4.1 every state of a block has its own.
 *
 * <p>Here, each thread has a box of its own for every type, so nothing changes it between the two steps: the client's main
 * thread the game's own fields, and the integrated server and the threads that draw chunks a copy. Where 1.8.9 reads a box
 * without setting it first, {@link #prepare} sets it. {@code BlockBoxTransformer} sends every use of the fields here.
 */
public final class BlockBoxes {
	private static final int SIDES = 6;
	private static final ThreadLocal<BlockBoxes> OWN = ThreadLocal.withInitial(BlockBoxes::new);

	/** The client's main thread; {@code null} on a dedicated server, where only one thread uses the boxes. */
	private static volatile Thread main;
	/** The chosen versions, which are looked up once per tick because boxes are used so often. */
	private static volatile boolean newerOnClient;
	private static volatile boolean newerOnServer;

	private final boolean onClient = FMLCommonHandler.instance().getEffectiveSide().isClient();
	private final Map<Block, double[]> boxes = new IdentityHashMap<>();
	private Block last;
	private double[] lastBox;

	private BlockBoxes() {
	}

	/** Tells that this is the client's main thread. */
	public static void startClient() {
		main = Thread.currentThread();
	}

	public static void updateClient() {
		newerOnClient = VersionRules.client(Features.BLOCK_BOXES) == GameVersion.V26_4_1;
	}

	public static void updateServer() {
		newerOnServer = VersionRules.server(Features.BLOCK_BOXES) == GameVersion.V26_4_1;
	}

	/** What takes the place of reading a field; {@code side} counts from {@code minX} to {@code maxZ}. */
	public static double get(final Block block, final int side) {
		double[] own = own(block);
		return own == null ? ((BlockBoxFields) block).version$rawSide(side) : own[side];
	}

	/** What takes the place of writing a field. */
	public static void set(final Block block, final double value, final int side) {
		double[] own = own(block);
		if (own == null) {
			((BlockBoxFields) block).version$rawSetSide(side, value);
		} else {
			own[side] = value;
		}
	}

	/** This thread's copy of the box, or {@code null} if it uses the game's fields. */
	private static double[] own(final Block block) {
		Thread owner = main;
		if (owner == null || owner == Thread.currentThread() || !newerOnClient && !newerOnServer) {
			return null;
		}
		BlockBoxes own = OWN.get();
		if (!(own.onClient ? newerOnClient : newerOnServer)) {
			return null;
		}
		if (own.last != block) {
			own.lastBox = own.boxes.computeIfAbsent(block, BlockBoxes::copy);
			own.last = block;
		}
		return own.lastBox;
	}

	/** The box that a block starts with. Those that change are set before each use. */
	private static double[] copy(final Block block) {
		double[] box = new double[SIDES];
		for (int side = 0; side < SIDES; side++) {
			box[side] = ((BlockBoxFields) block).version$rawSide(side);
		}
		return box;
	}

	/** Whether 1.8.9 lets things collide with whatever box {@code block} had last. */
	public static boolean isForgotten(final Block block) {
		return block instanceof BlockChest || block instanceof BlockAnvil;
	}

	/** Sets the box of {@code block} as for {@code state} at {@code pos}, which the world need not hold there yet or any more. */
	public static void prepare(final Block block, final World world, final BlockPos pos, final IBlockState state) {
		if (VersionRules.version(Features.BLOCK_BOXES, world) == GameVersion.V26_4_1 && state.getBlock() == block) {
			block.setBlockBoundsBasedOnState(new StateInWorld(world, pos, state), pos);
		}
	}
}
