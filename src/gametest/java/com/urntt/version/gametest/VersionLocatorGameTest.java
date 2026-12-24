package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.hud.LocatorBar;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.locator.Waypoint;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.client.GuiIngameForge;

/** Looks at what the client is told about another player, and at where the bar draws it. */
final class VersionLocatorGameTest implements ClientGameTest {
	private static final int NEWS_TICKS = 3;
	/** The player of the client. */
	private static final String VIEWER = "@a[name=!" + SecondPlayer.NAME + "]";
	/** How far south the other player stands. */
	private static final double SOUTH = 10.5;
	/** Where the bar and a dot in its middle are in the window of 427 by 240. */
	private static final int BAR = 122;
	private static final int TOP = 211;
	private static final int MIDDLE = 209;
	/** What 26.4.1 makes of the other player's id. */
	private static final String COLOR = "39e673";
	private static final String NEAR = "default_0 " + MIDDLE + " " + COLOR;
	private static final int EXPERIENCE_TICKS = 100;
	private static final String BACKGROUND = "locator_bar_background";
	private static final String[] SPRITES = {BACKGROUND, "locator_bar_arrow_up", "locator_bar_arrow_down", "locator_bar_dot/default_0",
			"locator_bar_dot/default_1", "locator_bar_dot/default_2", "locator_bar_dot/default_3"};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		look(context, 0.0F, 0.0F);
		int id = SecondPlayer.join(context, other -> other.setPosition(0.5, GROUND, SOUTH));
		checkBar(context, "the rule off", "");
		GameRuleValues.set(context, NewerGameRule.LOCATOR_BAR, true);

		checkTold(context, "someone nearby", "BLOCK 0 4 10");
		checkBar(context, "someone ahead", NEAR);
		context.tryTakeScreenshot("version-locator-bar");
		checkDirections(context);
		checkHeights(context, id);
		checkHidden(context, id);
		checkColors(context, id);
		checkPriority(context);
		checkDistances(context, id);

