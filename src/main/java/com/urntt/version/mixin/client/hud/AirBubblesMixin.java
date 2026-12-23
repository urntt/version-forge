package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.AirBubbles;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#AIR_BUBBLES}: draws the newer bubbles where Forge would draw 1.8.9's. */
@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class AirBubblesMixin extends GuiIngame {
	/** How far right of the middle the bars above the hotbar end. */
	@Unique
	private static final int VERSION$RIGHT = 91;
	/** How much room a row of icons takes. */
	@Unique
	private static final int VERSION$ROW = 10;

	/** How high up the next row of icons on the right side is. */
	@Shadow
	public static int right_height;

	@Unique
	private final AirBubbles version$airBubbles = new AirBubbles();

	private AirBubblesMixin(final Minecraft minecraft) {
		super(minecraft);
	}

	/** Forge draws the bubbles that are left if this answers that the player's head is underwater. */
	@Redirect(method = "renderAir", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/entity/player/EntityPlayer;isInsideOfMaterial(Lnet/minecraft/block/material/Material;)Z"))
	private boolean version$drawBubbles(final EntityPlayer player, final Material water, final int width, final int height) {
		boolean underwater = player.isInsideOfMaterial(water);
		if (VersionRules.client(Features.AIR_BUBBLES) != GameVersion.V26_4_1) {
			return underwater;
		}
		if (AirBubbles.areShown(player, underwater)) {
			this.version$airBubbles.draw(this, player, underwater, width / 2 + VERSION$RIGHT, height - right_height,
					this.updateCounter, this.rand);
			right_height += VERSION$ROW;
		}
		return false;
	}
}
