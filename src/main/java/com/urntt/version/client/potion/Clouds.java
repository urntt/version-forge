package com.urntt.version.client.potion;

import com.urntt.version.feature.Features;
import com.urntt.version.network.CloudPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** {@link Features#LINGERING_POTIONS}: draws the clouds that the server tells about ({@code AreaEffectCloud.clientTick}). */
public final class Clouds {
	/** The server tells about each more often than this. */
	private static final int FORGET_TICKS = 60;
	private static final int WHITE = 0xFFFFFF;
	private static final int WAITING_PARTICLES = 2;
	private static final float WAITING_RADIUS = 0.2F;

	private final Map<Integer, Cloud> clouds = new HashMap<>();
	private final Random random = new Random();
	private World world;

	/** The server tells where a cloud is, and how large. */
	public void onTold(final CloudPayload told) {
		if (told.radius() <= 0.0F) {
			this.clouds.remove(told.id());
		} else {
			this.clouds.put(told.id(), new Cloud(told));
		}
	}

	/** Goes on for a tick in {@code world}, which is {@code null} without one. */
	public void tick(final World world) {
		if (world != this.world) {
			this.world = world;
			this.clouds.clear();
		}
		this.clouds.values().removeIf(cloud -> !cloud.tick());
	}

	public void reset() {
		this.clouds.clear();
	}

	/** A cloud since the server last told about it. */
	private final class Cloud {
		private final CloudPayload told;
		private float radius;
		private int age;

		private Cloud(final CloudPayload told) {
			this.told = told;
			this.radius = told.radius();
		}

		private boolean tick() {
			if (++this.age > FORGET_TICKS) {
				return false;
			}
			boolean isWaiting = this.told.isWaiting();
			if (isWaiting && Clouds.this.random.nextBoolean()) {
				return true;
			}
			int count = isWaiting ? WAITING_PARTICLES : MathHelper.ceiling_float_int((float) Math.PI * this.radius * this.radius);
			int color = PotionColors.shown(this.told.color());
			for (int i = 0; i < count; i++) {
				float angle = Clouds.this.random.nextFloat() * (float) Math.PI * 2.0F;
				float distance = MathHelper.sqrt_float(Clouds.this.random.nextFloat()) * (isWaiting ? WAITING_RADIUS : this.radius);
				PotionParticles.show(this.told.x() + MathHelper.cos(angle) * distance, this.told.y(), this.told.z() + MathHelper.sin(angle) * distance,
						isWaiting && Clouds.this.random.nextBoolean() ? WHITE : color, true);
			}
			this.radius = Math.max(this.radius + this.told.radiusPerTick(), 0.0F);
			return true;
		}
	}
}
