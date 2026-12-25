package com.urntt.version.mixin.command;

import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.inventory.AnimalChest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets commands see what a horse carries. */
@Mixin(EntityHorse.class)
public interface HorseChestAccessor {
	@Accessor("horseChest")
	AnimalChest version$chest();
}
