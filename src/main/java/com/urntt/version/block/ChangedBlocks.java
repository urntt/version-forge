package com.urntt.version.block;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Where something about blocks has changed that vanilla does not tell clients, for one feature. Only for the server's thread. */
public final class ChangedBlocks {
	private final Map<World, Set<BlockPos>> places = new WeakHashMap<>();

	public void add(final World world, final BlockPos pos) {
		this.places.computeIfAbsent(world, key -> new LinkedHashSet<>()).add(new BlockPos(pos));
	}

	/** Calls {@code teller} for each player who sees changed places, once clients have learned about new blocks there. */
	public void tell(final TickEvent.WorldTickEvent event, final BiConsumer<EntityPlayerMP, List<BlockPos>> teller) {
		if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) {
			return;
		}
		Set<BlockPos> changed = this.places.remove(event.world);
		if (changed == null) {
			return;
		}
		for (EntityPlayer player : event.world.playerEntities) {
			List<BlockPos> seen = new ArrayList<>();
			for (BlockPos pos : changed) {
				if (((WorldServer) event.world).getPlayerManager().isPlayerWatchingChunk((EntityPlayerMP) player, pos.getX() >> 4, pos.getZ() >> 4)) {
					seen.add(pos);
				}
			}
			if (!seen.isEmpty()) {
				teller.accept((EntityPlayerMP) player, seen);
			}
		}
	}
}
