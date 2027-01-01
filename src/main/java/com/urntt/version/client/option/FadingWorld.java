package com.urntt.version.client.option;

import net.minecraft.util.BlockPos;

/** The world as it is drawn, whose sections the {@link ChunkFade} lets appear. */
public interface FadingWorld {
	/** Whether enough of the blocks at {@code pos} is seen to draw the entities between them. */
	boolean version$showsEntitiesAt(BlockPos pos);
}
