package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.sound.SoundOutput;
import org.lwjgl.LWJGLException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import paulscode.sound.libraries.LibraryLWJGLOpenAL;

/** Lets {@link SoundOutput} open the device for the sounds. */
@Mixin(value = LibraryLWJGLOpenAL.class, remap = false)
public abstract class SoundOutputMixin {
	@Redirect(method = "init", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL;create()V"))
	private void version$openDevice() throws LWJGLException {
		ClientProxy.soundOutput().open();
	}
}
