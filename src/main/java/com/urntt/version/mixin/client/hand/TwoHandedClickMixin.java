package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.HandClicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Which hand right-clicks, see {@link HandClicks}. */
@Mixin(Minecraft.class)
public abstract class TwoHandedClickMixin {
	@Shadow
	public PlayerControllerMP playerController;
	@Shadow
	public WorldClient theWorld;
	@Shadow
	public EntityPlayerSP thePlayer;
	@Shadow
	public EntityRenderer entityRenderer;

	@Shadow
	protected abstract void rightClickMouse();

	@Inject(method = "rightClickMouse", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;rightClickDelayTimer:I",
			opcode = Opcodes.PUTFIELD))
	private void version$startClick(final CallbackInfo info) {
		HandClicks.start(this.thePlayer);
	}

	@Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;"
			+ "onPlayerRightClick(Lnet/minecraft/client/entity/EntityPlayerSP;Lnet/minecraft/client/multiplayer/WorldClient;"
			+ "Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;Lnet/minecraft/util/Vec3;)Z"))
	private boolean version$clickBlock(final PlayerControllerMP controller, final EntityPlayerSP player, final WorldClient world,
			final ItemStack stack, final BlockPos pos, final EnumFacing side, final Vec3 point) {
		boolean succeeded = controller.onPlayerRightClick(player, world, stack, pos, side, point);
		HandClicks.clickBlock(stack, succeeded);
		return succeeded;
	}

	@Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;"
			+ "sendUseItem(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;)Z"))
	private boolean version$useItem(final PlayerControllerMP controller, final EntityPlayer player, final World world, final ItemStack stack) {
		return !HandClicks.waits(this.thePlayer, stack) && controller.sendUseItem(player, world, stack);
	}

	@Inject(method = "rightClickMouse", at = @At("RETURN"))
	private void version$finishClick(final CallbackInfo info) {
		HandClicks.finish(this.thePlayer, this::rightClickMouse, this::version$useSword);
	}

	@Unique
	private void version$useSword() {
		ItemStack sword = this.thePlayer.inventory.getCurrentItem();
		if (sword != null && this.playerController.sendUseItem(this.thePlayer, this.theWorld, sword)) {
			this.entityRenderer.itemRenderer.resetEquippedProgress2();
		}
	}
}
