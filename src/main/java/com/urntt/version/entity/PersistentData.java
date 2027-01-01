package com.urntt.version.entity;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/** What Forge keeps for a player with their game, even when they die. */
public final class PersistentData {
	private PersistentData() {
	}

	public static NBTTagCompound of(final EntityPlayerMP player) {
		NBTTagCompound data = player.getEntityData();
		if (!data.hasKey(EntityPlayerMP.PERSISTED_NBT_TAG)) {
			data.setTag(EntityPlayerMP.PERSISTED_NBT_TAG, new NBTTagCompound());
		}
		return data.getCompoundTag(EntityPlayerMP.PERSISTED_NBT_TAG);
	}
}
