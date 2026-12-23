package com.urntt.version.mixin.client.block;

import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import com.urntt.version.client.block.BlockOutline;
import com.urntt.version.client.option.ContrastOutline;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The outline of the block the player aims at, for {@link BlockShapes} and {@link ContrastOutline}. */
@Mixin(RenderGlobal.class)
public abstract class BlockOutlineMixin {
	@Shadow
	private WorldClient theWorld;

	@Redirect(method = "drawSelectionBox", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/RenderGlobal;drawSelectionBoundingBox(Lnet/minecraft/util/AxisAlignedBB;)V"))
	private void version$drawOutline(final AxisAlignedBB vanilla, final EntityPlayer player, final MovingObjectPosition target,
			final int execute, final float partialTicks) {
		BlockPos pos = target.getBlockPos();
		BlockShape shape = BlockShapes.outline(this.theWorld, pos, this.theWorld.getBlockState(pos));
		if (shape == null) {
			ContrastOutline.draw(() -> RenderGlobal.drawSelectionBoundingBox(vanilla));
			return;
		}
		double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
		double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
		double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
		ContrastOutline.draw(() -> BlockOutline.draw(shape, pos.getX() - x, pos.getY() - y, pos.getZ() - z));
	}
}
