package com.urntt.version.mixin.client.camera;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The direction an entity with these angles looks in. */
@Mixin(Entity.class)
public interface LookAccessor {
	@Invoker("getVectorForRotation")
	Vec3 version$directionOf(float pitch, float yaw);
}
