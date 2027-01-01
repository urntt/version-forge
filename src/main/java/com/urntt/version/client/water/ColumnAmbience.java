package com.urntt.version.client.water;

import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.feature.Features;
import com.urntt.version.water.BubbleColumns;
import com.urntt.version.water.BubbleColumns.Flow;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * What {@link Features#BUBBLE_COLUMNS} look and sound like: their bubbles ({@code BubbleColumnBlock.animateTick}), and what
 * the player hears who gets into one ({@code BubbleColumnAmbientSoundHandler}).
 */
public final class ColumnAmbience {
	/** In each tick, the newer game looks at as many blocks near the player, and at as many within twice the distance. */
	private static final int BLOCKS = 667;
	private static final int NEAR = 16;
	/** Bubbles that are further away than this are not shown. */
	private static final double FARTHEST_SQ = 1024.0;
	private static final double SPEED = 0.04;
	private static final int SOUNDS = 200;
	/** How much lower than the player is a column that they hear when they get into it. */
	private static final double LESS_HEIGHT = 0.4F;

	private static final int ALL_PARTICLES = 0;
	private static final int DECREASED_PARTICLES = 1;
	private static final int MINIMAL_PARTICLES = 2;

	private final Random random = new Random();
	private EntityPlayer player;
	private boolean wasInside;

	/** Called in each tick of the world. */
	public void tick(final Minecraft minecraft) {
		if (!BubbleColumns.isNewer(minecraft.theWorld)) {
			this.player = null;
			return;
		}
		this.listen(minecraft.thePlayer);
		Entity viewer = minecraft.getRenderViewEntity();
		if (viewer == null) {
			return;
		}
		BlockPos middle = new BlockPos(viewer);
		for (int i = 0; i < BLOCKS; i++) {
			this.show(minecraft, this.near(middle, NEAR));
			this.show(minecraft, this.near(middle, 2 * NEAR));
		}
	}

	private BlockPos near(final BlockPos middle, final int distance) {
		return middle.add(this.random.nextInt(distance) - this.random.nextInt(distance), this.random.nextInt(distance) - this.random.nextInt(distance),
				this.random.nextInt(distance) - this.random.nextInt(distance));
	}

	private void show(final Minecraft minecraft, final BlockPos pos) {
		World world = minecraft.theWorld;
		Flow flow = BubbleColumns.at(world, pos);
		if (flow == null) {
			return;
		}
		double x = pos.getX();
		double y = pos.getY();
		double z = pos.getZ();
		if (flow == Flow.DOWN) {
			this.show(minecraft, ColumnParticle.sinking(world, x + 0.5, y + 0.8, z));
		} else {
			this.show(minecraft, ColumnParticle.rising(world, x + 0.5, y, z + 0.5, SPEED));
			this.show(minecraft, ColumnParticle.rising(world, x + this.random.nextFloat(), y + this.random.nextFloat(), z + this.random.nextFloat(), SPEED));
		}
		if (this.random.nextInt(SOUNDS) == 0) {
			NewerSounds.play(flow == Flow.DOWN ? NewerSounds.WHIRLPOOL : NewerSounds.BUBBLES, x, y, z, 0.2F + this.random.nextFloat() * 0.2F,
					0.9F + this.random.nextFloat() * 0.15F);
		}
	}

	private void show(final Minecraft minecraft, final ColumnParticle bubble) {
		if (isShown(minecraft.theWorld, bubble.posX, bubble.posY, bubble.posZ)) {
			minecraft.effectRenderer.addEffect(bubble);
		}
	}

	/** Whether a bubble there is shown, by the distance and by how many particles the player wants ({@code ClientLevel.doAddParticle}). */
	static boolean isShown(final World world, final double x, final double y, final double z) {
		Minecraft minecraft = Minecraft.getMinecraft();
		Entity viewer = minecraft.getRenderViewEntity();
		if (viewer == null || viewer.getDistanceSq(x, y - viewer.getEyeHeight(), z) > FARTHEST_SQ) {
			return false;
		}
		int particles = minecraft.gameSettings.particleSetting;
		if (particles == MINIMAL_PARTICLES && world.rand.nextInt(10) == 0) {
			particles = DECREASED_PARTICLES;
		}
		return particles == ALL_PARTICLES || particles == DECREASED_PARTICLES && world.rand.nextInt(3) != 0;
	}

	/** Plays a sound when the player gets into a column, but not if they come to the world in one. */
	private void listen(final EntityPlayer current) {
		Flow flow = around(current);
		if (flow != null && !this.wasInside && this.player == current && !current.isSpectator()) {
			NewerSounds.play(flow == Flow.DOWN ? NewerSounds.INSIDE_WHIRLPOOL : NewerSounds.INSIDE_BUBBLES, current.posX, current.posY, current.posZ, 1.0F, 1.0F);
		}
		this.player = current;
		this.wasInside = flow != null;
	}

	/** The column that {@code player} is in, or {@code null}. */
	private static Flow around(final EntityPlayer player) {
		AxisAlignedBB box = player.getEntityBoundingBox();
		int top = MathHelper.floor_double(box.maxY - LESS_HEIGHT);
		for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(box.minX, box.minY + LESS_HEIGHT, box.minZ), new BlockPos(box.maxX, top, box.maxZ))) {
			Flow flow = BubbleColumns.at(player.worldObj, pos);
			if (flow != null) {
				return flow;
			}
		}
		return null;
	}
}
