package com.urntt.version.advancement;

import com.urntt.version.effect.NewerEffect;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

/** Where a player began to fall, to float, and to use the Nether as a shortcut. */
final class Journeys {
	private static final String NETHER_ENTRANCE = "version:entered_nether_pos";
	private static final int OVERWORLD = 0;
	private static final int NETHER = -1;

	private Vec3 fallStart;
	private Vec3 floatStart;
	private int floatTime;

	/** Is told once per tick. */
	void follow(final EntityPlayerMP player) {
		if (player.fallDistance > 0.0F) {
			if (this.fallStart == null) {
				this.fallStart = player.getPositionVector();
			}
		} else if (this.fallStart != null) {
			Vec3 start = this.fallStart;
			this.fallStart = null;
			if (player.getHealth() > 0.0F) {
				Trigger.FALL_FROM_HEIGHT.fire(player, new Travel(start, 0));
			}
		}
		if (!NewerEffect.LEVITATION.isActive(player)) {
			this.floatStart = null;
		} else if (this.floatStart == null) {
			this.floatStart = player.getPositionVector();
			this.floatTime = 0;
		} else {
			Trigger.LEVITATION.fire(player, new Travel(this.floatStart, ++this.floatTime));
		}
	}

	/** Remembers where the player enters the Nether. {@code entrance} is the last place in the other world. */
	static void leave(final EntityPlayerMP player, final int to, final Vec3 entrance) {
		NBTTagCompound data = persistent(player);
		if (to == NETHER && player.dimension == OVERWORLD) {
			NBTTagCompound place = new NBTTagCompound();
			place.setDouble("x", entrance.xCoord);
			place.setDouble("y", entrance.yCoord);
			place.setDouble("z", entrance.zCoord);
			data.setTag(NETHER_ENTRANCE, place);
		}
	}

	static void arrive(final EntityPlayerMP player, final int from, final int to) {
		Trigger.CHANGED_DIMENSION.fire(player, new DimensionChange(from, to));
		NBTTagCompound data = persistent(player);
		if (from == NETHER && to == OVERWORLD && data.hasKey(NETHER_ENTRANCE)) {
			NBTTagCompound place = data.getCompoundTag(NETHER_ENTRANCE);
			Trigger.NETHER_TRAVEL.fire(player, new Travel(new Vec3(place.getDouble("x"), place.getDouble("y"), place.getDouble("z")), 0));
		}
		if (to != NETHER) {
			data.removeTag(NETHER_ENTRANCE);
		}
	}

	/** What Forge keeps for a player, even when they die. */
	private static NBTTagCompound persistent(final EntityPlayerMP player) {
		NBTTagCompound data = player.getEntityData();
		if (!data.hasKey(EntityPlayerMP.PERSISTED_NBT_TAG)) {
			data.setTag(EntityPlayerMP.PERSISTED_NBT_TAG, new NBTTagCompound());
		}
		return data.getCompoundTag(EntityPlayerMP.PERSISTED_NBT_TAG);
	}
}
