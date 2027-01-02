package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: a beacon that is broken also turns off. */
@Mixin(TileEntity.class)
public abstract class RemovedBeaconSoundMixin {
	@Shadow
	protected World worldObj;
	@Shadow
	protected BlockPos pos;
	@Shadow
	protected boolean tileEntityInvalid;

	@Inject(method = "invalidate", at = @At("HEAD"))
	private void version$soundEnd(final CallbackInfo ci) {
		if ((Object) this instanceof TileEntityBeacon && !this.tileEntityInvalid && this.worldObj != null) {
			MoreSounds.play(this.worldObj, this.pos, MoreSounds.BEACON_DEACTIVATE);
		}
	}
}
