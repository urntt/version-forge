package com.urntt.version.command.function;

import com.urntt.version.VersionMod;
import com.urntt.version.command.CommandSource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import org.apache.logging.log4j.LogManager;

/** The functions that {@code /schedule} lets run later. The world saves them. */
public final class ScheduledFunctions extends WorldSavedData {
	private static final String NAME = "version_scheduled_functions";
	private static final String LIST = "Functions";
	private static final String FUNCTION = "Name";
	private static final String TIME = "Time";

	private final List<Entry> entries = new ArrayList<>();

	/** The game makes one like this. */
	public ScheduledFunctions(final String name) {
		super(name);
	}

	static World world() {
		return MinecraftServer.getServer().worldServerForDimension(0);
	}

	static ScheduledFunctions get() {
		ScheduledFunctions scheduled = (ScheduledFunctions) world().loadItemData(ScheduledFunctions.class, NAME);
		if (scheduled == null) {
			scheduled = new ScheduledFunctions(NAME);
			world().setItemData(NAME, scheduled);
		}
		return scheduled;
	}

	void add(final String function, final long time) {
		if (this.entries.stream().noneMatch(entry -> entry.function.equals(function) && entry.time == time)) {
			int index = 0;
			while (index < this.entries.size() && this.entries.get(index).time <= time) {
				index++;
			}
			this.entries.add(index, new Entry(function, time));
			this.markDirty();
		}
	}

	/** Forgets a function, and answers with how many times it would have run. */
	int remove(final String function) {
		int count = this.entries.size();
		this.entries.removeIf(entry -> entry.function.equals(function));
		if (this.entries.size() < count) {
			this.markDirty();
		}
		return count - this.entries.size();
	}

	List<String> names() {
		return this.entries.stream().map(entry -> entry.function).distinct().collect(Collectors.toList());
	}

	void run(final CommandSource source) {
		long now = world().getTotalWorldTime();
		while (!this.entries.isEmpty() && this.entries.get(0).time <= now) {
			Functions.Called due = Functions.Called.parse(this.entries.remove(0).function);
			this.markDirty();
			List<CommandFunction> functions = due.find();
			if (functions == null) {
				continue;
			}
			for (CommandFunction function : functions) {
				try {
					Functions.run(source, function, null);
				} catch (CommandException e) {
					LogManager.getLogger(VersionMod.MOD_ID).warn("Could not run the function {}: {}", function.id, e.getMessage());
				}
			}
		}
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		this.entries.clear();
		NBTTagList list = nbt.getTagList(LIST, Constants.NBT.TAG_COMPOUND);
		for (int index = 0; index < list.tagCount(); index++) {
			this.entries.add(new Entry(list.getCompoundTagAt(index).getString(FUNCTION), list.getCompoundTagAt(index).getLong(TIME)));
		}
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		NBTTagList list = new NBTTagList();
		for (Entry entry : this.entries) {
			NBTTagCompound saved = new NBTTagCompound();
			saved.setString(FUNCTION, entry.function);
			saved.setLong(TIME, entry.time);
			list.appendTag(saved);
		}
		nbt.setTag(LIST, list);
	}

	private static final class Entry {
		private final String function;
		private final long time;

		private Entry(final String function, final long time) {
			this.function = function;
			this.time = time;
		}
	}
}
