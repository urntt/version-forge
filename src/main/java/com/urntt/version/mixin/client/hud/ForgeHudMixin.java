package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.EffectIcons;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.GuiIngameForge;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What Forge draws around the screen: {@link Features#HUD_EFFECTS}, {@link Features#HEART_FLASH}, {@link
 * Features#BOAT_FOOD}, and {@link Features#CHAT_POSITION}.
 */
@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class ForgeHudMixin extends GuiIngame {
	/** How many ticks of a flash the hearts are light, and then dark. */
	@Unique
	private static final int VERSION$FLASH_TICKS = 3;
	@Unique
	private static final int VERSION$LAST_FLASH_TICK = 10;
	/** How much higher the newer chat is. */
	@Unique
	private static final int VERSION$CHAT_RISE = 12;

	private ForgeHudMixin(final Minecraft minecraft) {
		super(minecraft);
	}

	@Shadow
	public abstract ScaledResolution getResolution();

	/** The newer game draws the icons above the hotbar and the hearts, and what fills the screen over them. */
	@Inject(method = "renderGameOverlay", remap = true, at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraftforge/client/GuiIngameForge;renderSleepFade(II)V"))
	private void version$drawEffects(final float partialTicks, final CallbackInfo ci) {
		if (VersionRules.client(Features.HUD_EFFECTS) == GameVersion.V26_4_1) {
			EffectIcons.draw(this.getResolution().getScaledWidth());
		}
	}

	/** Forge leaves out the food of a player who rides something. */
	@Redirect(method = "renderGameOverlay", remap = true, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;ridingEntity:Lnet/minecraft/entity/Entity;"))
	private Entity version$vehicleWithHealth(final EntityPlayerSP player) {
		boolean isNewer = VersionRules.client(Features.BOAT_FOOD) == GameVersion.V26_4_1;
		return isNewer && !(player.ridingEntity instanceof EntityLivingBase) ? null : player.ridingEntity;
	}

	/**
	 * The tick until which the hearts flash. 1.7.10 let them flash by how long the player cannot be hurt again, for which it
	 * answers a tick that is in a light part of the flash or already over.
	 */
	@Redirect(method = "renderHealth", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, remap = true,
			target = "Lnet/minecraftforge/client/GuiIngameForge;healthUpdateCounter:J"))
	private long version$flashEnd(final GuiIngameForge hud) {
		if (VersionRules.client(Features.HEART_FLASH) != GameVersion.V1_7_10) {
			return this.healthUpdateCounter;
		}
		int ticks = this.mc.thePlayer.hurtResistantTime;
		return ticks >= VERSION$LAST_FLASH_TICK && ticks / VERSION$FLASH_TICKS % 2 == 1 ? this.updateCounter + VERSION$FLASH_TICKS : 0L;
	}

	/** The health before the player was hurt, whose hearts flash. 1.7.10 meant to show it, but did not know it. */
	@Redirect(method = "renderHealth", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, remap = true,
			target = "Lnet/minecraftforge/client/GuiIngameForge;lastPlayerHealth:I"))
	private int version$lostHearts(final GuiIngameForge hud) {
		return VersionRules.client(Features.HEART_FLASH) == GameVersion.V1_7_10 ? 0 : this.lastPlayerHealth;
	}

	@ModifyConstant(method = "renderChat", constant = @Constant(intValue = 48))
	private int version$raiseChat(final int vanilla) {
		return VersionRules.client(Features.CHAT_POSITION) == GameVersion.V26_4_1 ? vanilla + VERSION$CHAT_RISE : vanilla;
	}
}
