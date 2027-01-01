package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.UUID;
import net.minecraft.entity.monster.EntityPigZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The anger that zombie pigmen have in 1.8.9, for {@link NewerGameRule#UNIVERSAL_ANGER} and {@link NewerGameRule#FORGIVE_DEAD_PLAYERS}. */
@Mixin(EntityPigZombie.class)
public interface PigmanAngerAccessor {
	@Accessor("angerLevel")
	void version$setAnger(int ticks);

	@Accessor("randomSoundDelay")
	void version$setSoundDelay(int ticks);

	@Accessor("angerTargetUUID")
	UUID version$getAngerTarget();

	@Accessor("angerTargetUUID")
	void version$setAngerTarget(UUID player);
}
