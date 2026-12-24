package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.boat.Boats;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.FluidContact;
import com.urntt.version.movement.FluidCurrents;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#FLUID_BOX}, {@link Features#WATER_CURRENT}, and {@link Features#LAVA_CURRENT} for players, on both sides: the
 * server decides with the fluids a player touches whether water ends a fall and lava burns. Also {@link Boats}, whose
 * passengers are dry.
 */
@Mixin(Entity.class)
public abstract class FluidContactMixin {
	/** Vanilla looks for water and lets it push at once, also in the middle of a movement that gets a player into water. */
	@Redirect(method = "handleWaterMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;handleMaterialAcceleration("
			+ "Lnet/minecraft/util/AxisAlignedBB;Lnet/minecraft/block/material/Material;Lnet/minecraft/entity/Entity;)Z"))
	private boolean version$touchWater(final World world, final AxisAlignedBB box, final Material water, final Entity self) {
		boolean ownPush = VersionRules.version(Features.WATER_CURRENT, self) == GameVersion.V26_4_1;
		if (!(self instanceof EntityPlayer) || !ownPush && VersionRules.version(Features.FLUID_BOX, self) != GameVersion.V26_4_1) {
			return !Boats.keepDry(self) && world.handleMaterialAcceleration(box, water, self);
		}
		FluidContact contact = FluidContact.of(self, water);
		if (!ownPush && self.isPushedByWater()) {
			Vec3 push = contact.fullPush();
			self.motionX += push.xCoord;
			self.motionY += push.yCoord;
			self.motionZ += push.zCoord;
		}
		return contact.isInside();
	}

	@Inject(method = "onEntityUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;handleWaterMovement()Z", shift = At.Shift.AFTER))
	private void version$push(final CallbackInfo ci) {
		if ((Object) this instanceof EntityPlayer) {
			FluidCurrents.push((EntityPlayer) (Object) this);
			((PosedPlayer) this).version$updateSwimming();
		}
	}

	@Inject(method = "isInLava", at = @At("HEAD"), cancellable = true)
	private void version$touchLava(final CallbackInfoReturnable<Boolean> cir) {
		Entity self = (Entity) (Object) this;
		if (self instanceof EntityPlayer && VersionRules.version(Features.FLUID_BOX, self) == GameVersion.V26_4_1) {
			cir.setReturnValue(FluidContact.of(self, Material.lava).isInside());
		}
	}
}
