package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ChunkFade;
import com.urntt.version.client.option.FadingSection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers for the {@link ChunkFade} when a section got its blocks for the first time. */
@Mixin(RenderChunk.class)
public abstract class FadingSectionMixin implements FadingSection {
	@Unique
	private volatile long version$shownSince;

	@Override
	public long version$shownSince() {
		return this.version$shownSince;
	}

	@Inject(method = "setCompiledChunk", at = @At("RETURN"))
	private void version$show(final CompiledChunk blocks, final CallbackInfo info) {
		if (this.version$shownSince == 0L && blocks != CompiledChunk.DUMMY) {
			this.version$shownSince = Minecraft.getSystemTime();
		}
	}

	/** The section is used for another place, or not at all. */
	@Inject(method = "stopCompileTask", at = @At("RETURN"))
	private void version$forget(final CallbackInfo info) {
		this.version$shownSince = 0L;
	}
}
