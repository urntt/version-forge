package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** What happens to blocks by chance would load the chunks around those whom {@link SpectatorChunks} ignores. */
@Mixin(World.class)
public abstract class ActiveChunksMixin {
	@Redirect(method = "setActivePlayerChunksAndCheckLight", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/world/World;playerEntities:Ljava/util/List;"))
	private List<EntityPlayer> version$leaveOut(final World world) {
		return !world.isRemote && SpectatorChunks.isAnyoneIgnored()
				? world.playerEntities.stream().filter(player -> !SpectatorChunks.isIgnored(player)).collect(Collectors.toList()) : world.playerEntities;
	}
}
