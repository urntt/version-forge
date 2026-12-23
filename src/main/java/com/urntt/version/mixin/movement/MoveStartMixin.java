package com.urntt.version.mixin.movement;

import com.urntt.version.entity.MoveStart;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every entity knows its {@link MoveStart}. */
@Mixin(Entity.class)
public abstract class MoveStartMixin implements MoveStart {
	@Unique
	private double version$moveStartY;

	@Override
	public double version$startOfMoveY() {
		return this.version$moveStartY;
	}

	@Inject(method = "moveEntity", at = @At("HEAD"))
	private void version$noteHeight(final double x, final double y, final double z, final CallbackInfo info) {
		this.version$moveStartY = ((Entity) (Object) this).posY;
	}
}
