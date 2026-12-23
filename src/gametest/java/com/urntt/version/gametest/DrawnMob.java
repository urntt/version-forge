package com.urntt.version.gametest;

import net.minecraft.entity.Entity;
import org.lwjgl.util.vector.Matrix4f;

/** Remembers how OpenGL places the last entity that was drawn, see {@code mixin.RenderManagerMixin}. */
public final class DrawnMob {
	private static boolean isRecording;
	private static Matrix4f placement;
	private static String name;

	private DrawnMob() {
	}

	public static void record(final Entity entity) {
		if (isRecording) {
			placement = ModelView.current();
			name = entity.getName();
		}
	}

	/** Where {@code draw} draws an entity, from where it starts, or null if it draws none. */
	static Matrix4f of(final Runnable draw) {
		placement = null;
		name = null;
		isRecording = true;
		try {
			ModelView.of(draw);
			return placement;
		} finally {
			isRecording = false;
		}
	}

	/** The name of that entity. */
	static String name() {
		return name;
	}
}
