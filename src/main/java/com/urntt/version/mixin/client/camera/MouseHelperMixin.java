package com.urntt.version.mixin.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.camera.RawMouse;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MouseHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MOUSE_INPUT}: replaces how far the cursor moved by how far the mouse did, see {@link RawMouse}. */
@Mixin(MouseHelper.class)
public abstract class MouseHelperMixin {
	@Shadow
	public int deltaX;
	@Shadow
	public int deltaY;

	@Inject(method = "grabMouseCursor", at = @At("HEAD"))
	private void version$forgetMovement(final CallbackInfo info) {
		ClientProxy.rawMouse().pause();
	}

	@Inject(method = "mouseXYChange", at = @At("RETURN"))
	private void version$readMouse(final CallbackInfo info) {
		RawMouse mouse = ClientProxy.rawMouse();
		if (VersionRules.client(Features.MOUSE_INPUT) != GameVersion.V26_4_1) {
			mouse.pause();
			return;
		}
		mouse.update(this.deltaX, this.deltaY, Minecraft.getSystemTime());
		this.deltaX = mouse.deltaX();
		this.deltaY = mouse.deltaY();
	}
}
