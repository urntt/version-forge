package com.urntt.version.movement;

import java.util.Collections;
import java.util.List;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

/**
 * Stands in for the boxes in the way of a movement whose result is already known: vanilla asks every box how far the
 * entity gets along each axis, and this one answers with that result.
 */
public final class ResolvedMovement extends AxisAlignedBB {
	private final Vec3 movement;

	private ResolvedMovement(final Vec3 movement) {
		super(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
		this.movement = movement;
	}

	/** The boxes that make vanilla's {@code Entity.moveEntity} move the entity by exactly {@code movement}. */
	public static List<AxisAlignedBB> to(final Vec3 movement) {
		return Collections.singletonList(new ResolvedMovement(movement));
	}

	@Override
	public double calculateXOffset(final AxisAlignedBB other, final double offsetX) {
		return this.movement.xCoord;
	}

	@Override
	public double calculateYOffset(final AxisAlignedBB other, final double offsetY) {
		return this.movement.yCoord;
	}

	@Override
	public double calculateZOffset(final AxisAlignedBB other, final double offsetZ) {
		return this.movement.zCoord;
	}
}
