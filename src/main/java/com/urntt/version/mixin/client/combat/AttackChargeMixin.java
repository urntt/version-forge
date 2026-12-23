package com.urntt.version.mixin.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What makes the player's {@link AttackStrength} start over on their own client, as in 26.4.1 ({@code
 * MultiPlayerGameMode}). Also {@link Features#SWORD_BLOCK} on servers that let swords block.
 */
@Mixin(PlayerControllerMP.class)
public abstract class AttackChargeMixin {
	@Shadow
	@Final
	private Minecraft mc;

	@Inject(method = "attackEntity", at = @At("RETURN"))
	private void version$attacked(final EntityPlayer player, final Entity target, final CallbackInfo info) {
		AttackStrength.of(player).reset();
	}

	/** Only reached when the player was mining. */
	@Inject(method = "resetBlockRemoving", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;isHittingBlock:Z"))
	private void version$stoppedMining(final CallbackInfo info) {
		AttackStrength.of(this.mc.thePlayer).reset();
	}

	/**
	 * Any server without this rule would block with the sword until the client tells it to stop, which it never would,
	 * because it does not block itself. So it does not tell of the click either.
	 */
	@Inject(method = "sendUseItem", at = @At("HEAD"), cancellable = true)
	private void version$keepFromBlocking(final EntityPlayer player, final World world, final ItemStack held,
			final CallbackInfoReturnable<Boolean> info) {
		if (held.getItem() instanceof ItemSword && VersionRules.client(Features.SWORD_BLOCK) == GameVersion.V26_4_1
				&& !ClientProxy.controller().isServers(Features.SWORD_BLOCK, GameVersion.V26_4_1)) {
			info.setReturnValue(false);
		}
	}
}
