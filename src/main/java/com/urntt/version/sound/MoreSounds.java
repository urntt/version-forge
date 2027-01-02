package com.urntt.version.sound;

import com.urntt.version.VersionMod;
import com.urntt.version.feature.Features;
import com.urntt.version.network.SoundPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@link Features#MORE_SOUNDS}: what 26.4.1 plays where 1.8.9 is silent. A server tells every client with the mod in earshot, and
 * each player's settings decide whether they hear it. The names are those of the newer release, or with {@code minecraft:} those of
 * 1.8.9.
 */
public final class MoreSounds {
	public static final String BUCKET_FILL = "item.bucket.fill";
	public static final String BUCKET_EMPTY = "item.bucket.empty";
	public static final String LAVA = "_lava";
	public static final String BOTTLE_FILL = "item.bottle.fill";
	public static final String CROP_PLANT = "item.crop.plant";
	public static final String DYE_USE = "item.dye.use";
	public static final String BEACON_DEACTIVATE = "block.beacon.deactivate";
	public static final String LEAD_TIED = "item.lead.tied";
	public static final String LEAD_UNTIED = "item.lead.untied";
	/** How far sounds are heard that are not louder than usual. */
	private static final double RANGE = 16.0;
	/** Sounds for everyone come from this far away, whatever the distance of their cause. */
	private static final double GLOBAL_DISTANCE = 2.0;

	private MoreSounds() {
	}

	/** Plays the sound of something that a player's own client plays by itself in 26.4.1, without waiting for the server. */
	public static void playBy(final EntityPlayer user, final double x, final double y, final double z, final String name, final float volume,
			final float pitch) {
		if (!user.worldObj.isRemote) {
			tell(user.worldObj, user, new SoundPayload(name, x, y, z, volume, pitch));
		} else if (VersionMod.proxy.isOwnPlayer(user)) {
			VersionMod.proxy.playSound(name, x, y, z, volume, pitch);
		}
	}

	/** {@link #playBy(EntityPlayer, double, double, double, String, float, float)} in the middle of a block. */
	public static void playBy(final EntityPlayer user, final BlockPos pos, final String name) {
		playBy(user, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, 1.0F, 1.0F);
	}

	/** {@link #playBy(EntityPlayer, double, double, double, String, float, float)} where the player is. */
	public static void playBy(final EntityPlayer user, final String name) {
		playBy(user, user.posX, user.posY, user.posZ, name, 1.0F, 1.0F);
	}

	/**
	 * Plays a sound that 26.4.1's server tells everyone. A client only plays it by itself, as far as it notices what happens, if the
	 * server does not have the mod.
	 */
	public static void play(final World world, final double x, final double y, final double z, final String name, final float volume,
			final float pitch) {
		if (!world.isRemote) {
			tell(world, null, new SoundPayload(name, x, y, z, volume, pitch));
		} else if (!VersionMod.proxy.hasServerMod()) {
			VersionMod.proxy.playSound(name, x, y, z, volume, pitch);
		}
	}

	/** {@link #play(World, double, double, double, String, float, float)} in the middle of a block. */
	public static void play(final World world, final BlockPos pos, final String name) {
		play(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, 1.0F, 1.0F);
	}

	/** {@link #play(World, double, double, double, String, float, float)} where {@code entity} is, unless it is to be silent or has no such sound. */
	public static void play(final Entity entity, final String name, final float volume, final float pitch) {
		if (name != null && !entity.isSilent()) {
			play(entity.worldObj, entity.posX, entity.posY, entity.posZ, name, volume, pitch);
		}
	}

	public static void play(final Entity entity, final String name) {
		play(entity, name, 1.0F, 1.0F);
	}

	private static void tell(final World world, final EntityPlayer except, final SoundPayload sound) {
		for (EntityPlayer player : world.playerEntities) {
			if (player != except && player instanceof EntityPlayerMP && player.getDistanceSq(sound.x(), sound.y(), sound.z()) < RANGE * RANGE) {
				VersionNetworking.sendSound((EntityPlayerMP) player, sound);
			}
		}
	}

	/** Plays a sound that every player on the server hears, from the direction of {@code pos} ({@code LevelEventHandler.globalLevelEvent}). */
	public static void playToAll(final World world, final Vec3 pos, final String name) {
		for (EntityPlayerMP player : MinecraftServer.getServer().getConfigurationManager().getPlayerList()) {
			Vec3 eyes = new Vec3(player.posX, player.posY + player.getEyeHeight(), player.posZ);
			Vec3 cause = player.worldObj == world ? pos : new Vec3(player.posX, player.posY, player.posZ);
			Vec3 direction = cause.subtract(eyes).normalize();
			VersionNetworking.sendSound(player, new SoundPayload(name, eyes.xCoord + direction.xCoord * GLOBAL_DISTANCE,
					eyes.yCoord + direction.yCoord * GLOBAL_DISTANCE, eyes.zCoord + direction.zCoord * GLOBAL_DISTANCE, 1.0F, 1.0F));
		}
	}

	/** Plays what 1.8.9 plays for most blocks that a player places, for one that 1.8.9 places silently. */
	public static void playPlacing(final EntityPlayer user, final BlockPos pos, final Block block) {
		playPlacing(user, pos, "minecraft:" + block.stepSound.getPlaceSound(), block.stepSound.getVolume(), block.stepSound.getFrequency());
	}

	/** Plants and lily pads have a sound for it. */
	public static void playPlacing(final EntityPlayer user, final BlockPos pos, final String name) {
		playPlacing(user, pos, name, 1.0F, 1.0F);
	}

	private static void playPlacing(final EntityPlayer user, final BlockPos pos, final String name, final float volume, final float pitch) {
		playBy(user, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, (volume + 1.0F) / 2.0F, pitch * 0.8F);
	}

	/** {@link #playPlacing(EntityPlayer, BlockPos, Block)} for a block that the client does not place by itself. */
	public static void playPlacingToAll(final World world, final BlockPos pos, final Block block) {
		play(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "minecraft:" + block.stepSound.getPlaceSound(),
				(block.stepSound.getVolume() + 1.0F) / 2.0F, block.stepSound.getFrequency() * 0.8F);
	}

	/** What a painting, an item frame, or a knot of leads sounds like when it appears or comes off, or {@code null} for those of other mods. */
	public static String hanging(final EntityHanging hanging, final boolean isNew) {
		if (hanging instanceof EntityItemFrame) {
			return isNew ? "entity.item_frame.place" : "entity.item_frame.break";
		}
		if (hanging instanceof EntityPainting) {
			return isNew ? "entity.painting.place" : "entity.painting.break";
		}
		return hanging instanceof EntityLeashKnot ? isNew ? LEAD_TIED : LEAD_UNTIED : null;
	}

	/** What {@code bucket} sounds like when its content is poured into the world, or {@code null} if it evaporates. */
	public static String emptying(final Item bucket, final World world) {
		if (bucket == Items.lava_bucket) {
			return BUCKET_EMPTY + LAVA;
		}
		return bucket == Items.water_bucket && world.provider.doesWaterVaporize() ? null : BUCKET_EMPTY;
	}
}
