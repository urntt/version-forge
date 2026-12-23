package com.urntt.version.mixin.client.entity;

import com.urntt.version.client.entity.RemoteEntity;
import com.urntt.version.client.entity.RemoteMovement;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class RemoteEntityMixin implements RemoteEntity {
	@Unique
	private RemoteMovement version$movement;

	@Override
	public RemoteMovement version$movement() {
		if (this.version$movement == null) {
			this.version$movement = new RemoteMovement();
		}
		return this.version$movement;
	}
}
