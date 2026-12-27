package com.urntt.version.entity;

/**
 * Entities that a block threw back up. 26.4.1 tells clients where that was ({@code Entity.syncPosition}), so that they see
 * the lowest point; see {@link com.urntt.version.feature.Features#ENTITY_LERP}.
 */
public interface Bouncing {
	void version$bounce();

	/** Whether the entity has bounced since the last call. */
	boolean version$takeBounce();

	/** Keeps the entity from losing the bounce in the same tick, as dropped items do in 1.8.9. */
	void version$keepBounce();

	/** Whether {@link #version$keepBounce} was called since the last call. */
	boolean version$takeKeptBounce();
}
