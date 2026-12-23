package com.urntt.version.mixin.entity;

import com.urntt.version.entity.Bouncing;
import net.minecraft.block.BlockSlime;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockSlime.class)
public abstract class SlimeBlockMixin {
	@Inject(method = "onLanded", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;motionY:D", opcode = Opcodes.PUTFIELD))
	private void version$noteBounce(final World world, final Entity entity, final CallbackInfo info) {
		((Bouncing) entity).version$bounce();
	}
}
