package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.concurrent.CompletableFuture;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Whether the box of a block can be that of another block of its type. */
final class VersionBlockBoxesGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos LOWER_SLAB = new BlockPos(4, GROUND, 4);
	private static final BlockPos UPPER_SLAB = new BlockPos(4, GROUND, 6);
	private static final BlockPos SINGLE_CHEST = new BlockPos(6, GROUND, 4);
	private static final BlockPos DOUBLE_CHEST = new BlockPos(6, GROUND, 8);
	private static final BlockPos ANVIL = new BlockPos(8, GROUND, 4);
	private static final BlockPos TURNED_ANVIL = new BlockPos(8, GROUND, 6);
	private static final BlockPos FREE = new BlockPos(10, GROUND, 4);
	private static final BlockPos BESIDE = new BlockPos(12, GROUND, 8);
	private static final double PRECISION = 1.0E-6;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		// Only the edge of a turned anvil would touch the player there.
		context.runCommand("tp @p " + (FREE.getX() - 0.2) + " " + GROUND + " " + (FREE.getZ() + 0.5));
		setBlock(context, LOWER_SLAB, "stone_slab 0");
		setBlock(context, UPPER_SLAB, "stone_slab 8");
		setBlock(context, SINGLE_CHEST, "chest 2");
		setBlock(context, DOUBLE_CHEST, "chest 4");
		setBlock(context, DOUBLE_CHEST.south(), "chest 4");
		setBlock(context, ANVIL, "anvil 0");
		setBlock(context, TURNED_ANVIL, "anvil 1");
		context.waitFor("the blocks on the client", client -> client.theWorld.getBlockState(TURNED_ANVIL).getBlock() == Blocks.anvil);
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.BLOCK_BOXES, version);
			context.waitTicks(3);
			boolean isShared = version == GameVersion.VANILLA;
			checkServer(context, version, isShared);
			checkChunkThread(context, version, isShared);
			checkOtherMod(context, version, isShared);
			checkForgotten(context, version, isShared);
		}
		Settings.choose(context, Features.BLOCK_BOXES, GameVersion.VANILLA);
		context.leaveWorld();
	}

	private static void setBlock(final ClientGameTestContext context, final BlockPos pos, final String block) {
		context.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block);
	}

	/** The server finds the box of a slab while the client looks at another one. */
	private static void checkServer(final ClientGameTestContext context, final GameVersion version, final boolean isShared) {
		context.runOnServer(server -> aim(server.getEntityWorld(), LOWER_SLAB));
		context.runOnClient(client -> aim(client.theWorld, UPPER_SLAB));
		double height = context.computeOnServer(server -> collision(server.getEntityWorld(), LOWER_SLAB).maxY - GROUND);
		// And the other way around.
		context.runOnClient(client -> aim(client.theWorld, UPPER_SLAB));
		context.runOnServer(server -> aim(server.getEntityWorld(), LOWER_SLAB));
		double bottom = context.computeOnClient(client -> collision(client.theWorld, UPPER_SLAB).minY - GROUND);
		LOGGER.info("In {}, the server's lower slab is {} high, and the client's upper slab starts at {}", version.id(), height, bottom);
		check(height == (isShared ? 1.0 : 0.5), "in " + version.id() + ", the server's lower slab was " + height + " high");
		check(bottom == (isShared ? 0.0 : 0.5), "in " + version.id() + ", the client's upper slab started at " + bottom);
	}

	/** The same with a thread that draws chunks. */
	private static void checkChunkThread(final ClientGameTestContext context, final GameVersion version, final boolean isShared) {
		double height = context.computeOnClient(client -> {
			World world = client.theWorld;
			CompletableFuture<Void> isReady = new CompletableFuture<>();
			CompletableFuture<Void> isChanged = new CompletableFuture<>();
			CompletableFuture<Double> result = new CompletableFuture<>();
			new Thread(() -> {
				aim(world, LOWER_SLAB);
				isReady.complete(null);
				isChanged.join();
				result.complete(world.getBlockState(LOWER_SLAB).getBlock().getBlockBoundsMaxY());
			}, "Chunk Batcher test").start();
			isReady.join();
			aim(world, UPPER_SLAB);
			isChanged.complete(null);
			return result.join();
		});
		LOGGER.info("In {}, the lower slab is {} high for a thread that draws it", version.id(), height);
		check(height == (isShared ? 1.0 : 0.5), "in " + version.id() + ", the lower slab was " + height + " high for a thread that draws it");
	}

	/** A block of another mod that uses the fields itself. */
	private static void checkOtherMod(final ClientGameTestContext context, final GameVersion version, final boolean isShared) {
		// Mods create their blocks on the main thread.
		OwnBlock block = context.computeOnClient(client -> new OwnBlock());
		context.runOnServer(server -> block.raise());
		double onServer = context.computeOnServer(server -> block.height());
		double onClient = context.computeOnClient(client -> block.getBlockBoundsMaxY());
		LOGGER.info("In {}, a block that the server raised to 1.5 is {} high there and {} on the client", version.id(), onServer, onClient);
		check(onServer == 1.5 && onClient == (isShared ? 1.5 : 1.0), "in " + version.id() + ", the block was " + onServer + " high on the server and "
				+ onClient + " on the client");
	}

	/** Where 1.8.9 forgets to set the box, it is that of the block it was last set for. */
	private static void checkForgotten(final ClientGameTestContext context, final GameVersion version, final boolean isShared) {
		context.runOnServer(server -> {
			World world = server.getEntityWorld();
			aim(world, DOUBLE_CHEST);
			double chest = collision(world, SINGLE_CHEST).maxZ - SINGLE_CHEST.getZ();
			aim(world, TURNED_ANVIL);
			double anvil = collision(world, ANVIL).maxX - ANVIL.getX();
			aim(world, TURNED_ANVIL);
			boolean canBePlaced = world.canBlockBePlaced(Blocks.anvil, FREE, false, EnumFacing.UP, null, new ItemStack(Blocks.anvil));
			// A pig that floats above where a lower slab would be.
			EntityPig pig = new EntityPig(world);
			pig.setPosition(BESIDE.getX() + 0.5, GROUND + 0.6, BESIDE.getZ() + 0.5);
			world.spawnEntityInWorld(pig);
			aim(world, UPPER_SLAB);
			boolean canSlabBePlaced = world.canBlockBePlaced(Blocks.stone_slab, BESIDE, false, EnumFacing.UP, null, new ItemStack(Blocks.stone_slab));
			pig.setDead();
			aim(world, LOWER_SLAB);
			IBlockState upper = Blocks.stone_slab.getDefaultState().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP);
			double moved = Blocks.piston_extension.getBoundingBox(world, FREE, upper, 0.0F, EnumFacing.EAST).minY - GROUND;
			LOGGER.info("In {}, a chest ends at {}, an anvil at {}, another one {} be placed, a slab {}, and a moved upper slab starts at {}", version.id(),
					chest, anvil, canBePlaced ? "can" : "cannot", canSlabBePlaced ? "can" : "cannot", moved);
			check(Math.abs(chest - (isShared ? 1.0 : 0.9375)) < PRECISION, "in " + version.id() + ", a single chest ended at " + chest);
			check(Math.abs(anvil - (isShared ? 1.0 : 0.875)) < PRECISION, "in " + version.id() + ", an anvil ended at " + anvil);
			check(canBePlaced != isShared, "in " + version.id() + ", an anvil " + (canBePlaced ? "could" : "could not") + " be placed beside the player");
			check(canSlabBePlaced != isShared, "in " + version.id() + ", a slab " + (canSlabBePlaced ? "could" : "could not") + " be placed below a pig");
			check(moved == (isShared ? 0.0 : 0.5), "in " + version.id() + ", a moved upper slab started at " + moved);
		});
	}

	/** Sets the box as aiming at the block does. */
	private static void aim(final World world, final BlockPos pos) {
		world.getBlockState(pos).getBlock().setBlockBoundsBasedOnState(world, pos);
	}

	private static AxisAlignedBB collision(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		return state.getBlock().getCollisionBoundingBox(world, pos, state);
	}

	private static final class OwnBlock extends Block {
		private OwnBlock() {
			super(Material.rock);
		}

		private void raise() {
			this.maxY = 1.5;
		}

		private double height() {
			return this.maxY;
		}
	}
}
