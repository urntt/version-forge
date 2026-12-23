package com.urntt.version.entity;

/** Where an entity was before the movement that it is in, for blocks that need to know how far it got. */
public interface MoveStart {
	double version$startOfMoveY();
}
