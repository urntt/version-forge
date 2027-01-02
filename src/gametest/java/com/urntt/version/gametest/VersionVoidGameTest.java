package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.world.WorldHeights;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** 1.7.10's fog and particles at the bottom of the world. The test world is superflat, which the client takes for another one here. */
final class VersionVoidGameTest implements ClientGameTest {
	private static final Logger LOGGER = LogManager.getLogger("version-gametest");
	private static final int END = 1;
	private static final float DISTANCE = 128.0F;
	private static final double PLACE = 0.5;
	/** Where a player of 1.8 blocks looked for the light, above the feet. */
	private static final double LIGHT = 1.188;
	private static final int CALLS = 1000;
	/** How many particles there should be in {@link #CALLS} times a thousand tries, by the chance of each height. */
	private static final double ABOVE_BEDROCK = 42.97;
	private static final double BELOW_BEDROCK = 175.78;
	private static final double PRECISION = 0.03;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		new Course(context).hover(PLACE, Course.GROUND + 3.0, PLACE, 0.0F);
		context.runOnClient(client -> {
			double feet = client.thePlayer.posY;
			double feetBefore = client.thePlayer.prevPosY;
			client.theWorld.getWorldInfo().setTerrainType(WorldType.DEFAULT);
			checkFog(client);
			checkParticles(client);
			client.theWorld.getWorldInfo().setTerrainType(WorldType.FLAT);
			client.thePlayer.setPosition(PLACE, feet, PLACE);
			client.thePlayer.prevPosY = feetBefore;
			client.effectRenderer.clearEffects(client.theWorld);
		});
		context.leaveWorld();
	}

	private static void choose(final Feature feature, final boolean isOlder) {
		Settings.chooseNow(feature, isOlder ? GameVersion.V1_7_10 : GameVersion.VANILLA);
	}

	// Void Fog

	private static void checkFog(final Minecraft client) {
		for (boolean isFar : new boolean[] {false, true}) {
			Settings.chooseNow(Features.DISTANCE_FOG, isFar ? GameVersion.V26_4_1 : GameVersion.VANILLA);
			choose(Features.VOID_FOG, false);
			expectFog(client, "in 1.8.9", client.thePlayer, 5.0, 0, DISTANCE);
			choose(Features.VOID_FOG, true);
			// (5 + 1.62 + 4) / 32, squared, of 100 blocks.
			expectFog(client, "near bedrock", client.thePlayer, 5.0, 0, 11.0142);
			expectFog(client, "near bedrock with some light", client.thePlayer, 5.0, 8, 69.2016);
			expectFog(client, "near bedrock in full light", client.thePlayer, 5.0, 15, DISTANCE);
			expectFog(client, "in bedrock", client.thePlayer, 1.0, 0, 5.0);
			expectFog(client, "below the world", client.thePlayer, -10.0, 0, 5.0);
			expectFog(client, "a little higher", client.thePlayer, 20.0, 0, 64.1001);
			expectFog(client, "above it", client.thePlayer, 27.0, 0, DISTANCE);
			// (5 + 4) / 32, as others are where their feet are.
			EntityPig pig = new EntityPig(client.theWorld);
			expectFog(client, "for a pig", pig, 5.0, 0, 7.9102);
		}
		Settings.chooseNow(Features.DISTANCE_FOG, GameVersion.VANILLA);
		stand(client.thePlayer, 20.0);
		Fog.expect("with a short view", Fog.of(client, Fog.WORLD, 32.0F), 24.0, 32.0);
		client.thePlayer.prevPosY = 5.0;
		client.thePlayer.posY = 7.0;
		light(client, 7.0 + LIGHT, 0);
		Fog.expect("between two ticks", Fog.of(client, Fog.WORLD, DISTANCE, 0.5F), 9.8895, 13.1860);

		WorldHeights.setBottoms(world -> -64);
		expectFog(client, "in a deeper world", client.thePlayer, 5.0, 0, DISTANCE);
		expectFog(client, "near the bottom of a deeper world", client.thePlayer, -59.0, 0, 11.0142);
		WorldHeights.setBottoms(world -> 0);

		client.thePlayer.capabilities.isCreativeMode = true;
		expectFog(client, "in creative mode", client.thePlayer, 5.0, 0, DISTANCE);
		client.thePlayer.capabilities.isCreativeMode = false;
		client.theWorld.getWorldInfo().setTerrainType(WorldType.FLAT);
		expectFog(client, "in a superflat world", client.thePlayer, 5.0, 0, DISTANCE);
		client.theWorld.getWorldInfo().setTerrainType(WorldType.DEFAULT);
		WorldProvider real = client.theWorld.provider;
		Scenery.enter(client.theWorld, END);
		stand(client.thePlayer, 5.0);
		Fog.expect("in the End", Fog.of(client, Fog.WORLD, DISTANCE), 6.4, 64.0);
		Scenery.setProvider(client.theWorld, real);
		expectFog(client, "near bedrock again", client.thePlayer, 5.0, 0, 11.0142);
	}

	/** @param end how far {@code viewer} should see */
	private static void expectFog(final Minecraft client, final String where, final Entity viewer, final double feet, final int light, final double end) {
		stand(viewer, feet);
		light(client, feet + (viewer == client.thePlayer ? LIGHT : viewer.height * 0.66), light);
		client.setRenderViewEntity(viewer);
		float[] fog = Fog.of(client, Fog.WORLD, DISTANCE);
		float[] sky = Fog.of(client, Fog.SKY, DISTANCE);
		client.setRenderViewEntity(client.thePlayer);
		LOGGER.info("The fog {} goes {}, that of the sky {}", where, Fog.describe(fog), Fog.describe(sky));
		if (end == DISTANCE && VersionRules.client(Features.DISTANCE_FOG) == GameVersion.V26_4_1) {
			Fog.expect(where, fog, 0.0, 1024.0);
		} else {
			Fog.expect(where, fog, end * 0.75, end);
		}
		Fog.expect("of the sky " + where, sky, 0.0, end);
	}

	private static void stand(final Entity viewer, final double feet) {
		viewer.setPosition(PLACE, feet, PLACE);
		viewer.prevPosY = feet;
	}

	private static void light(final Minecraft client, final double y, final int light) {
		client.theWorld.setLightFor(EnumSkyBlock.SKY, new BlockPos(PLACE, Math.max(y, 0.0), PLACE), light);
	}

	// Void Particles

	private static void checkParticles(final Minecraft client) {
		choose(Features.VOID_PARTICLES, false);
		expectParticles(client, "in 1.8.9", 5.0, 0.0, 0.0);
		choose(Features.VOID_PARTICLES, true);
		expectParticles(client, "near bedrock", 5.0, ABOVE_BEDROCK, BELOW_BEDROCK);
		expectParticles(client, "further up", 30.0, 0.0, 0.0);
		client.theWorld.getWorldInfo().setTerrainType(WorldType.FLAT);
		expectParticles(client, "in a superflat world", 5.0, 0.0, 0.0);
		client.theWorld.getWorldInfo().setTerrainType(WorldType.DEFAULT);
		WorldProvider real = client.theWorld.provider;
		Scenery.enter(client.theWorld, END);
		expectParticles(client, "in the End", 5.0, 0.0, 0.0);
		Scenery.setProvider(client.theWorld, real);
	}

	private static void expectParticles(final Minecraft client, final String where, final double feet, final double above, final double below) {
		stand(client.thePlayer, feet);
		List<Vec3> places = new ArrayList<>();
		IWorldAccess access = (IWorldAccess) Proxy.newProxyInstance(IWorldAccess.class.getClassLoader(), new Class<?>[] {IWorldAccess.class},
				(proxy, method, arguments) -> {
					if (method.getName().equals("equals")) {
						return proxy == arguments[0];
					}
					if (arguments.length > 0 && arguments[0].equals(EnumParticleTypes.SUSPENDED_DEPTH.getParticleID())) {
						places.add(new Vec3((Double) arguments[2], (Double) arguments[3], (Double) arguments[4]));
					}
					return null;
				});
		client.theWorld.addWorldAccess(access);
		for (int i = 0; i < CALLS; i++) {
			client.theWorld.doVoidFogParticles(0, (int) feet, 0);
		}
		client.theWorld.removeWorldAccess(access);
		long low = places.stream().filter(place -> place.yCoord < 0.0).count();
		long high = places.size() - low;
		LOGGER.info("In {} ticks {} there are {} void particles above bedrock, and {} below", CALLS, where, high, low);
		check(places.stream().allMatch(place -> place.yCoord < 7.0 && client.theWorld.isAirBlock(new BlockPos(place))),
				"the void's particles " + where + " should be in the lowest 7 blocks, and in none");
		check(Math.abs(high - above * CALLS) <= above * CALLS * PRECISION, "there should be about " + above + " particles " + where + " in a tick, but are "
				+ (double) high / CALLS);
		check(Math.abs(low - below * CALLS) <= below * CALLS * PRECISION, "there should be about " + below + " particles below the world " + where
				+ " in a tick, but are " + (double) low / CALLS);
	}
}
