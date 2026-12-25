package com.urntt.version.mixin.command;

import java.util.UUID;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a command change an entity's data without its identity. */
@Mixin(Entity.class)
public interface EntityIdAccessor {
	@Accessor("entityUniqueID")
	void version$setUniqueId(UUID id);
}
