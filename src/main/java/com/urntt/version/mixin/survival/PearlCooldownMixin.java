package com.urntt.version.mixin.survival;

import com.urntt.version.survival.PearlCooldown;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Every player has a {@link PearlCooldown}. */
@Mixin(EntityPlayer.class)
public abstract class PearlCooldownMixin implements PearlCooldown.Holder {
	@Unique
	private final PearlCooldown version$cooldown = new PearlCooldown();

	@Override
	public PearlCooldown version$pearlCooldown() {
		return this.version$cooldown;
	}
}
