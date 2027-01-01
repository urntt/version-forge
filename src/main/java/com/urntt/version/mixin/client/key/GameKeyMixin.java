package com.urntt.version.mixin.client.key;

import com.urntt.version.client.GameKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets the player choose the {@link GameKey}s. */
@Mixin(Minecraft.class)
public abstract class GameKeyMixin {
	@Shadow
	public EntityPlayerSP thePlayer;
	@Shadow
	public GuiIngame ingameGUI;

	/** Changes the number of the key once the bindings have heard of it. */
	@ModifyVariable(method = "runTick", ordinal = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;dispatchKeypresses()V", shift = At.Shift.AFTER))
	private int version$vanillaKey(final int key) {
		return GameKey.vanillaKey(key);
	}

	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;isKeyDown(I)Z", remap = false))
	private boolean version$isChosenKeyDown(final int key) {
		return key == Keyboard.KEY_F3 ? GameKey.COMBINATION.isHeld() : key == Keyboard.KEY_C ? GameKey.CRASH.isHeld() : Keyboard.isKeyDown(key);
	}

	/** Vanilla asks this to open the menu with the middle mouse button, which {@link #version$press} does instead. */
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isSpectator()Z", ordinal = 0))
	private boolean version$leaveMenu(final EntityPlayerSP player) {
		return false;
	}

	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;onTick(I)V"))
	private void version$press(final int key) {
		if (this.thePlayer.isSpectator() && GameKey.SPECTATOR_MENU.is(key)) {
			this.ingameGUI.getSpectatorGui().func_175261_b();
		} else {
			KeyBinding.onTick(key);
		}
	}
}
