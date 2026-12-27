package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.ItemUses;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.mixin.client.hud.KeyBindingAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link NewerOption#SWING_ON_CLICKS}. */
@Mixin(Minecraft.class)
public abstract class ClickWhileUsingMixin {
	@Shadow
	public EntityPlayerSP thePlayer;
	@Shadow
	public GameSettings gameSettings;

	/** Where vanilla decides whether the clicks since the last tick do something or are thrown away. */
	@Inject(method = "runTick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isUsingItem()Z", ordinal = 0))
	private void version$click(final CallbackInfo ci) {
		if (this.thePlayer.isUsingItem() && ((KeyBindingAccessor) this.gameSettings.keyBindAttack).version$getPresses() > 0) {
			ItemUses.click(this.thePlayer);
		}
	}
}
