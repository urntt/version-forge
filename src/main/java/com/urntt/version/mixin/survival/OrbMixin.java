package com.urntt.version.mixin.survival;

import com.urntt.version.enchantment.Mending;
import com.urntt.version.feature.Features;
import com.urntt.version.survival.MergedOrb;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S11PacketSpawnExperienceOrb;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What an experience orb needs to be a {@link MergedOrb}. One that has been merged stays it when the feature changes. */
@Mixin(EntityXPOrb.class)
public abstract class OrbMixin implements MergedOrb {
	/** As in 26.4.1. */
	@Unique
	private static final String version$COUNT = "Count";
	/** How often an orb looks for others. */
	@Unique
	private static final int version$PERIOD = 20;

	@Unique
	private int version$orbs = 1;

	@Override
	public int version$count() {
		return this.version$orbs;
	}

	@Override
	public void version$setCount(final int count) {
		this.version$orbs = count;
	}

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void version$merge(final CallbackInfo info) {
		EntityXPOrb self = (EntityXPOrb) (Object) this;
		if (!self.worldObj.isRemote && self.ticksExisted % version$PERIOD == 1 && MergedOrb.applies()) {
			MergedOrb.takeInOthers(self);
		}
	}

	/** {@link Features#MENDING} takes its part first. */
	@Redirect(method = "onCollideWithPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExperience(I)V"))
	private void version$repairFirst(final EntityPlayer player, final int experience) {
		int left = Mending.repair(player, experience);
		if (left > 0) {
			player.addExperience(left);
		}
	}

	/** 1.8.9's clients take an orb out of the world when a player collects it, so they are told of what is left as of a new one. */
	@Redirect(method = "onCollideWithPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityXPOrb;setDead()V"))
	private void version$collectOne(final EntityXPOrb self) {
		if (--this.version$orbs <= 0) {
			self.setDead();
		} else {
			((WorldServer) self.worldObj).getEntityTracker().sendToAllTrackingEntity(self, new S11PacketSpawnExperienceOrb(self));
		}
	}

	@Inject(method = "writeEntityToNBT", at = @At("RETURN"))
	private void version$write(final NBTTagCompound nbt, final CallbackInfo info) {
		if (this.version$orbs > 1) {
			nbt.setInteger(version$COUNT, this.version$orbs);
		}
	}

	@Inject(method = "readEntityFromNBT", at = @At("RETURN"))
	private void version$read(final NBTTagCompound nbt, final CallbackInfo info) {
		this.version$orbs = Math.max(nbt.getInteger(version$COUNT), 1);
	}
}
