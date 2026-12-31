package com.urntt.version.enchantment;

import com.urntt.version.water.WaterLight;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;

/**
 * The ice in a world that {@link FrostWalker} made. It is a block of its own in newer versions ({@code FrostedIceBlock}), but
 * players without the mod could not join a server with one. So it is vanilla's ice, and this remembers where it is and how
 * far it has melted.
 */
public final class FrostedIce extends WorldSavedData {
	private static final String NAME = "version_frosted_ice";
	private static final int COMPOUND = 10;
	private static final int LAST_AGE = 3;
	private static final int FEW_NEIGHBORS = 4;
	private static final int TOO_FEW_NEIGHBORS = 2;
	/** Ice ages in light that is brighter than this and what it swallows itself, and sooner the older it is. */
	private static final int LIGHT = 11;

	/** One block of it. */
	private static final class Ice {
		private int age;
		/** The world's time at which it looks whether to melt further. */
		private long next;
	}

	private final Map<BlockPos, Ice> blocks = new HashMap<>();
	/** Set by {@link #of}, because the game makes the object. */
	private WorldServer world;

	/** Called by the game, too, when it loads one. */
	public FrostedIce(final String name) {
		super(name);
	}

	public static FrostedIce of(final WorldServer world) {
		FrostedIce ice = (FrostedIce) world.getPerWorldStorage().loadData(FrostedIce.class, NAME);
		if (ice == null) {
			ice = new FrostedIce(NAME);
			world.getPerWorldStorage().setData(NAME, ice);
		}
		ice.world = world;
		return ice;
	}

	void place(final BlockPos pos) {
		if (this.world.setBlockState(pos, Blocks.ice.getDefaultState())) {
			Ice ice = new Ice();
			ice.next = this.world.getTotalWorldTime() + MathHelper.getRandomIntegerInRange(this.world.rand, 60, 120);
			this.blocks.put(pos, ice);
			this.markDirty();
		}
	}

	/** Whether the ice at {@code pos}, which may just have been broken, is one of these. */
	public boolean contains(final BlockPos pos) {
		return this.blocks.containsKey(pos);
	}

	/** Called in every tick of the world. */
	public void tick() {
		if (this.blocks.isEmpty()) {
			return;
		}
		long time = this.world.getTotalWorldTime();
		List<BlockPos> gone = new ArrayList<>();
		List<BlockPos> due = new ArrayList<>();
		this.blocks.forEach((pos, ice) -> {
			if (!this.world.isBlockLoaded(pos)) {
				return;
			}
			if (this.world.getBlockState(pos).getBlock() != Blocks.ice) {
				gone.add(pos);
			} else if (ice.next <= time) {
				due.add(pos);
			}
		});
		gone.forEach(this::remove);
		for (BlockPos pos : due) {
			// Another one may have melted it.
			if (this.blocks.containsKey(pos)) {
				this.age(pos, time);
			}
		}
	}

	private void age(final BlockPos pos, final long time) {
		Random random = this.world.rand;
		Ice ice = this.blocks.get(pos);
		boolean melts = (random.nextInt(3) == 0 || this.hasFewer(pos, FEW_NEIGHBORS))
				&& this.world.getLightFromNeighbors(pos) > LIGHT - ice.age - WaterLight.opacity(this.world, Blocks.ice, Blocks.ice.getLightOpacity());
		if (!melts || !this.meltSlightly(pos)) {
			ice.next = time + MathHelper.getRandomIntegerInRange(random, 20, 40);
			this.markDirty();
			return;
		}
		for (EnumFacing side : EnumFacing.values()) {
			BlockPos neighbor = pos.offset(side);
			if (this.blocks.containsKey(neighbor) && !this.meltSlightly(neighbor)) {
				this.blocks.get(neighbor).next = time + MathHelper.getRandomIntegerInRange(random, 20, 40);
			}
		}
	}

	/** Answers with whether nothing is left of it. */
	private boolean meltSlightly(final BlockPos pos) {
		Ice ice = this.blocks.get(pos);
		if (ice.age < LAST_AGE) {
			ice.age++;
			this.markDirty();
			return false;
		}
		this.melt(pos);
		return true;
	}

	private void melt(final BlockPos pos) {
		this.blocks.remove(pos);
		this.markDirty();
		if (this.world.getBlockState(pos).getBlock() != Blocks.ice) {
			// Something else has taken its place since the last tick.
			this.meltLonely(pos);
			return;
		}
		if (this.world.provider.doesWaterVaporize()) {
			this.world.setBlockToAir(pos);
		} else {
			this.world.setBlockState(pos, Blocks.water.getDefaultState());
			this.world.notifyBlockOfStateChange(pos, Blocks.water);
		}
		this.meltLonely(pos);
	}

	/** The ice at {@code pos} is gone, which its neighbors notice. */
	private void remove(final BlockPos pos) {
		this.blocks.remove(pos);
		this.markDirty();
		this.meltLonely(pos);
	}

	private void meltLonely(final BlockPos pos) {
		for (EnumFacing side : EnumFacing.values()) {
			BlockPos neighbor = pos.offset(side);
			if (this.blocks.containsKey(neighbor) && this.world.isBlockLoaded(neighbor) && this.hasFewer(neighbor, TOO_FEW_NEIGHBORS)) {
				this.melt(neighbor);
			}
		}
	}

	private boolean hasFewer(final BlockPos pos, final int count) {
		int neighbors = 0;
		for (EnumFacing side : EnumFacing.values()) {
			if (this.blocks.containsKey(pos.offset(side))) {
				neighbors++;
			}
		}
		return neighbors < count;
	}

	/** Lets all of it melt, as the ice of a world that no longer knows it has to go. */
	public void meltAll() {
		for (BlockPos pos : new ArrayList<>(this.blocks.keySet())) {
			if (this.blocks.containsKey(pos) && this.world.isBlockLoaded(pos)) {
				this.melt(pos);
			}
		}
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		NBTTagList list = nbt.getTagList("Ice", COMPOUND);
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound entry = list.getCompoundTagAt(i);
			Ice ice = new Ice();
			ice.age = entry.getByte("Age");
			ice.next = entry.getLong("Next");
			this.blocks.put(BlockPos.fromLong(entry.getLong("Pos")), ice);
		}
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		NBTTagList list = new NBTTagList();
		this.blocks.forEach((pos, ice) -> {
			NBTTagCompound entry = new NBTTagCompound();
			entry.setLong("Pos", pos.toLong());
			entry.setByte("Age", (byte) ice.age);
			entry.setLong("Next", ice.next);
			list.appendTag(entry);
		});
		nbt.setTag("Ice", list);
	}
}
