package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ToggledKeys;
import net.minecraft.client.settings.KeyBinding;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets {@link ToggledKeys} switch keys instead of holding them. */
@Mixin(KeyBinding.class)
public abstract class ToggledKeyMixin {
	@Shadow
	private boolean pressed;

	@Redirect(method = "setKeyBindState", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/settings/KeyBinding;pressed:Z"))
	private static void version$setPressed(final KeyBinding key, final boolean isPressed) {
		ToggledKeyMixin toggled = (ToggledKeyMixin) (Object) key;
		if (!ToggledKeys.isToggled(key)) {
			toggled.pressed = isPressed;
		} else if (isPressed) {
			toggled.pressed = !toggled.pressed;
		}
	}

	@Inject(method = "unpressKey", at = @At("HEAD"))
	private void version$rememberPressed(final CallbackInfo ci) {
		ToggledKeys.onReleased((KeyBinding) (Object) this);
	}
}
