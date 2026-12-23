package com.urntt.version.mixin.entity;

import com.urntt.version.entity.Bouncing;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class BouncingMixin implements Bouncing {
	@Unique
	private boolean version$bounced;

	@Override
	public void version$bounce() {
		this.version$bounced = true;
	}

	@Override
	public boolean version$takeBounce() {
		boolean bounced = this.version$bounced;
		this.version$bounced = false;
		return bounced;
	}
}
