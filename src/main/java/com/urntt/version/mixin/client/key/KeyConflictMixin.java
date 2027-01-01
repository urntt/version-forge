package com.urntt.version.mixin.client.key;

import com.urntt.version.client.GameKey;
import java.util.Arrays;
import net.minecraft.client.gui.GuiKeyBindingList;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.lib.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Warns of two bindings with the same key only if they get in each other's way, now that there are the {@link GameKey}s. */
@Mixin(GuiKeyBindingList.KeyEntry.class)
public abstract class KeyConflictMixin {
	@Shadow
	@Final
	private KeyBinding keybinding;

	@Redirect(method = "drawEntry", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/settings/GameSettings;keyBindings:[Lnet/minecraft/client/settings/KeyBinding;"))
	private KeyBinding[] version$conflictingBindings(final GameSettings settings) {
		return Arrays.stream(settings.keyBindings).filter(other -> GameKey.mayConflict(this.keybinding, other)).toArray(KeyBinding[]::new);
	}
}
