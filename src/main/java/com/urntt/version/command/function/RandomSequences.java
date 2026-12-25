package com.urntt.version.command.function;

import com.google.common.base.Charsets;
import com.google.common.hash.Hashing;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** The named sequences of {@code /random}, which give the same numbers again after they are reset. The world saves them. */
public final class RandomSequences extends WorldSavedData {
	private static final String NAME = "version_random_sequences";
	private static final String SEQUENCES = "Sequences";
	private static final String SALT = "Salt";
	private static final String WITH_WORLD_SEED = "IncludeWorldSeed";
	private static final String WITH_NAME = "IncludeSequenceId";
	private static final long STEP = 0x9E3779B97F4A7C15L;

	private final Map<String, Long> states = new TreeMap<>();
	/** How new sequences start. */
	private int salt;
	private boolean withWorldSeed = true;
	private boolean withName = true;

	/** The game makes one like this. */
	public RandomSequences(final String name) {
		super(name);
	}

	private static World world() {
		return MinecraftServer.getServer().worldServerForDimension(0);
	}

	static RandomSequences get() {
		RandomSequences sequences = (RandomSequences) world().loadItemData(RandomSequences.class, NAME);
		if (sequences == null) {
			sequences = new RandomSequences(NAME);
			world().setItemData(NAME, sequences);
		}
		return sequences;
	}

	Collection<String> names() {
		return this.states.keySet();
	}

	/** The next number of a sequence, from {@code min} to {@code max}. */
	int next(final ResourceLocation id, final int min, final int max) {
		long state = this.states.computeIfAbsent(id.toString(), name -> start(name, this.salt, this.withWorldSeed, this.withName)) + STEP;
		this.states.put(id.toString(), state);
		this.markDirty();
		return (int) (min + Math.floorMod(mix(state), max - (long) min + 1L));
	}

	/** One of the usual ways to make a random number of a counter ("SplitMix64"). */
	private static long mix(final long state) {
		long mixed = (state ^ state >>> 30) * 0xBF58476D1CE4E5B9L;
		mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
		return mixed ^ mixed >>> 31;
	}

	private static long start(final String name, final int salt, final boolean withWorldSeed, final boolean withName) {
		long start = salt ^ (withWorldSeed ? world().getSeed() : 0L);
		return mix(start) ^ (withName ? Hashing.md5().hashString(name, Charsets.UTF_8).asLong() : 0L);
	}

	/** Lets a sequence start again as new ones do. */
	void reset(final ResourceLocation id) {
		this.reset(id, this.salt, this.withWorldSeed, this.withName);
	}

	void reset(final ResourceLocation id, final int newSalt, final boolean isWithWorldSeed, final boolean isWithName) {
		this.states.put(id.toString(), start(id.toString(), newSalt, isWithWorldSeed, isWithName));
		this.markDirty();
	}

	/** Forgets all of them, and answers with how many there were. */
	int clear() {
		int count = this.states.size();
		this.states.clear();
		this.markDirty();
		return count;
	}

	void setStart(final int newSalt, final boolean isWithWorldSeed, final boolean isWithName) {
		this.salt = newSalt;
		this.withWorldSeed = isWithWorldSeed;
		this.withName = isWithName;
		this.markDirty();
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		this.states.clear();
		NBTTagCompound saved = nbt.getCompoundTag(SEQUENCES);
		saved.getKeySet().forEach(id -> this.states.put(id, saved.getLong(id)));
		this.salt = nbt.getInteger(SALT);
		this.withWorldSeed = nbt.getBoolean(WITH_WORLD_SEED);
		this.withName = nbt.getBoolean(WITH_NAME);
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		NBTTagCompound saved = new NBTTagCompound();
		this.states.forEach(saved::setLong);
		nbt.setTag(SEQUENCES, saved);
		nbt.setInteger(SALT, this.salt);
		nbt.setBoolean(WITH_WORLD_SEED, this.withWorldSeed);
		nbt.setBoolean(WITH_NAME, this.withName);
	}
}
