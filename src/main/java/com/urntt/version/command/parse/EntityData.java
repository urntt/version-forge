package com.urntt.version.command.parse;

import com.urntt.version.mixin.command.EntityIdAccessor;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** What an entity saves. */
public final class EntityData {
	private EntityData() {
	}

	/** The data with what a player holds, which newer versions add. */
	public static NBTTagCompound of(final Entity entity) {
		NBTTagCompound data = new NBTTagCompound();
		entity.writeToNBT(data);
		if (entity instanceof EntityPlayer) {
			ItemStack held = ((EntityPlayer) entity).inventory.getCurrentItem();
			if (held != null) {
				data.setTag("SelectedItem", held.writeToNBT(new NBTTagCompound()));
			}
		}
		return data;
	}

	/** Gives an entity other data, but not another identity. */
	public static void change(final Entity entity, final NBTTagCompound data) {
		UUID id = entity.getUniqueID();
		entity.readFromNBT(data);
		((EntityIdAccessor) entity).version$setUniqueId(id);
	}
}
