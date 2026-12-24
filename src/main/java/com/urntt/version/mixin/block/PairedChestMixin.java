package com.urntt.version.mixin.block;

import com.urntt.version.block.ChestPairs;
import com.urntt.version.block.PairedChest;
import com.urntt.version.feature.Features;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#CHEST_PAIRS}: keeps and saves which chest this one goes with. */
@Mixin(TileEntityChest.class)
public abstract class PairedChestMixin implements PairedChest {
	@Unique
	private static final String VERSION$PARTNER = "VersionPartner";
	@Unique
	private static final int VERSION$NUMBER = 99;

	@Shadow
	public boolean adjacentChestChecked;

	@Unique
	private int version$partner = ChestPairs.UNKNOWN;
	/** Whether what the chest found next to it is what 26.4.1 finds. */
	@Unique
	private boolean version$foundNewer;

	@Override
	public int version$partner() {
		return this.version$partner;
	}

	@Override
	public void version$setPartner(final int partner) {
		this.version$partner = partner;
	}

	@Inject(method = "readFromNBT", at = @At("RETURN"))
	private void version$read(final NBTTagCompound tag, final CallbackInfo info) {
		this.version$partner = tag.hasKey(VERSION$PARTNER, VERSION$NUMBER) ? tag.getByte(VERSION$PARTNER) : ChestPairs.UNKNOWN;
	}

	@Inject(method = "writeToNBT", at = @At("RETURN"))
	private void version$write(final NBTTagCompound tag, final CallbackInfo info) {
		if (this.version$partner != ChestPairs.UNKNOWN) {
			tag.setByte(VERSION$PARTNER, (byte) this.version$partner);
		}
	}

	@Inject(method = "checkForAdjacentChests", at = @At("HEAD"))
	private void version$lookAgain(final CallbackInfo info) {
		TileEntityChest self = (TileEntityChest) (Object) this;
		boolean isNewer = self.getWorld() != null && ChestPairs.isNewer(self.getWorld());
		if (isNewer != this.version$foundNewer) {
			this.version$foundNewer = isNewer;
			this.adjacentChestChecked = false;
		}
	}

	@Inject(method = "getAdjacentChest", at = @At("HEAD"), cancellable = true)
	private void version$findPartner(final EnumFacing side, final CallbackInfoReturnable<TileEntityChest> cir) {
		TileEntityChest self = (TileEntityChest) (Object) this;
		if (self.getWorld() != null && ChestPairs.isNewer(self.getWorld()) && ChestPairs.partner(self.getWorld(), self.getPos()) != side) {
			cir.setReturnValue(null);
		}
	}
}