		context.runOnServer(server -> SecondPlayer.get(server, id).setPosition(0.5, GROUND, SOUTH));
		checkBar(context, "someone who came back", NEAR);
		GameRuleValues.set(context, NewerGameRule.LOCATOR_BAR, false);
		checkBar(context, "the rule off again", "");
		GameRuleValues.set(context, NewerGameRule.LOCATOR_BAR, true);
		checkBar(context, "the rule on again", NEAR);
		context.leaveWorld();
		context.waitFor("the client to forget the players of the last world", client -> told().isEmpty());
		LOGGER.info("The locator bar shows where another player is, and nothing about those who hide");
	}

	/** The bar covers 60 degrees to both sides in 173 pixels. 1.8.9's camera is 0.1 blocks behind the eyes, which makes the angles a bit smaller. */
	private static void checkDirections(final ClientGameTestContext context) {
		look(context, 30.0F, 0.0F);
		checkBar(context, "someone 30 degrees to the left", "default_0 " + (MIDDLE - 43) + " " + COLOR);
		look(context, -30.0F, 0.0F);
		checkBar(context, "someone 30 degrees to the right", "default_0 " + (MIDDLE + 42) + " " + COLOR);
		look(context, 59.0F, 0.0F);
		checkBar(context, "someone at the edge", "default_0 " + (MIDDLE - 85) + " " + COLOR);
		look(context, 61.0F, 0.0F);
		checkBar(context, "someone beyond the edge", "-");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 2);
		look(context, 180.0F, 0.0F);
		checkBar(context, "someone behind a player who looks at themselves", "default_0 " + MIDDLE + " " + COLOR);
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		checkBar(context, "someone behind", "-");
		look(context, 0.0F, 0.0F);
	}

	private static void checkHeights(final ClientGameTestContext context, final int id) {
		look(context, 0.0F, 30.0F);
		checkBar(context, "someone in the upper part of the screen", NEAR);
		look(context, 0.0F, 50.0F);
		checkBar(context, "someone above the screen", NEAR + ", arrow_up");
		look(context, 0.0F, -50.0F);
		checkBar(context, "someone below the screen", NEAR + ", arrow_down");
		look(context, 0.0F, 0.0F);
		context.runOnServer(server -> SecondPlayer.get(server, id).setPosition(0.5, GROUND + 12.0, SOUTH));
		checkBar(context, "someone high up", NEAR + ", arrow_up");
		context.runOnServer(server -> SecondPlayer.get(server, id).setPosition(0.5, GROUND, SOUTH));
		checkBar(context, "someone back on the ground", NEAR);
	}

	private static void checkHidden(final ClientGameTestContext context, final int id) {
		checkHiding(context, id, "sneaking", other -> other.setSneaking(true), other -> other.setSneaking(false));
		checkHiding(context, id, "being invisible", other -> other.addPotionEffect(new PotionEffect(Potion.invisibility.id, 1000)),
				other -> other.removePotionEffect(Potion.invisibility.id));
		checkHiding(context, id, "wearing a pumpkin", other -> other.setCurrentItemOrArmor(4, new ItemStack(Item.getItemFromBlock(Blocks.pumpkin))),
				other -> other.setCurrentItemOrArmor(4, new ItemStack(Items.iron_helmet)));
		checkHiding(context, id, "wearing a head", other -> other.setCurrentItemOrArmor(4, new ItemStack(Items.skull)),
				other -> other.setCurrentItemOrArmor(4, null));
		checkHiding(context, id, "carrying the viewer", other -> viewer(other).mountEntity(other), other -> viewer(other).mountEntity(null));
		context.runCommand("tp " + VIEWER + " 0.5 4 0.5 0 0");
		context.waitFor("the player back at the origin", client -> Math.abs(client.thePlayer.posZ - 0.5) < 0.1 && client.thePlayer.onGround);
		context.runOnServer(server -> SecondPlayer.get(server, id).setSneaking(true));
		context.runCommand("gamemode 3 " + VIEWER);
		context.waitFor("spectating", client -> client.thePlayer.isSpectator());
		checkTold(context, "someone who hides from all but spectators", "BLOCK 0 4 10");
		context.runCommand("gamemode 0 " + VIEWER);
		context.waitFor("survival", client -> client.playerController.getCurrentGameType() == WorldSettings.GameType.SURVIVAL);
		context.runOnServer(server -> SecondPlayer.get(server, id).setSneaking(false));
		checkBar(context, "nobody hiding", NEAR);
	}

	private static EntityPlayerMP viewer(final EntityPlayerMP other) {
		return player(other.mcServer);
	}

	private static void checkHiding(final ClientGameTestContext context, final int id, final String how,
			final Consumer<EntityPlayerMP> hide, final Consumer<EntityPlayerMP> show) {
		context.runOnServer(server -> hide.accept(SecondPlayer.get(server, id)));
		checkBar(context, "someone " + how, "");
		context.runOnServer(server -> show.accept(SecondPlayer.get(server, id)));
		if (!how.startsWith("carrying")) {
			checkBar(context, "someone no longer " + how, NEAR);
		}
	}

	private static void checkColors(final ClientGameTestContext context, final int id) {
		context.runCommand("scoreboard teams add locator");
		context.runCommand("scoreboard teams option locator color red");
		context.runCommand("scoreboard teams join locator " + SecondPlayer.NAME);
		checkBar(context, "someone of the red team", "default_0 " + MIDDLE + " ff5555");
		context.runCommand("scoreboard teams option locator color black");
		checkBar(context, "someone of the black team", "default_0 " + MIDDLE + " 303030");
		context.runCommand("scoreboard teams remove locator");
		checkBar(context, "someone without a team", NEAR);
	}

	/** New experience and a horse's jump are more important. */
	private static void checkPriority(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).addExperience(3));
		context.waitFor("the first experience", client -> client.thePlayer.experienceTotal == 3);
		// 26.4.1 takes the first change for what the player had before.
		checkBar(context, "the first experience", NEAR);
		context.runOnServer(server -> player(server).addExperience(3));
		context.waitFor("the experience", client -> client.thePlayer.experienceTotal == 6);
		check(!isBarShown(context), "new experience should be shown instead");
		context.waitTicks(EXPERIENCE_TICKS - 5);
		check(!isBarShown(context), "new experience should be shown for five seconds");
		context.waitTicks(10);
		checkBar(context, "someone after the experience", NEAR);
		context.setScreen(() -> new GuiRepair(Minecraft.getMinecraft().thePlayer.inventory, Minecraft.getMinecraft().theWorld));
		check(!isBarShown(context), "the experience should be shown at an anvil");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.waitTicks(EXPERIENCE_TICKS);
		checkBar(context, "someone after the anvil", NEAR);
		context.runOnClient(client -> {
			LocatorBar bar = ClientProxy.locatorBar();
			check(bar.isShown(true), "someone who rides should see the bar");
			Internals.set(client.thePlayer, EntityPlayerSP.class, "horseJumpPower", 0.5F);
			check(!bar.isShown(true) && bar.isShown(false), "the jump of the horse should be shown instead");
			Internals.set(client.thePlayer, EntityPlayerSP.class, "horseJumpPower", 0.0F);
		});
		Settings.configure(context, config -> config.setEnabled(false));
		checkBar(context, "the main toggle off", "");
		Settings.configure(context, config -> config.setEnabled(true));
		checkBar(context, "the main toggle on", NEAR);
		context.runCommand("gamemode 1 " + VIEWER);
		context.waitFor("creative mode", client -> client.playerController.isInCreativeMode());
		checkBar(context, "someone in creative mode", NEAR);
		context.runCommand("gamemode 0 " + VIEWER);
	}

	/** The farther away someone is, the less the server tells. */
	private static void checkDistances(final ClientGameTestContext context, final int id) {
		move(context, id, 100.5);
		checkBar(context, "someone 100 blocks away", "default_0 " + MIDDLE + " " + COLOR);
		move(context, id, 215.5);
		checkTold(context, "someone 215 blocks away", "CHUNK 0 0 13");
		checkBar(context, "someone 215 blocks away", "default_1 " + (MIDDLE - 4) + " " + COLOR);
		move(context, id, 300.5);
		checkBar(context, "someone 300 blocks away", "default_2 " + (MIDDLE - 3) + " " + COLOR);
		move(context, id, 340.5);
		checkTold(context, "someone far away", "DIRECTION 0 0 0");
		checkBar(context, "someone far away", "default_3 " + MIDDLE + " " + COLOR);
		look(context, 0.0F, 60.0F);
		checkBar(context, "the horizon above the screen", "default_3 " + MIDDLE + " " + COLOR + ", arrow_up");
		look(context, 0.0F, 0.0F);
	}

	/** Its chunk is loaded by nobody, so that the player stays where they are put. */
	private static void move(final ClientGameTestContext context, final int id, final double z) {
		context.runOnServer(server -> SecondPlayer.get(server, id).setPosition(0.5, GROUND, z));
	}

	private static void look(final ClientGameTestContext context, final float yaw, final float pitch) {
		context.runOnClient(client -> {
			client.thePlayer.setPositionAndRotation(client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ, yaw, pitch);
			client.thePlayer.prevRotationYaw = client.thePlayer.rotationYaw;
		});
		context.waitForFrames(2);
	}

	private static void checkTold(final ClientGameTestContext context, final String who, final String expected) {
		GameRuleValues.waitForAnswer(context, NEWS_TICKS);
		String told = context.computeOnClient(client -> told().stream().map(waypoint -> (Waypoint) waypoint)
				.map(waypoint -> waypoint.kind() + " " + waypoint.x() + " " + waypoint.y() + " " + waypoint.z()).collect(Collectors.joining(", ")));
		check(told.equals(expected), String.format("for %s, the server should tell \"%s\", not \"%s\"", who, expected, told));
	}

	private static Collection<?> told() {
		return ((Map<?, ?>) Internals.get(ClientProxy.locatorBar(), LocatorBar.class, "waypoints")).values();
	}

	private static boolean isBarShown(final ClientGameTestContext context) {
		return !context.computeOnClient(VersionLocatorGameTest::drawn).isEmpty();
	}

	/** @param expected the dots and arrows, "-" for a bar without any, or nothing for the experience */
	private static void checkBar(final ClientGameTestContext context, final String when, final String expected) {
		GameRuleValues.waitForAnswer(context, NEWS_TICKS);
		context.waitForFrames(1);
		String drawn = context.computeOnClient(VersionLocatorGameTest::drawn);
		check(drawn.equals(expected), String.format("for %s, the bar should show \"%s\", not \"%s\"", when, expected, drawn));
	}

	/** What the HUD draws in the place of the experience. */
	private static String drawn(final Minecraft client) {
		List<DrawnVertices.Batch> batches = DrawnVertices.batches(() -> {
			client.entityRenderer.setupOverlayRendering();
			Internals.call(Internals.method(GuiIngameForge.class, "renderExperience", int.class, int.class), client.ingameGUI,
					new ScaledResolution(client).getScaledWidth(), new ScaledResolution(client).getScaledHeight());
		});
		List<String> parts = new ArrayList<>();
		float right = BAR;
		for (DrawnVertices.Batch batch : batches) {
			String sprite = sprite(client, batch.state.texture);
			if (sprite == null) {
				continue;
			}
			float x = (float) batch.vertices.stream().mapToDouble(vertex -> vertex.x).min().getAsDouble();
			float y = (float) batch.vertices.stream().mapToDouble(vertex -> vertex.y).min().getAsDouble();
			if (sprite.equals(BACKGROUND)) {
				check(x == right && y == TOP, String.format("the bar should continue at %s, %s, not at %s, %s", right, TOP, x, y));
				right = (float) batch.vertices.stream().mapToDouble(vertex -> vertex.x).max().getAsDouble();
			} else if (sprite.contains("arrow")) {
				check(y == (sprite.endsWith("up") ? TOP - 6 : TOP + 6), String.format("the arrow should not be at %s", y));
				parts.add(sprite.substring("locator_bar_".length()));
			} else {
				check(y == TOP - 2, String.format("the dot should not be at %s", y));
				float[] color = batch.state.color;
				parts.add(String.format("%s %.0f %02x%02x%02x", sprite.substring(sprite.indexOf('/') + 1), x, Math.round(color[0] * 255.0F),
						Math.round(color[1] * 255.0F), Math.round(color[2] * 255.0F)));
			}
		}
		check(right == BAR && parts.isEmpty() || right == BAR + 182, String.format("the bar should end at %s, not at %s", BAR + 182, right));
		return parts.isEmpty() && right != BAR ? "-" : String.join(", ", parts);
	}

	private static String sprite(final Minecraft client, final int texture) {
		for (String name : SPRITES) {
			ITextureObject object = client.getTextureManager().getTexture(new ResourceLocation("version", "textures/gui/sprites/hud/" + name + ".png"));
			if (object != null && object.getGlTextureId() == texture) {
				return name;
			}
		}
		return null;
	}
}
