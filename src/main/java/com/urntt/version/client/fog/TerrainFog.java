package com.urntt.version.client.fog;

import com.urntt.version.client.gl.GlPrograms;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * A second fog for the blocks, which hides where the world ends: a small shader that only decides how thick the fog is at
 * every corner, while OpenGL draws all else as it always does. The thicker one of the two fogs counts, as in 26.4.1.
 */
public final class TerrainFog {
	/** The distance is measured to the camera for the fog of the air, and along the ground or up and down for the other one. */
	private static final String SHADER = "#version 120\n"
			+ "uniform float start;\n"
			+ "uniform float end;\n"
			+ "void main() {\n"
			+ "	gl_Position = ftransform();\n"
			+ "	gl_FrontColor = gl_Color;\n"
			+ "	gl_BackColor = gl_Color;\n"
			+ "	gl_TexCoord[0] = gl_TextureMatrix[0] * gl_MultiTexCoord0;\n"
			+ "	gl_TexCoord[1] = gl_TextureMatrix[1] * gl_MultiTexCoord1;\n"
			+ "	vec3 seen = (gl_ModelViewMatrix * gl_Vertex).xyz;\n"
			+ "	vec3 way = seen * mat3(gl_ModelViewMatrix);\n"
			+ "	float air = clamp((length(seen) - gl_Fog.start) * gl_Fog.scale, 0.0, 1.0);\n"
			+ "	float far = clamp((max(length(way.xz), abs(way.y)) - start) / (end - start), 0.0, 1.0);\n"
			+ "	gl_FogFragCoord = gl_Fog.start + max(air, far) / gl_Fog.scale;\n"
			+ "}\n";
	/** Whether OptiFine draws with the shaders of a pack, or {@code null} without OptiFine. */
	private static final MethodHandle USES_SHADER_PACK = findOptiFine();

	private int program;
	private int startPlace;
	private int endPlace;
	private boolean isBroken;
	private boolean isUsed;
	private boolean isDrawing;
	private float start;
	private float end;

	/** Uses this fog from now on, from {@code start} to {@code end} blocks away, or returns false if that is not possible. */
	public boolean use(final float start, final float end) {
		this.isUsed = !this.isBroken && GLContext.getCapabilities().OpenGL21 && OpenGlHelper.shadersSupported && !usesShaderPack();
		this.start = start;
		this.end = end;
		return this.isUsed;
	}

	public void stopUsing() {
		this.isUsed = false;
	}

	public boolean isUsed() {
		return this.isUsed;
	}

	public float start() {
		return this.start;
	}

	public float end() {
		return this.end;
	}

	/** Before blocks are drawn. */
	public void begin() {
		if (!this.isUsed) {
			return;
		}
		if (this.program == 0 && !this.compile()) {
			this.isBroken = true;
			this.isUsed = false;
			return;
		}
		this.isDrawing = true;
		OpenGlHelper.glUseProgram(this.program);
		GL20.glUniform1f(this.startPlace, this.start);
		GL20.glUniform1f(this.endPlace, this.end);
		// Some drivers would take the distance otherwise, although there is a shader.
		GL11.glFogi(GL14.GL_FOG_COORDINATE_SOURCE, GL14.GL_FOG_COORDINATE);
	}

	/** After blocks are drawn. */
	public void finish() {
		if (this.isDrawing) {
			this.isDrawing = false;
			OpenGlHelper.glUseProgram(0);
			GL11.glFogi(GL14.GL_FOG_COORDINATE_SOURCE, GL14.GL_FRAGMENT_DEPTH);
		}
	}

	private boolean compile() {
		this.program = GlPrograms.make("The fog of the blocks", SHADER, null);
		if (this.program == 0) {
			return false;
		}
		this.startPlace = GL20.glGetUniformLocation(this.program, "start");
		this.endPlace = GL20.glGetUniformLocation(this.program, "end");
		return true;
	}

	private static MethodHandle findOptiFine() {
		try {
			return MethodHandles.publicLookup().findStatic(Class.forName("Config"), "isShaders", MethodType.methodType(boolean.class));
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	private static boolean usesShaderPack() {
		if (USES_SHADER_PACK == null) {
			return false;
		}
		try {
			return (boolean) USES_SHADER_PACK.invokeExact();
		} catch (Throwable e) {
			throw new IllegalStateException("OptiFine did not tell whether it uses shaders", e);
		}
	}
}
