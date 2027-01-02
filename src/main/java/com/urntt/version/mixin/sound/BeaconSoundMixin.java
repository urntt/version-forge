package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import java.util.List;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: beacons ({@code BeaconBlockEntity}). */
@Mixin(TileEntityBeacon.class)
public abstract class BeaconSoundMixin extends TileEntity {
	@Shadow
	@Final
	private List<TileEntityBeacon.BeamSegment> beamSegments;
	@Shadow
	private int levels;
	@Shadow
	private boolean isComplete;
	@Unique
	private boolean version$isKnown;
	@Unique
	private boolean version$isOn;

	@Inject(method = "updateSegmentColors", at = @At("HEAD"))
	private void version$noteState(final CallbackInfo ci) {
		if (!this.version$isKnown) {
			this.version$isKnown = true;
			// The server has told clients without doing anything.
			this.version$isOn = this.worldObj.isRemote && this.levels > 0;
		}
	}

	@Inject(method = "updateSegmentColors", at = @At("RETURN"))
	private void version$soundChange(final CallbackInfo ci) {
		// The newer release does not count the levels while something covers the beacon.
		if (!this.beamSegments.isEmpty() && this.version$isOn != this.levels > 0) {
			this.version$isOn = this.levels > 0;
			MoreSounds.play(this.worldObj, this.pos, this.version$isOn ? "block.beacon.activate" : MoreSounds.BEACON_DEACTIVATE);
		}
	}

	/** Neighbors that change let the beacon look around in between. */
	@Inject(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/tileentity/TileEntityBeacon;updateBeacon()V", shift = At.Shift.AFTER))
	private void version$hum(final CallbackInfo ci) {
		if (this.isComplete && this.levels > 0) {
			MoreSounds.play(this.worldObj, this.pos, "block.beacon.ambient");
		}
	}

	@Inject(method = "setField", at = @At("HEAD"))
	private void version$soundChoice(final int field, final int value, final CallbackInfo ci) {
		if (field == 1 && this.worldObj != null && !this.worldObj.isRemote && !this.beamSegments.isEmpty()) {
			MoreSounds.play(this.worldObj, this.pos, "block.beacon.power_select");
		}
	}
}
