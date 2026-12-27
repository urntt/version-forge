package com.urntt.version.mixin.client.hud;

import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyBinding.class)
public interface KeyBindingAccessor {
	/** Every key binding, in the order that decides which one a key belongs to. */
	@Accessor("keybindArray")
	static List<KeyBinding> version$all() {
		throw new AssertionError();
	}

	/** How often the key was pressed without the game having done something about it. */
	@Accessor("pressTime")
	int version$getPresses();
}
