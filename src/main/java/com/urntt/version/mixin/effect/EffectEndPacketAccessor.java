package com.urntt.version.mixin.effect;

import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The number of the effect that the server tells has ended, which only clients can ask the packet for. */
@Mixin(S1EPacketRemoveEntityEffect.class)
public interface EffectEndPacketAccessor {
	@Accessor("effectId")
	int version$getEffect();
}
