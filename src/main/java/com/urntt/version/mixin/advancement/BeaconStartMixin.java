package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells who is near a beacon when it starts to work. 1.8.9 has achievements for some of its levels only. */
@Mixin(TileEntityBeacon.class)
public abstract class BeaconStartMixin extends TileEntity {
	@Shadow
	private int levels;
	@Unique
	private int version$levelsBefore;

	@Inject(method = "updateSegmentColors", at = @At("HEAD"))
	private void version$rememberLevels(final CallbackInfo info) {
		this.version$levelsBefore = this.levels;
	}

	@Inject(method = "updateSegmentColors", at = @At("RETURN"))
	private void version$noticeStart(final CallbackInfo info) {
		// A new beacon has -1 levels.
		if (!this.worldObj.isRemote && this.version$levelsBefore <= 0 && this.levels > 0) {
			AxisAlignedBB area = new AxisAlignedBB(this.pos.down(4), this.pos).expand(10.0, 5.0, 10.0);
			for (EntityPlayer player : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, area)) {
				Trigger.CONSTRUCT_BEACON.fire(player, this.levels);
			}
		}
	}
}
