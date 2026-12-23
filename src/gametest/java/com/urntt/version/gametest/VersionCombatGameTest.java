package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.combat.SweepParticle;
import com.urntt.version.combat.Attack;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.AttackPayload;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.ScreenShotHelper;

/** Measures what happens at a player's hit: its sounds, who a sweeping hit reaches, and the arc it draws. */
final class VersionCombatGameTest implements ClientGameTest {
	private static final String SOUND = "entity.player.attack.";
	/** Enough for the server's answer to arrive. */
	private static final int ANSWER_TICKS = 5;
	private static final float PIG_HEALTH = 10.0F;
	/** A walking player moves 0.216 blocks in a tick, and a sprinting one 0.28; the limit is 2.5 times their speed of 0.1. */
	private static final double BELOW_LIMIT = 0.249;
	private static final double ABOVE_LIMIT = 0.251;
	private static final int LIT_LAYER = 3;
	/** How many pixels of a frame the arc has to change at least. */
	private static final int ARC_PIXELS = 1000;
	private static final int ARC_ATTEMPTS = 50;

	/** Does something to the player right before a hit, which hits like it for this once. */
	private interface Stance extends Consumer<EntityPlayerMP> {
	}

	private static final Stance STANDING = player -> { };
	private static final Stance SPRINTING = player -> player.setSprinting(true);
	private static final Stance RISING = player -> player.onGround = false;
	private static final Stance FALLING = player -> {
		player.onGround = false;
		player.fallDistance = 1.0F;
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		// Before the server has told of any hit.
		checkOwnAttack(context);
		checkAttackSounds(context);
		checkSweep(context);
		checkParticle(context);
		checkArc(context);
		context.leaveWorld();
	}

	/** The client plays what the server tells it about each hit. */
	private static void checkAttackSounds(final ClientGameTestContext context) {
		checkSounds(context, null, STANDING, "", "");
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		checkSounds(context, null, STANDING, "strong", "nodamage");
		checkSounds(context, null, SPRINTING, "knockback strong", "knockback nodamage");
		checkSounds(context, null, FALLING, "crit", "nodamage");
		checkSounds(context, Items.iron_sword, STANDING, "strong", "nodamage");
		Settings.choose(context, Features.SWEEP, GameVersion.V26_4_1);
		checkSounds(context, Items.iron_sword, STANDING, "sweep", "nodamage");
		checkSounds(context, Items.iron_sword, SPRINTING, "knockback strong", "knockback nodamage");
		checkSounds(context, null, STANDING, "strong", "nodamage");
		Settings.choose(context, Features.SWEEP, GameVersion.VANILLA);
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
	}

	/** Hits a pig, and then the same one again while it cannot be hurt yet. */
	private static void checkSounds(final ClientGameTestContext context, final Item held, final Stance stance, final String first,
			final String second) {
		PlayedSounds.take(context);
		EntityPig pig = context.computeOnServer(server -> {
			EntityPig target = pigBeside(player(server), 1.5, 0.0, 0.0);
			hit(player(server), target, held == null ? null : new ItemStack(held), stance);
			return target;
		});
		waitForAnswer(context, ANSWER_TICKS);
		String heardFirst = PlayedSounds.takeNames(context, SOUND);
		context.runOnServer(server -> {
			// However many ticks the answer took.
			pig.hurtResistantTime = pig.maxHurtResistantTime;
			hit(player(server), pig, held == null ? null : new ItemStack(held), stance);
		});
		waitForAnswer(context, ANSWER_TICKS);
		String heardSecond = PlayedSounds.takeNames(context, SOUND);
		context.runOnServer(server -> world(server).removeEntity(pig));
		LOGGER.info("A hit with {} sounds like \"{}\", and another one right after it like \"{}\"",
				held == null ? "an empty hand" : Item.itemRegistry.getNameForObject(held), heardFirst, heardSecond);
		check(heardFirst.equals(first) && heardSecond.equals(second), "the hits should sound like \"" + first + "\" and \"" + second
				+ "\", but were \"" + heardFirst + "\" and \"" + heardSecond + "\"");
	}

