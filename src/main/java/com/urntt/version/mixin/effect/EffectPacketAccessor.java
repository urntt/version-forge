package com.urntt.version.mixin.effect;

import net.minecraft.network.play.server.S1DPacketEntityEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The number of the effect that the server tells an entity has, which only clients can ask the packet for. */
@Mixin(S1DPacketEntityEffect.class)
public interface EffectPacketAccessor {
	@Accessor("effectId")
	byte version$getEffect();
}
