package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.urntt.version.effect.ShownEffects;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.CloudPayload;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionCloud;
import com.urntt.version.potion.PotionItems;
import io.netty.util.AttributeKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockSourceImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPotion;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** The colors and glint of potions, lingering potions, and tipped arrows. */
final class VersionPotionsGameTest implements ClientGameTest {
	/** What the data watcher calls the color of an entity's particles. */
	private static final int MIXED_COLOR = 7;
	private static final int SPLASH = 16384;
	private static final int SPEED = 8194;
	private static final int SPLASH_SPEED = 16386;
	private static final int SPLASH_HARM = 16396;
	private static final int LONGEST_CLOUD = 700;
	/** Where things happen, away from the player. */
	private static final double X = 12.5;
	private static final double Z = 0.5;
	private static final int COUNTED_TICKS = 10;
	private static final int DRYING_TICKS = 600;
	/** How far particles move by themselves. */
	/** How far a particle moves at most in a tick. */
	private static final double DRIFT = 0.18;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		checkLooks(context);
		checkSeveralEffects(context);
		checkLingeringItems(context);
		checkClouds(context);
		checkCloudOnClients(context);
		checkTippedItems(context);
		checkTippedArrows(context);
		checkTippedArrowOnClient(context);
		context.leaveWorld();
	}

	private static ItemStack potion(final int number) {
		return new ItemStack(Items.potionitem, 1, number);
	}

	private static ItemStack lingering(final int number) {
		return PotionItems.lingering(potion(number));
	}

	private static ItemStack tipped(final int number) {
		return PotionItems.tipped(potion(number), 1);
	}

	private static String color(final int color) {
		return String.format(Locale.ROOT, "%06X", color);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		compare(context, Features.POTION_COLORS, "the colors of water and of potions of swiftness, slowness, and poison",
				unused -> context.computeOnClient(client -> color(Items.potionitem.getColorFromDamage(0)) + " "
						+ color(Items.potionitem.getColorFromDamage(SPEED)) + " " + color(Items.potionitem.getColorFromItemStack(potion(8202), 0)) + " "
						+ color(Items.potionitem.getColorFromItemStack(potion(8196), 0))),
				"385DC6 7CAFC6 5A6C81 4E9331", "385DC6 33EBFF 8BAFE0 87A363");
		// Half of each effect, and two parts of the stronger one.
		compare(context, Features.POTION_COLORS, "the particles of a player with speed, with speed and strength, and with speed II and strength",
				VersionPotionsGameTest::effectParticles, "7CAFC6, 876974, 83808F", "33EBFF, 99D97F, 77DFAA");
		compare(context, Features.POTION_COLORS, "those of an enchanted golden apple, of what is left of it later, and of both potions of the turtle master",
				VersionPotionsGameTest::knownMixtures, "B45F8E, 8B655D, 755B62, 735C64", "B65F9D, 916587, 8D82E6, 8D85E6");
		compare(context, Features.POTION_GLINT, "whether water, a potion of swiftness, and an enchanted one glint",
				unused -> context.computeOnClient(client -> {
					ItemStack enchanted = potion(SPEED);
					enchanted.addEnchantment(Enchantment.unbreaking, 1);
					return potion(0).hasEffect() + " " + potion(SPEED).hasEffect() + " " + enchanted.hasEffect();
				}), "false true true", "false false true");
	}

	/** The particles of the player and of a cow, what the server tells about the cow, and what the client does without it. */
	private static void checkSeveralEffects(final ClientGameTestContext context) {
		compare(context, Features.EFFECT_PARTICLES, "the particles of a player with speed and strength, and with a hidden jump boost",
				test -> {
					context.runOnServer(server -> {
						addEffects(player(server), Potion.moveSpeed, Potion.damageBoost);
						player(server).addPotionEffect(new PotionEffect(Potion.jump.id, 6000, 0, false, false));
					});
					waitForAnswer(context, 3);
					String seen = context.computeOnClient(client -> manyParticles(client, client.thePlayer));
					context.runOnServer(server -> player(server).clearActivePotions());
					return seen;
				}, "876974, 500", "7CAFC6 932423, 250");
		EntityCow cow = context.computeOnServer(server -> {
			EntityCow added = new EntityCow(world(server));
			added.setNoAI(true);
			added.setPosition(X + 3.0, GROUND, Z);
			world(server).spawnEntityInWorld(added);
			return added;
		});
		int id = cow.getEntityId();
		context.waitFor("the cow", client -> client.theWorld.getEntityByID(id) != null);
		compare(context, Features.EFFECT_PARTICLES, "those of a cow with one effect, with two, and with three", test -> cowParticles(test, cow, true),
				"7CAFC6, 500; 876974, 500; 659B67, 500", "7CAFC6, 250; 7CAFC6 932423, 250; 22FF4C 7CAFC6 932423, 250");
		// Two effects can be recognized by their mixed color, three cannot.
		compare(context, Features.EFFECT_PARTICLES, "the same without the server's help", test -> cowParticles(test, cow, false),
				"7CAFC6, 500; 876974, 500; 659B67, 500", "7CAFC6, 250; 7CAFC6 932423, 250; 659B67, 250");
		// Whoever comes later gets to know it, too.
		context.runOnServer(server -> {
			addEffects(cow, Potion.moveSpeed, Potion.damageBoost, Potion.jump);
			world(server).getEntityTracker().untrackEntity(cow);
		});
		context.waitFor("the cow gone", client -> client.theWorld.getEntityByID(id) == null);
		context.runOnServer(server -> world(server).getEntityTracker().trackEntity(cow));
		context.waitFor("the cow again", client -> client.theWorld.getEntityByID(id) != null);
		waitForAnswer(context, 3);
		check(context.computeOnClient(client -> ((ShownEffects) client.theWorld.getEntityByID(id)).version$shownEffects().length) == 3,
				"a client that gets to know a cow should hear of its effects");
		context.runOnServer(server -> world(server).removeEntity(cow));
		clearParticles(context);
	}

	private static void addEffects(final EntityLivingBase entity, final Potion... effects) {
		entity.clearActivePotions();
		for (Potion effect : effects) {
			entity.addPotionEffect(new PotionEffect(effect.id, 6000));
		}
	}

	private static String cowParticles(final ClientGameTestContext context, final EntityCow cow, final boolean isTold) {
		List<String> all = new ArrayList<>();
		for (Potion[] effects : new Potion[][] {{Potion.moveSpeed}, {Potion.moveSpeed, Potion.damageBoost},
				{Potion.moveSpeed, Potion.damageBoost, Potion.jump}}) {
			context.runOnServer(server -> addEffects(cow, effects));
			waitForAnswer(context, 3);
			all.add(context.computeOnClient(client -> {
				EntityLivingBase seen = (EntityLivingBase) client.theWorld.getEntityByID(cow.getEntityId());
				if (!isTold) {
					((ShownEffects) seen).version$setShownEffects(ShownEffects.NONE);
				}
				return manyParticles(client, seen);
			}));
		}
		context.runOnServer(server -> cow.clearActivePotions());
		waitForAnswer(context, 3);
		return String.join("; ", all);
	}

	/** The colors of the particles of 1000 ticks, and about how many there are. */
	private static String manyParticles(final Minecraft client, final EntityLivingBase entity) {
		client.effectRenderer.clearEffects(client.theWorld);
		for (int tick = 0; tick < 1000; tick++) {
			GameRuleValues.call(entity, EntityLivingBase.class, "updatePotionEffects");
		}
		List<EntityFX> particles = spells(client);
		client.effectRenderer.clearEffects(client.theWorld);
		// More than five standard deviations are left of each number.
		return colors(particles) + ", " + Math.round(particles.size() / 250.0) * 250;
	}

	private static String effectParticles(final ClientGameTestContext context) {
		List<String> colors = new ArrayList<>();
		int[][] all = {{0, -1}, {0, 0}, {1, 0}};
		for (int[] levels : all) {
			int before = context.computeOnClient(VersionPotionsGameTest::mixedColor);
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				player.clearActivePotions();
				player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 6000, levels[0]));
				if (levels[1] >= 0) {
					player.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 6000, levels[1]));
				}
			});
			// The server mixes the color when the player's own packets make it update the player.
			context.waitFor("the mixed color", client -> mixedColor(client) != before && mixedColor(client) != 0);
			clearParticles(context);
			colors.add(waitForSpells(context));
		}
		context.runOnServer(server -> player(server).clearActivePotions());
		waitForAnswer(context, 3);
		clearParticles(context);
		return String.join(", ", colors);
	}

	/** The colors of the particles when a server tells the color that 1.8.9 mixes from more than two effects or from strong ones. */
	private static String knownMixtures(final ClientGameTestContext context) {
		PotionEffect resistance = new PotionEffect(Potion.resistance.id, 6000);
		PotionEffect fireResistance = new PotionEffect(Potion.fireResistance.id, 6000);
		PotionEffect absorption = new PotionEffect(Potion.absorption.id, 6000);
		PotionEffect[][] mixtures = {{new PotionEffect(Potion.regeneration.id, 600, 4), resistance, fireResistance, absorption},
				{resistance, fireResistance, absorption},
				{new PotionEffect(Potion.moveSlowdown.id, 400, 3), new PotionEffect(Potion.resistance.id, 400, 2)},
				{new PotionEffect(Potion.moveSlowdown.id, 400, 5), new PotionEffect(Potion.resistance.id, 400, 3)}};
		return context.computeOnClient(client -> {
			List<String> colors = new ArrayList<>();
			for (PotionEffect[] mixture : mixtures) {
				client.thePlayer.getDataWatcher().updateObject(MIXED_COLOR, PotionHelper.calcPotionLiquidColor(Arrays.asList(mixture)));
				colors.add(manyParticles(client, client.thePlayer).split(",")[0]);
			}
			client.thePlayer.getDataWatcher().updateObject(MIXED_COLOR, 0);
			return String.join(", ", colors);
		});
	}

	/** The color of the player's particles as the server tells it. */
	private static int mixedColor(final Minecraft client) {
		return client.thePlayer.getDataWatcher().getWatchableObjectInt(MIXED_COLOR);
	}

	private static String waitForSpells(final ClientGameTestContext context) {
		context.waitFor("particles", client -> !spells(client).isEmpty());
		return context.computeOnClient(client -> colors(spells(client)));
	}

	private static String colors(final List<EntityFX> particles) {
		return particles.stream().map(particle -> color(Math.round(particle.getRedColorF() * 255.0F) << 16
				| Math.round(particle.getGreenColorF() * 255.0F) << 8 | Math.round(particle.getBlueColorF() * 255.0F)))
				.collect(Collectors.toCollection(TreeSet::new)).stream().collect(Collectors.joining(" "));
	}

	private static List<EntityFX> spells(final Minecraft client) {
		List<EntityFX> found = new ArrayList<>();
		for (List<?>[] layer : (List<?>[][]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers")) {
			for (List<?> particles : layer) {
				particles.stream().filter(EntitySpellParticleFX.class::isInstance).map(EntityFX.class::cast).forEach(found::add);
			}
		}
		return found;
	}

	private static void clearParticles(final ClientGameTestContext context) {
		context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
	}

	private static String describe(final Minecraft client, final ItemStack stack) {
		return String.join(" / ", stack.getTooltip(client.thePlayer, false)).replaceAll("§.", "");
	}

	/** Which picture the item has, by the first of its layers. */
	private static String picture(final Minecraft client, final ItemStack stack) {
		return client.getRenderItem().getItemModelMesher().getItemModel(stack).getParticleTexture().getIconName();
	}

	private static void checkLingeringItems(final ClientGameTestContext context) {
		compare(context, Features.LINGERING_POTIONS, "a marked splash potion of swiftness is called",
				unused -> context.computeOnClient(client -> describe(client, lingering(SPLASH_SPEED))),
				"Splash Potion of Swiftness / Speed (2:15) /  / When Applied: / +20% Speed",
				"Lingering Potion of Swiftness / Speed (0:45) /  / When Applied: / +20% Speed");
		compare(context, Features.LINGERING_POTIONS, "the pictures of a marked and an ordinary splash potion", unused -> context.computeOnClient(
				client -> picture(client, lingering(SPLASH_SPEED)) + " " + picture(client, potion(SPLASH_SPEED))),
				"minecraft:items/potion_overlay minecraft:items/potion_overlay", "version:item/potion_overlay minecraft:items/potion_overlay");
		compare(context, Features.LINGERING_POTIONS, "whether each splash potion of the creative inventory also lingers", unused ->
				context.computeOnClient(client -> {
					List<ItemStack> potions = new ArrayList<>();
					CreativeTabs.tabBrewing.displayAllReleventItems(potions);
					potions.removeIf(stack -> stack.getItem() != Items.potionitem || !ItemPotion.isSplash(stack.getMetadata()));
					long lingering = potions.stream().filter(PotionItems::isLingering).count();
					return lingering == 0 ? "none" : lingering * 2 == potions.size() ? "each" : lingering + " of " + potions.size();
				}), "none", "each");
	}

	private static void checkClouds(final ClientGameTestContext context) {
		compare(context, Features.LINGERING_POTIONS, "what a thrown potion of swiftness leaves", unused -> context.computeOnServer(server ->
				thrown(world(server), SPLASH_SPEED)), "potion.moveSpeed, no cloud",
				"nothing, a cloud of 3.00 in 7CAFC6 of the thrower");
		compare(context, Features.LINGERING_POTIONS, "what a thrown bottle without an effect leaves",
				unused -> context.computeOnServer(server -> thrown(world(server), SPLASH)), "nothing, no cloud", "nothing, no cloud");
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.V26_4_1);
		expect(context, "a cloud ends after", "509 ticks", server -> {
			PotionCloud cloud = cloud(server, SPLASH_SPEED);
			int ticks = 0;
			while (!cloud.isDead && ticks < LONGEST_CLOUD) {
				tick(cloud);
				ticks++;
			}
			return ticks + " ticks";
		});
		expect(context, "a cloud reaches a cow, one outside, and an armor stand after", "10 with 900 left and a radius of 2.49, no, no, again after 30",
				server -> {
					PotionCloud cloud = cloud(server, SPLASH_SPEED);
					EntityCow near = cow(server, 1.0);
					// The cloud's box touches it.
					EntityCow outside = cow(server, 3.4);
					EntityArmorStand stand = new EntityArmorStand(server);
					stand.setPosition(X, GROUND, Z + 1.0);
					server.spawnEntityInWorld(stand);
					String result = until(cloud, () -> near.isPotionActive(Potion.moveSpeed)) + " with " + duration(near) + " left and a radius of "
							+ radius(cloud) + (outside.isPotionActive(Potion.moveSpeed) ? ", yes" : ", no")
							+ (stand.isPotionActive(Potion.moveSpeed) ? ", yes" : ", no");
					near.clearActivePotions();
					result += ", again after " + until(cloud, () -> near.isPotionActive(Potion.moveSpeed));
					remove(server, cloud, near, outside, stand);
					return result;
				});
		expect(context, "a cloud of harming takes from a cow", "3.0 at 10", server -> {
			PotionCloud cloud = cloud(server, SPLASH_HARM);
			EntityCow cow = cow(server, 0.0);
			int first = until(cloud, () -> cow.getHealth() < cow.getMaxHealth());
			String result = cow.getMaxHealth() - cow.getHealth() + " at " + first;
			remove(server, cloud, cow);
			return result;
		});
		expect(context, "a saved cloud goes on after 17 ticks with", "17 ticks, a radius of 2.96, and 900 of Speed", server -> {
			PotionCloud cloud = cloud(server, SPLASH_SPEED);
			while (cloud.ticksExisted < 17) {
				tick(cloud);
			}
			NBTTagCompound saved = new NBTTagCompound();
			check(cloud.writeToNBTOptional(saved), "a cloud should be saved");
			Entity loaded = EntityList.createEntityFromNBT(saved, server);
			loaded.setEntityId(cloud.getEntityId() + 1_000_000);
			remove(server, cloud);
			server.spawnEntityInWorld(loaded);
			String result = loaded.ticksExisted + " ticks, a radius of " + radius((PotionCloud) loaded);
			EntityCow cow = cow(server, 0.0);
			until((PotionCloud) loaded, () -> cow.isPotionActive(Potion.moveSpeed));
			return result + ", and " + duration(cow) + " of Speed";
		});
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.VANILLA);
		waitForAnswer(context, 3);
		boolean isLeft = context.computeOnServer(server -> world(server).loadedEntityList.stream().anyMatch(PotionCloud.class::isInstance));
		check(!isLeft, "clouds should disappear with 1.8.9's potions");
		clearEntities(context);
	}

	private static void expect(final ClientGameTestContext context, final String what, final String expected,
			final Function<WorldServer, String> measure) {
		String measured = context.computeOnServer(server -> measure.apply(world(server)));
		LOGGER.info("In 26.4.1, {}: {}", what, measured);
		check(measured.equals(expected), what + " should be: " + expected + ", was: " + measured);
	}

	private static String thrown(final WorldServer world, final int number) {
		EntityPlayerMP player = player(MinecraftServer.getServer());
		EntityCow cow = cow(world, 0.0);
		EntityPotion bottle = new EntityPotion(world, player, lingering(number));
		bottle.setPosition(X, GROUND + 0.4, Z);
		bottle.motionX = 0.0;
		bottle.motionY = -1.0;
		bottle.motionZ = 0.0;
		world.spawnEntityInWorld(bottle);
		for (int i = 0; i < 5 && !bottle.isDead; i++) {
			world.updateEntityWithOptionalForce(bottle, true);
		}
		check(bottle.isDead, "the bottle should break");
		List<PotionCloud> clouds = world.loadedEntityList.stream().filter(PotionCloud.class::isInstance).map(PotionCloud.class::cast)
				.collect(Collectors.toList());
		String result = cow.getActivePotionEffects().stream().map(PotionEffect::getEffectName)
				.findFirst().orElse("nothing") + ", ";
		if (clouds.isEmpty()) {
			result += "no cloud";
		} else {
			PotionCloud cloud = clouds.get(0);
			result += "a cloud of " + radius(cloud) + " in " + color((int) Internals.get(cloud, PotionCloud.class, "color"))
					+ (player.getUniqueID().equals(Internals.get(cloud, PotionCloud.class, "ownerId")) ? " of the thrower" : "");
		}
		clouds.forEach(cloud -> remove(world, cloud));
		remove(world, cow);
		return result;
	}

	private static PotionCloud cloud(final WorldServer world, final int number) {
		PotionCloud cloud = PotionCloud.ofPotion(world, X, GROUND, Z, null, PotionItems.effects(lingering(number)));
		world.spawnEntityInWorld(cloud);
		return cloud;
	}

	private static String radius(final PotionCloud cloud) {
		return String.format(Locale.ROOT, "%.2f", (float) Internals.get(cloud, PotionCloud.class, "radius"));
	}

	private static EntityCow cow(final WorldServer world, final double distance) {
		EntityCow cow = new EntityCow(world);
		cow.setPosition(X + distance, GROUND, Z);
		world.spawnEntityInWorld(cow);
		return cow;
	}

	private static int duration(final EntityCow cow) {
		PotionEffect effect = cow.getActivePotionEffect(Potion.moveSpeed);
		return effect == null ? 0 : effect.getDuration();
	}

	private static void tick(final PotionCloud cloud) {
		cloud.worldObj.updateEntityWithOptionalForce(cloud, true);
	}

	/** Lets time pass for {@code cloud} until {@code happened}. Answers with its age then. */
	private static int until(final PotionCloud cloud, final BooleanSupplier happened) {
		while (!happened.getAsBoolean() && !cloud.isDead && cloud.ticksExisted < LONGEST_CLOUD) {
			tick(cloud);
		}
		return happened.getAsBoolean() ? cloud.ticksExisted : -1;
	}

	private static void remove(final WorldServer world, final Entity... entities) {
		for (Entity entity : entities) {
			entity.setDead();
			world.removePlayerEntityDangerously(entity);
		}
	}

	private static void clearEntities(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			WorldServer world = world(server);
			new ArrayList<>(world.loadedEntityList).stream().filter(entity -> !(entity instanceof EntityPlayerMP)).forEach(entity -> remove(world, entity));
		});
		waitForAnswer(context, 3);
	}

	private static void checkCloudOnClients(final ClientGameTestContext context) {
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.V26_4_1);
		clearParticles(context);
		for (GameVersion colors : Features.POTION_COLORS.versions()) {
			Settings.choose(context, Features.POTION_COLORS, colors);
			boolean isNewer = colors == GameVersion.V26_4_1;
			int id = context.computeOnServer(server -> cloud(world(server), SPLASH_SPEED).getEntityId());
			context.waitFor("the cloud to spread", client -> spells(client).size() > COUNTED_TICKS * 4);
			context.runOnClient(client -> {
				List<EntityFX> particles = spells(client);
				double farthest = particles.stream().mapToDouble(VersionPotionsGameTest::distance).max().orElse(0.0);
				LOGGER.info("In {}, a cloud has {} particles in {}, as far as {}", colors.id(), particles.size(), colors(particles), farthest);
				check(colors(particles).matches((isNewer ? "33EBFF" : "7CAFC6") + "( FFFFFF)?"), "the cloud should have the potion's color, not "
						+ colors(particles));
				check(farthest > 2.0 && reach(particles) <= 3.001, "the cloud should reach 3 blocks, not " + farthest);
				check(client.theWorld.loadedEntityList.stream().noneMatch(entity -> entity.getEntityId() == id), "the client should not know the entity");
			});
			clearParticles(context);
			context.waitTicks(COUNTED_TICKS);
			int count = context.computeOnClient(client -> spells(client).size());
			LOGGER.info("A cloud gives off {} particles in {} ticks", count, COUNTED_TICKS);
			check(count > COUNTED_TICKS * 23 && count <= COUNTED_TICKS * 29, "a cloud should give off about 28 particles in each tick, not " + count
					+ " in " + COUNTED_TICKS);
			context.runOnServer(server -> world(server).getEntityByID(id).setDead());
			waitForAnswer(context, 3);
			clearParticles(context);
			context.waitTicks(3);
			check(context.computeOnClient(client -> spells(client).isEmpty()), "the cloud should be gone");
		}
		Settings.choose(context, Features.POTION_COLORS, GameVersion.VANILLA);
		// The first ticks, in which it has not spread yet.
		int waiting = context.computeOnServer(server -> {
			PotionCloud cloud = cloud(world(server), SPLASH_SPEED);
			Internals.set(cloud, PotionCloud.class, "waitTime", LONGEST_CLOUD);
			return cloud.getEntityId();
		});
		context.waitFor("the cloud to appear", client -> spells(client).size() > 8);
		context.runOnClient(client -> {
			double farthest = spells(client).stream().mapToDouble(VersionPotionsGameTest::distance).max().orElse(0.0);
			LOGGER.info("A cloud that waits reaches {} with {}", farthest, colors(spells(client)));
			check(reach(spells(client)) <= 0.201, "a cloud that waits should be small, not " + farthest);
			check(colors(spells(client)).equals("7CAFC6 FFFFFF"), "a cloud that waits should also be white, not " + colors(spells(client)));
		});
		context.runOnServer(server -> world(server).getEntityByID(waiting).setDead());
		waitForAnswer(context, 3);
		clearParticles(context);
		checkOthers(context);
		Settings.choose(context, Features.LINGERING_POTIONS, GameVersion.VANILLA);
	}

	/** The distance from the middle where the farthest of the {@code particles} can have appeared at the least. */
	private static double reach(final List<EntityFX> particles) {
		return particles.stream().mapToDouble(particle -> {
			int age = (Integer) Internals.get(particle, EntityFX.class, "particleAge");
			return distance(particle) - DRIFT * Math.max(age - 1, 0);
		}).max().orElse(0.0);
	}

	private static double distance(final EntityFX particle) {
		return Math.sqrt((particle.prevPosX - X) * (particle.prevPosX - X) + (particle.prevPosZ - Z) * (particle.prevPosZ - Z));
	}

	/** What clients without the mod see. */
	private static void checkOthers(final ClientGameTestContext context) {
		accept(context, CloudPayload.CHANNEL, false);
		int id = context.computeOnServer(server -> cloud(world(server), SPLASH_SPEED).getEntityId());
		context.waitFor("the cloud to spread without the mod", client -> spells(client).size() > COUNTED_TICKS * 4);
		context.runOnClient(client -> {
			double farthest = spells(client).stream().mapToDouble(VersionPotionsGameTest::distance).max().orElse(0.0);
			LOGGER.info("Without the mod, a cloud has {} particles in {}, as far as {}", spells(client).size(), colors(spells(client)), farthest);
			check(colors(spells(client)).equals("7CAFC6"), "the particles without the mod should have the potion's color, not " + colors(spells(client)));
			check(farthest > 1.5 && reach(spells(client)) <= 3.001, "the particles without the mod should reach 3 blocks, not " + farthest);
		});
		context.runOnServer(server -> world(server).getEntityByID(id).setDead());
		accept(context, CloudPayload.CHANNEL, true);
		waitForAnswer(context, 3);
		clearParticles(context);
	}

	private static void accept(final ClientGameTestContext context, final String channel, final boolean accepts) {
		context.runOnServer(server -> {
			@SuppressWarnings("unchecked")
			Map<String, AttributeKey<Boolean>> keys = (Map<String, AttributeKey<Boolean>>) Internals.get(null, VersionNetworking.class, "ACCEPTED");
			player(server).playerNetServerHandler.netManager.channel().attr(keys.get(channel)).set(accepts);
		});
	}

	private static void checkTippedItems(final ClientGameTestContext context) {
		compare(context, Features.TIPPED_ARROWS, "an arrow with a potion of swiftness is called",
				unused -> context.computeOnClient(client -> describe(client, tipped(SPLASH_SPEED))),
				"Arrow", "Arrow of Swiftness / Speed (0:22) /  / When Applied: / +20% Speed");
		compare(context, Features.TIPPED_ARROWS, "an arrow with nothing is called",
				unused -> context.computeOnClient(client -> describe(client, tipped(SPLASH))), "Arrow", "Tipped Arrow / No Effects");
		compare(context, Features.TIPPED_ARROWS, "the pictures and colors of such an arrow and an ordinary one", unused -> context.computeOnClient(
				client -> Stream.of(tipped(SPLASH_SPEED), new ItemStack(Items.arrow)).map(stack -> picture(client, stack) + " "
						+ color(stack.getItem().getColorFromItemStack(stack, 0)) + " " + color(stack.getItem().getColorFromItemStack(stack, 1)))
						.collect(Collectors.joining(", "))),
				"minecraft:items/arrow FFFFFF FFFFFF, minecraft:items/arrow FFFFFF FFFFFF",
				"version:item/tipped_arrow_head 7CAFC6 FFFFFF, minecraft:items/arrow FFFFFF FFFFFF");
		compare(context, Features.TIPPED_ARROWS, "whether the creative inventory has an arrow for each splash potion", unused ->
				context.computeOnClient(client -> {
					List<ItemStack> potions = new ArrayList<>();
					CreativeTabs.tabBrewing.displayAllReleventItems(potions);
					potions.removeIf(stack -> stack.getItem() != Items.potionitem || !ItemPotion.isSplash(stack.getMetadata()));
					List<ItemStack> arrows = new ArrayList<>();
					CreativeTabs.tabCombat.displayAllReleventItems(arrows);
					arrows.removeIf(stack -> stack.getItem() != Items.arrow);
					return arrows.size() == 1 ? "only one" : arrows.size() == potions.size() + 1 ? "yes" : "no, " + arrows.size();
				}), "only one", "yes");
		compare(context, Features.TIPPED_ARROWS, "eight arrows around a lingering potion, an ordinary splash potion, and seven around a lingering one give",
				unused -> context.computeOnServer(server -> craft(world(server), lingering(SPLASH_SPEED), 8) + ", "
						+ craft(world(server), potion(SPLASH_SPEED), 8) + ", " + craft(world(server), lingering(SPLASH_SPEED), 7)),
				"nothing, nothing, nothing", "8 Arrow of Swiftness, nothing, nothing");
	}

	private static String craft(final World world, final ItemStack middle, final int arrows) {
		InventoryCrafting grid = new InventoryCrafting(new Container() {
			@Override
			public boolean canInteractWith(final EntityPlayer player) {
				return true;
			}
		}, 3, 3);
		int left = arrows;
		for (int slot = 0; slot < 9; slot++) {
			if (slot == 4) {
				grid.setInventorySlotContents(slot, middle);
			} else if (left-- > 0) {
				grid.setInventorySlotContents(slot, new ItemStack(Items.arrow));
			}
		}
		ItemStack result = CraftingManager.getInstance().findMatchingRecipe(grid, world);
		return result == null ? "nothing" : result.stackSize + " " + result.getDisplayName();
	}

	private static void checkTippedArrows(final ClientGameTestContext context) {
		compare(context, Features.TIPPED_ARROWS, "shots with a tipped arrow, with Infinity, with Infinity and ordinary ones, and in creative mode",
				unused -> context.computeOnServer(server -> shoot(player(server), false, tipped(SPLASH_SPEED)) + ", "
						+ shoot(player(server), true, tipped(SPLASH_SPEED)) + ", " + shoot(player(server), true, new ItemStack(Items.arrow))
						+ ", " + shootInCreative(player(server))),
				"plain and 1 left, plain and 2 left, plain and 2 left, plain and 2 left",
				"tipped and 1 left, tipped and 1 left, plain and 2 left, tipped and 2 left");
		compare(context, Features.TIPPED_ARROWS, "a dispenser shoots", unused -> context.computeOnServer(server -> dispense(world(server))), "plain", "tipped");
		compare(context, Features.TIPPED_ARROWS, "an arrow of Swiftness, and one of Harming, do to a cow", unused -> context.computeOnServer(server ->
				hit(world(server), SPLASH_SPEED) + ", " + hit(world(server), SPLASH_HARM)), "0 0, 0 0", "450 0, 0 1");
		compare(context, Features.TIPPED_ARROWS, "a player picks up", unused -> context.computeOnServer(server -> pickUp(player(server), 0)),
				"1 Arrow", "1 Arrow of Swiftness");
		compare(context, Features.TIPPED_ARROWS, "after " + (DRYING_TICKS - 1) + " and " + DRYING_TICKS + " ticks in the ground, a player picks up",
				unused -> context.computeOnServer(server -> pickUp(player(server), DRYING_TICKS - 1) + ", " + pickUp(player(server), DRYING_TICKS)),
				"1 Arrow, 1 Arrow", "1 Arrow of Swiftness, 1 Arrow");
	}

	private static String shootInCreative(final EntityPlayerMP player) {
		player.capabilities.isCreativeMode = true;
		String result = shoot(player, false, tipped(SPLASH_SPEED));
		player.capabilities.isCreativeMode = false;
		return result;
	}

	/** Shoots one of two arrows. */
	private static String shoot(final EntityPlayerMP player, final boolean isInfinite, final ItemStack ammunition) {
		ItemStack bow = new ItemStack(Items.bow);
		if (isInfinite) {
			bow.addEnchantment(Enchantment.infinity, 1);
		}
		player.inventory.clear();
		player.inventory.mainInventory[0] = bow;
		ammunition.stackSize = 2;
		player.inventory.mainInventory[20] = ammunition;
		bow.getItem().onPlayerStoppedUsing(bow, player.worldObj, player, 0);
		int left = player.inventory.mainInventory[20].stackSize;
		player.inventory.clear();
		return kind((WorldServer) player.worldObj) + " and " + left + " left";
	}

	/** What kind of arrow is in the world, which it leaves. */
	private static String kind(final WorldServer world) {
		List<EntityArrow> arrows = world.loadedEntityList.stream().filter(EntityArrow.class::isInstance).map(EntityArrow.class::cast)
				.collect(Collectors.toList());
		check(arrows.size() == 1, "there should be one arrow, not " + arrows.size());
		ItemStack potion = ((CarriesPotion) arrows.get(0)).version$potion();
		arrows.forEach(arrow -> remove(world, arrow));
		return potion == null ? "plain" : potion.stackSize == 1 ? "tipped" : "tipped with " + potion.stackSize;
	}

	private static String dispense(final WorldServer world) {
		BlockPos pos = new BlockPos(X, GROUND + 4, Z);
		world.setBlockState(pos, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.UP));
		ItemStack arrows = tipped(SPLASH_SPEED);
		arrows.stackSize = 5;
		BlockDispenser.dispenseBehaviorRegistry.getObject(Items.arrow).dispense(new BlockSourceImpl(world, pos), arrows);
		world.setBlockToAir(pos);
		check(arrows.stackSize == 4, "the dispenser should use one arrow");
		return kind(world);
	}

	private static EntityArrow arrow(final WorldServer world, final int number, final double height) {
		EntityArrow arrow = new EntityArrow(world, X, GROUND + height, Z);
		arrow.canBePickedUp = 1;
		((CarriesPotion) arrow).version$setPotion(tipped(number));
		return arrow;
	}

	/** How long a cow then has Speed, and whether it has the effect of Harming. */
	private static String hit(final WorldServer world, final int number) {
		EntityCow cow = cow(world, 0.0);
		EntityArrow arrow = arrow(world, number, 2.0);
		arrow.motionY = -1.5;
		world.spawnEntityInWorld(arrow);
		for (int i = 0; i < 5 && !arrow.isDead; i++) {
			world.updateEntityWithOptionalForce(arrow, true);
		}
		check(cow.getHealth() < cow.getMaxHealth(), "the arrow should hurt the cow");
		String result = duration(cow) + (cow.isPotionActive(Potion.harm) ? " 1" : " 0");
		remove(world, arrow, cow);
		return result;
	}

	/** What {@code player} has after an arrow that has been in the ground for {@code ticks}. */
	private static String pickUp(final EntityPlayerMP player, final int ticks) {
		WorldServer world = (WorldServer) player.worldObj;
		EntityArrow arrow = arrow(world, SPLASH_SPEED, 0.3);
		arrow.motionY = -1.0;
		world.spawnEntityInWorld(arrow);
		while (ticksInGround(arrow) < Math.max(ticks, 10) && !arrow.isDead) {
			world.updateEntityWithOptionalForce(arrow, true);
		}
		// It is saved and loaded, too.
		NBTTagCompound saved = new NBTTagCompound();
		arrow.writeToNBTOptional(saved);
		remove(world, arrow);
		EntityArrow loaded = (EntityArrow) EntityList.createEntityFromNBT(saved, world);
		loaded.arrowShake = 0;
		player.inventory.clear();
		loaded.onCollideWithPlayer(player);
		ItemStack found = player.inventory.mainInventory[0];
		player.inventory.clear();
		return found == null ? "nothing" : found.stackSize + " " + found.getDisplayName();
	}

	private static int ticksInGround(final EntityArrow arrow) {
		return (int) Internals.get(arrow, EntityArrow.class, "ticksInGround");
	}

	private static void checkTippedArrowOnClient(final ClientGameTestContext context) {
		for (GameVersion version : Features.TIPPED_ARROWS.versions()) {
			Settings.choose(context, Features.TIPPED_ARROWS, version);
			boolean isNewer = version == GameVersion.V26_4_1;
			int id = context.computeOnServer(server -> {
				EntityArrow arrow = arrow(world(server), SPLASH_SPEED, 0.3);
				arrow.motionY = -1.0;
				world(server).spawnEntityInWorld(arrow);
				return arrow.getEntityId();
			});
			context.waitFor("the arrow", client -> client.theWorld.getEntityByID(id) != null);
			waitForAnswer(context, 3);
			clearParticles(context);
			context.waitTicks(COUNTED_TICKS * 2);
			// One in five ticks, some of which are gone again.
			String seen = context.computeOnClient(client -> look(client, id) + (spells(client).size() <= 4 ? " " : " more than ") + colors(spells(client))).trim();
			LOGGER.info("In {}, an arrow in the ground looks like {}", version.id(), seen);
			check(seen.equals(isNewer ? "version:textures/entity/projectiles/arrow_tipped.png 7CAFC6" : "minecraft:textures/entity/arrow.png"),
					"in " + version.id() + ", an arrow in the ground should not look like " + seen);
			context.tryTakeScreenshot("tipped-arrow-" + version.id());
			// In the last tick before its potion dries.
			clearParticles(context);
			context.runOnServer(server -> Internals.set(world(server).getEntityByID(id), EntityArrow.class, "ticksInGround", DRYING_TICKS - 1));
			context.waitFor("the arrow to dry", client -> look(client, id).equals("minecraft:textures/entity/arrow.png"));
			// Some of the 20 are gone again soon.
			seen = context.computeOnClient(client -> look(client, id) + " " + (spells(client).size() > 5 ? "puff" : "no puff"));
			if (!isNewer) {
				waitForAnswer(context, 3);
				seen = context.computeOnClient(client -> look(client, id) + " " + (spells(client).isEmpty() ? "no puff" : "puff"));
			}
			LOGGER.info("In {}, an arrow that has dried looks like {}", version.id(), seen);
			check(seen.equals("minecraft:textures/entity/arrow.png " + (isNewer ? "puff" : "no puff")),
					"in " + version.id() + ", an arrow that has dried should not look like " + seen);
			clearEntities(context);
			clearParticles(context);
		}
		Settings.choose(context, Features.TIPPED_ARROWS, GameVersion.VANILLA);
		// Lingering potions look like themselves when they fly.
		int id = context.computeOnServer(server -> {
			EntityPotion bottle = new EntityPotion(world(server), X, GROUND + 60.0, Z, lingering(SPLASH_SPEED));
			world(server).spawnEntityInWorld(bottle);
			return bottle.getEntityId();
		});
		context.waitFor("the lingering potion", client -> client.theWorld.getEntityByID(id) instanceof CarriesPotion
				&& ((CarriesPotion) client.theWorld.getEntityByID(id)).version$potion() != null);
		boolean isLingering = context.computeOnClient(client -> {
			Render<?> render = client.getRenderManager().getEntityRenderObject(client.theWorld.getEntityByID(id));
			return PotionItems.isLingering(((RenderPotion) render).func_177082_d((EntityPotion) client.theWorld.getEntityByID(id)));
		});
		check(isLingering, "a thrown lingering potion should be drawn as one");
		clearEntities(context);
	}

	/** Which texture the client draws an arrow with. */
	private static String look(final Minecraft client, final int id) {
		Entity arrow = client.theWorld.getEntityByID(id);
		return Internals.call(Internals.method(Render.class, "getEntityTexture", Entity.class), client.getRenderManager().getEntityRenderObject(arrow), arrow)
				.toString();
	}
}