	/** The player's own hit must not be heard twice, from the client and from the server, and is heard where the player is. */
	private static void checkOwnAttack(final ClientGameTestContext context) {
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		int id = context.computeOnServer(server -> {
			EntityPig pig = pigBeside(player(server), 1.5, 0.0, 0.0);
			pig.setNoAI(true);
			return pig.getEntityId();
		});
		context.waitFor("the pig", client -> client.theWorld.getEntityByID(id) != null);
		PlayedSounds.take(context);
		context.runOnClient(client -> client.playerController.attackEntity(client.thePlayer, client.theWorld.getEntityByID(id)));
		waitForAnswer(context, ANSWER_TICKS);
		List<ISound> heard = PlayedSounds.take(context);
		context.runOnServer(server -> world(server).removeEntity(world(server).getEntityByID(id)));
		check(heard.size() == 1, "the player's own hit should be heard once, was " + heard.size());
		ISound sound = heard.get(0);
		String description = String.format("%s %.1f %.1f at %.1f %.1f %.1f", sound.getSoundLocation(), sound.getVolume(), sound.getPitch(),
				sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
		LOGGER.info("The player's own hit sounds like {}", description);
		check(description.equals("version:" + SOUND + "strong 1.0 1.0 at 0.5 4.0 0.5"), "the hit should be heard at the player, was "
				+ description);
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
	}

	/** Who a sweeping hit reaches, and when a hit sweeps. */
	private static void checkSweep(final ClientGameTestContext context) {
		ItemStack sword = new ItemStack(Items.iron_sword);
		checkDamage(context, sword, STANDING, "0.00 0.00 0.00 0.00 0.00");
		Settings.choose(context, Features.SWEEP, GameVersion.V26_4_1);
		checkDamage(context, sword, STANDING, "1.00 0.00 0.00 1.00 0.00");
		checkDamage(context, enchanted(Enchantment.sharpness), STANDING, "2.25 0.00 0.00 2.25 0.00");
		checkDamage(context, enchanted(Enchantment.fireAspect), STANDING, "1.00 burning 0.00 0.00 1.00 burning 0.00");
		checkDamage(context, sword, player -> moveBy(player, BELOW_LIMIT), "1.00 0.00 0.00 1.00 0.00");
		String none = "0.00 0.00 0.00 0.00 0.00";
		checkDamage(context, sword, player -> moveBy(player, ABOVE_LIMIT), none);
		checkDamage(context, sword, SPRINTING, none);
		checkDamage(context, sword, RISING, none);
		checkDamage(context, sword, FALLING, none);
		checkDamage(context, new ItemStack(Items.iron_axe), STANDING, none);
		checkDamage(context, null, STANDING, none);
		checkKnockback(context, 0.0F, 0.554);
		checkKnockback(context, 180.0F, -0.246);
		Settings.choose(context, Features.SWEEP, GameVersion.VANILLA);
	}

	/**
	 * Hits a pig 1.5 blocks away and checks the damage of others: 0.9 and 1.1 blocks beside it, behind it but more than 3
	 * blocks away from the player, and 0.2 and 0.3 blocks above it.
	 */
	private static void checkDamage(final ClientGameTestContext context, final ItemStack held, final Stance stance,
			final String expected) {
		String damage = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			EntityPig target = pigBeside(player, 1.5, 0.0, 0.0);
			EntityPig[] others = {pigBeside(player, 1.5, 0.0, 1.8), pigBeside(player, 1.5, 0.0, -2.0), pigBeside(player, 3.1, 0.0, 0.0),
					pigBeside(player, 1.5, 1.1, 0.0), pigBeside(player, 1.5, 1.2, 0.0)};
			hit(player, target, held, stance);
			check(target.getHealth() < PIG_HEALTH, "the target should be hurt");
			world(server).removeEntity(target);
			List<String> damages = new ArrayList<>();
			for (EntityPig other : others) {
				damages.add(String.format("%.2f", PIG_HEALTH - other.getHealth()) + (other.isBurning() ? " burning" : ""));
				world(server).removeEntity(other);
			}
			return String.join(" ", damages);
		});
		LOGGER.info("A hit with {} hurts those next to the target by {}", held, damage);
		check(damage.equals(expected), "a hit with " + held + " should hurt those next to the target by " + expected + ", was " + damage);
	}

	/** Those next to the target are knocked back from the player, and then in the direction the player looks. */
	private static void checkKnockback(final ClientGameTestContext context, final float yaw, final double expected) {
		double motion = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			EntityPig target = pigBeside(player, 1.5, 0.0, 0.0);
			EntityPig other = pigBeside(player, 1.5, 0.0, 1.8);
			float before = player.rotationYaw;
			player.rotationYaw = yaw;
			hit(player, target, new ItemStack(Items.iron_sword), STANDING);
			player.rotationYaw = before;
			world(server).removeEntity(target);
			world(server).removeEntity(other);
			return other.motionZ;
		});
		LOGGER.info("A player who looks to {} knocks back those next to the target with the speed {}", yaw, motion);
		check(Math.abs(motion - expected) < 0.001, "the speed should be " + expected + ", was " + motion);
	}

	/** Every client nearby shows the arc one block in front of the player, for 5 ticks. */
	private static void checkParticle(final ClientGameTestContext context) {
		context.runCommand("tp @a 0.5 4 0.5 0 20");
		context.waitFor("the player to look south", client -> client.thePlayer.rotationYaw == 0.0F);
		Settings.choose(context, Features.SWEEP, GameVersion.V26_4_1);
		EntityPig pig = context.computeOnServer(server -> {
			EntityPig target = pigBeside(player(server), 1.5, 0.0, 0.0);
			hit(player(server), target, new ItemStack(Items.iron_sword), STANDING);
			return target;
		});
		context.waitFor("the sweep's particle", client -> sweepParticle(client) != null);
		StringBuilder pictures = new StringBuilder();
		String place = context.computeOnClient(client -> {
			SweepParticle particle = sweepParticle(client);
			return String.format("%.1f %.1f %.1f", particle.posX, particle.posY, particle.posZ);
		});
		for (Integer picture; (picture = context.computeOnClient(VersionCombatGameTest::picture)) != null; context.waitTick()) {
			pictures.append(picture).append(' ');
		}
		context.runOnServer(server -> world(server).removeEntity(pig));
		LOGGER.info("The sweep's particle is at {} and shows the pictures {}", place, pictures);
		check(place.equals("0.5 4.9 1.5"), "the particle should be one block in front of the player, was at " + place);
		check(pictures.toString().equals("1 3 5 7 "), "the particle should run through its pictures, was " + pictures);
		Settings.choose(context, Features.SWEEP, GameVersion.VANILLA);
	}

	private static SweepParticle sweepParticle(final Minecraft client) {
		try {
			List<?>[][] layers = (List<?>[][]) field(EffectRenderer.class, "fxLayers").get(client.effectRenderer);
			for (List<?> particles : layers[LIT_LAYER]) {
				for (Object particle : particles) {
					if (particle instanceof SweepParticle) {
						return (SweepParticle) particle;
					}
				}
			}
			return null;
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	private static Integer picture(final Minecraft client) {
		SweepParticle particle = sweepParticle(client);
		return particle == null ? null : particle.picture();
	}

	/** Compares a frame that has the arc with one before and one after it. */
	private static void checkArc(final ClientGameTestContext context) {
		int changed = context.computeOnClient(client -> {
			client.gameSettings.hideGUI = true;
			try {
				// The world may still change while the game builds its chunks.
				for (int attempt = 0; attempt < ARC_ATTEMPTS; attempt++) {
					client.effectRenderer.clearEffects(client.theWorld);
					BufferedImage before = draw(client, "version-sweep-without");
					ClientProxy.attackEffects().onReported(new AttackPayload(Attack.SWEEP, client.thePlayer));
					sweepParticle(client).onUpdate();
					sweepParticle(client).onUpdate();
					BufferedImage with = draw(client, "version-sweep");
					client.effectRenderer.clearEffects(client.theWorld);
					if (changedPixels(before, draw(client, "version-sweep-without")) == 0) {
						return changedPixels(before, with);
					}
				}
				throw new AssertionError("two frames without a change should be the same");
			} finally {
				client.gameSettings.hideGUI = false;
			}
		});
		LOGGER.info("The sweep's arc changes {} pixels", changed);
		check(changed > ARC_PIXELS, "the arc should be seen, but only " + changed + " pixels changed");
	}

	private static BufferedImage draw(final Minecraft client, final String name) {
		client.getFramebuffer().bindFramebuffer(true);
		client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
		ScreenShotHelper.saveScreenshot(client.mcDataDir, name + ".png", client.displayWidth, client.displayHeight,
				client.getFramebuffer());
		try {
			return ImageIO.read(new File(client.mcDataDir, "screenshots/" + name + ".png"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static int changedPixels(final BufferedImage first, final BufferedImage second) {
		int changed = 0;
		for (int x = 0; x < first.getWidth(); x++) {
			for (int y = 0; y < first.getHeight(); y++) {
				changed += first.getRGB(x, y) == second.getRGB(x, y) ? 0 : 1;
			}
		}
		return changed;
	}

	private static EntityPig pigBeside(final EntityPlayerMP player, final double x, final double y, final double z) {
		EntityPig pig = new EntityPig(player.worldObj);
		pig.setPosition(player.posX + x, player.posY + y, player.posZ + z);
		player.worldObj.spawnEntityInWorld(pig);
		return pig;
	}

	/** Lets the player hit {@code target} on the server, and puts them back into the state they were in. */
	private static void hit(final EntityPlayerMP player, final EntityPig target, final ItemStack held, final Stance stance) {
		player.inventory.mainInventory[player.inventory.currentItem] = held;
		player.onGround = true;
		player.fallDistance = 0.0F;
		moveBy(player, 0.0);
		stance.accept(player);
		player.attackTargetEntityWithCurrentItem(target);
		player.setSprinting(false);
		player.onGround = true;
		player.fallDistance = 0.0F;
		player.inventory.mainInventory[player.inventory.currentItem] = null;
	}

	/** Makes it as if the player's last movement packet had moved them this far. */
	private static void moveBy(final EntityPlayerMP player, final double distance) {
		try {
			field(NetHandlerPlayServer.class, "lastPosX").setDouble(player.playerNetServerHandler, player.posX - distance);
			field(NetHandlerPlayServer.class, "lastPosZ").setDouble(player.playerNetServerHandler, player.posZ);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	private static ItemStack enchanted(final Enchantment enchantment) {
		ItemStack sword = new ItemStack(Items.iron_sword);
		sword.addEnchantment(enchantment, 1);
		return sword;
	}
}
