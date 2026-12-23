package com.urntt.version.gametest;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IWorldAccess;

/** Records the sounds a world plays for everyone, which work without a sound device. */
final class SoundListener implements IWorldAccess {
	private final List<Integer> heard;

	SoundListener(final List<Integer> heard) {
		this.heard = heard;
	}

	@Override
	public void broadcastSound(final int soundId, final BlockPos pos, final int data) {
		this.heard.add(soundId);
	}

	@Override
	public void markBlockForUpdate(final BlockPos pos) {
	}

	@Override
	public void notifyLightSet(final BlockPos pos) {
	}

	@Override
	public void markBlockRangeForRenderUpdate(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
	}

	@Override
	public void playSound(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
	}

	@Override
	public void playSoundToNearExcept(final EntityPlayer except, final String name, final double x, final double y, final double z,
			final float volume, final float pitch) {
	}

	@Override
	public void spawnParticle(final int id, final boolean ignoreRange, final double x, final double y, final double z,
			final double xOffset, final double yOffset, final double zOffset, final int... parameters) {
	}

	@Override
	public void onEntityAdded(final Entity entity) {
	}

	@Override
	public void onEntityRemoved(final Entity entity) {
	}

	@Override
	public void playRecord(final String name, final BlockPos pos) {
	}

	@Override
	public void playAuxSFX(final EntityPlayer player, final int soundId, final BlockPos pos, final int data) {
	}

	@Override
	public void sendBlockBreakProgress(final int breaker, final BlockPos pos, final int progress) {
	}
}
