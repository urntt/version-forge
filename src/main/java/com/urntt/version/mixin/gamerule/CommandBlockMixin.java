package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link NewerGameRule#COMMAND_BLOCKS_ENABLED}: command blocks run while both it and the server's setting are on. */
@Mixin(CommandBlockLogic.class)
public abstract class CommandBlockMixin {
	@Redirect(method = "trigger", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isCommandBlockEnabled()Z"))
	private boolean version$run(final MinecraftServer server, final World world) {
		return server.isCommandBlockEnabled() && NewerGameRule.COMMAND_BLOCKS_ENABLED.isOn(world);
	}
}
