package com.urntt.version.command.data;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** Data that belongs to no block and no entity, which only commands use. The world saves it. */
public final class Storages extends WorldSavedData {
	private static final String NAME = "version_command_storage";

	private final Map<String, NBTTagCompound> storages = new TreeMap<>();

	/** The game makes one like this. */
	public Storages(final String name) {
		super(name);
	}

	static Storages get() {
		World world = MinecraftServer.getServer().worldServerForDimension(0);
		Storages storages = (Storages) world.loadItemData(Storages.class, NAME);
		if (storages == null) {
			storages = new Storages(NAME);
			world.setItemData(NAME, storages);
		}
		return storages;
	}

	NBTTagCompound of(final ResourceLocation id) {
		NBTTagCompound data = this.storages.get(id.toString());
		return data == null ? new NBTTagCompound() : (NBTTagCompound) data.copy();
	}

	void put(final ResourceLocation id, final NBTTagCompound data) {
		this.storages.put(id.toString(), data);
		this.markDirty();
	}

	List<String> names() {
		return this.storages.keySet().stream().collect(Collectors.toList());
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		this.storages.clear();
		for (String id : nbt.getKeySet()) {
			this.storages.put(id, nbt.getCompoundTag(id));
		}
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		this.storages.forEach(nbt::setTag);
	}
}
