package com.urntt.version.client.gl;

import com.urntt.version.VersionMod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Makes the small shaders with which the mod draws what OpenGL cannot do by itself. */
public final class GlPrograms {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	private static final int LONGEST_LOG = 1024;

	private GlPrograms() {
	}

	/**
	 * Returns a program, or 0 and tells the log if the driver cannot make it.
	 *
	 * @param what what cannot be drawn then, for the log
	 * @param fragment the source of the part that decides the color, or {@code null} to let OpenGL do it
	 */
	public static int make(final String what, final String vertex, final String fragment) {
		int program = GL20.glCreateProgram();
		if (!attach(program, GL20.GL_VERTEX_SHADER, vertex, what) || fragment != null && !attach(program, GL20.GL_FRAGMENT_SHADER, fragment, what)) {
			return 0;
		}
		GL20.glLinkProgram(program);
		if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
			LOGGER.warn("{} cannot be drawn: {}", what, GL20.glGetProgramInfoLog(program, LONGEST_LOG));
			return 0;
		}
		return program;
	}

	private static boolean attach(final int program, final int kind, final String source, final String what) {
		int shader = GL20.glCreateShader(kind);
		GL20.glShaderSource(shader, source);
		GL20.glCompileShader(shader);
		if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
			LOGGER.warn("{} cannot be drawn: {}", what, GL20.glGetShaderInfoLog(shader, LONGEST_LOG));
			return false;
		}
		GL20.glAttachShader(program, shader);
		// The program keeps it as long as it needs it.
		GL20.glDeleteShader(shader);
		return true;
	}
}
