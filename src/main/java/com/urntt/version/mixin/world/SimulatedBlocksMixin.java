package com.urntt.version.mixin.world;

import com.urntt.version.world.SimulationDistance;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets blocks wait outside the {@link SimulationDistance}: what happens to them by chance, and what they have planned. */
@Mixin(WorldServer.class)
public abstract class SimulatedBlocksMixin {
	/** How long what a block has planned is put off before the distance is looked at again. */
	@Unique
	private static final long PAUSE = 20L;

	@Shadow
	@Final
	private Set<NextTickListEntry> pendingTickListEntriesHashSet;
	@Shadow
	@Final
	private TreeSet<NextTickListEntry> pendingTickListEntriesTreeSet;

	@Inject(method = "getRenderDistanceChunks", at = @At("RETURN"), cancellable = true)
	private void version$limitChance(final CallbackInfoReturnable<Integer> info) {
		info.setReturnValue(SimulationDistance.limitChunks(info.getReturnValue()));
	}

	@Redirect(method = "tickUpdates", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", remap = false))
	private boolean version$putOff(final List<Object> due, final Object entry) {
		NextTickListEntry planned = (NextTickListEntry) entry;
		if (SimulationDistance.runsBlockAt((World) (Object) this, planned.position)) {
			return due.add(planned);
		}
		NextTickListEntry later = new NextTickListEntry(planned.position, planned.getBlock());
		later.setScheduledTime(planned.scheduledTime + PAUSE);
		later.setPriority(planned.priority);
		this.pendingTickListEntriesTreeSet.add(later);
		return this.pendingTickListEntriesHashSet.add(later);
	}
}
