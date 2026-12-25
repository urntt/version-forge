package com.urntt.version.command.show;

import com.urntt.version.VersionRules;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.VersionNetworking;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** The bars that {@code /bossbar} has made. The world saves them, and players whose client has the mod see them. */
public final class BossBars extends WorldSavedData {
	private static final String NAME = "version_boss_bars";
	private static final String ORDER = "Order";
	private static final String BARS = "Bars";

	private final Map<ResourceLocation, BossBar> bars = new LinkedHashMap<>();
	private boolean isChanged;

	/** The game makes one like this. */
	public BossBars(final String name) {
		super(name);
	}

	public static BossBars get() {
		World world = MinecraftServer.getServer().worldServerForDimension(0);
		BossBars bars = (BossBars) world.loadItemData(BossBars.class, NAME);
		if (bars == null) {
			bars = new BossBars(NAME);
			world.setItemData(NAME, bars);
		}
		return bars;
	}

	static void change() {
		get().markDirty();
		get().isChanged = true;
	}

	public Collection<BossBar> all() {
		return this.bars.values();
	}

	public List<String> names() {
		return this.bars.keySet().stream().map(ResourceLocation::toString).collect(Collectors.toList());
	}

	/** A new bar, or null if there is one with this id. */
	BossBar add(final ResourceLocation id, final IChatComponent name) {
		if (this.bars.containsKey(id)) {
			return null;
		}
		BossBar bar = new BossBar(id, name);
		this.bars.put(id, bar);
		change();
		return bar;
	}

	void remove(final BossBar bar) {
		this.bars.remove(bar.id);
		change();
	}

	public BossBar need(final CommandSource source, final ResourceLocation id) throws CommandException {
		BossBar bar = this.bars.get(id);
		if (bar == null) {
			throw Replies.failure(source, "commands.version.bossbar.unknown", id.toString());
		}
		return bar;
	}

	/** Those that {@code player} sees. */
	public List<BossBar> of(final EntityPlayerMP player) {
		if (VersionRules.server(Features.DISPLAY_COMMANDS) != GameVersion.V26_4_1) {
			return Collections.emptyList();
		}
		return this.bars.values().stream().filter(bar -> bar.isSeenBy(player)).collect(Collectors.toList());
	}

	/** Tells the players at the end of a tick what has changed. */
	public static void tick() {
		BossBars bars = get();
		if (bars.isChanged) {
			bars.isChanged = false;
			MinecraftServer.getServer().getConfigurationManager().getPlayerList().forEach(VersionNetworking::sendBossBars);
		}
	}

	@Override
	public void readFromNBT(final NBTTagCompound nbt) {
		this.bars.clear();
		String order = nbt.getString(ORDER);
		for (String id : order.isEmpty() ? new String[0] : order.split(" ")) {
			ResourceLocation key = new ResourceLocation(id);
			this.bars.put(key, BossBar.read(key, nbt.getCompoundTag(BARS).getCompoundTag(id)));
		}
	}

	@Override
	public void writeToNBT(final NBTTagCompound nbt) {
		NBTTagCompound all = new NBTTagCompound();
		this.bars.forEach((id, bar) -> all.setTag(id.toString(), bar.write()));
		nbt.setString(ORDER, String.join(" ", this.names()));
		nbt.setTag(BARS, all);
	}
}
