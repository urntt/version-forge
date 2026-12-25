package com.urntt.version.command.show;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** The stopwatches of {@code /stopwatch}, which count real time while the server runs. The world saves how far they are. */
public final class Stopwatches extends WorldSavedData {
	private static final String NAME = "version_stopwatches";
	private static final double NANOS = 1.0E9;

	/** When each would have started if it had run all the time. */
	private final Map<String, Long> starts = new TreeMap<>();

	/** The game makes one like this. */
	public Stopwatches(final String name) {
		super(name);
	}

	public static Stopwatches get() {
		World world = MinecraftServer.getServer().worldServerForDimension(0);
		Stopwatches stopwatches = (Stopwatches) world.loadItemData(Stopwatches.class, NAME);
		if (stopwatches == null) {
			stopwatches = new Stopwatches(NAME);
			world.setItemData(NAME, stopwatches);
		}
		return stopwatches;
	}

	public Collection<String> names() {
		return this.starts.keySet();
	}

	/** Answers with whether there was none with this name. */
	boolean add(final ResourceLocation id) {
		return this.starts.putIfAbsent(id.toString(), System.nanoTime()) == null;
	}

	boolean restart(final ResourceLocation id) {
		return this.starts.replace(id.toString(), System.nanoTime()) != null;
	}

	boolean remove(final ResourceLocation id) {
		this.markDirty();
		return this.starts.remove(id.toString()) != null;
	}

	public double seconds(final CommandSource source, final ResourceLocation id) throws CommandException {
		Long start = this.starts.get(id.toString());
		if (start == null) {
			throw unknown(source, id);
		}
		return (System.nanoTime() - start) / NANOS;
	}

	static CommandException unknown(final CommandSource source, final ResourceLocation id) {
		return Replies.failure(source, "commands.version.stopwatch.does_not_exist", id.toString());
	}

	/** Its time goes on, so there is always something new to save. */
	@Override
	public boolean isDirty() {
		return super.isDirty() || !this.starts.isEmpty();
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		this.starts.clear();
		for (String id : nbt.getKeySet()) {
			this.starts.put(id, System.nanoTime() - nbt.getLong(id));
		}
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		long now = System.nanoTime();
		this.starts.forEach((id, start) -> nbt.setLong(id, now - start));
	}
}
