package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnItems.DrawnItem;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.util.vector.Matrix4f;

/**
 * Compares where items are held with the newer game and 1.7.10. {@code version-gametest/held_items.txt} was computed from
 * the models of 1.8.9 and 26.4.1 and from the steps of 1.7.10's code, for the middle of each item's model.
 */
final class VersionHeldItemsGameTest implements ClientGameTest {
	private static final String TABLE = "/version-gametest/held_items.txt";
	private static final double PRECISION = 5.0E-4;
	private static final float SCALE = 0.0625F;
	private static final int BLOCKING = 3;
	private static final int DRAWN = 30;
	private static final Method SWING_ARM = Internals.method(ItemRenderer.class, "transformFirstPersonItem", float.class, float.class);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		List<Place> table = table();
		for (GameVersion version : GameVersion.values()) {
			chooseHeldItems(context, version);
			checkTable(context, version, table);
			checkBlockingArm(context, version);
			checkBlockingSword(context, version, table);
			checkFishing(context, version, table);
			checkSlimHand(context, version);
			checkBow(context, version, table);
		}
		chooseHeldItems(context, GameVersion.VANILLA);
		checkSneakingHand(context, table);
		checkSneakingBody(context);
		checkSwing(context, table);
		checkHandUp(context);
		takeScreenshots(context);
		context.leaveWorld();
	}

	private static void chooseHeldItems(final ClientGameTestContext context, final GameVersion version) {
		Settings.choose(context, Features.FIRST_PERSON_ITEMS, version);
		Settings.choose(context, Features.THIRD_PERSON_ITEMS, version);
	}

	private static void checkTable(final ClientGameTestContext context, final GameVersion version, final List<Place> table) {
		List<String> wrong = new ArrayList<>();
		int places = 0;
		for (Place place : table) {
			if (place.version.equals(version.id())) {
				places++;
				Matrix4f drawn = context.computeOnClient(client -> place.view.equals("first") ? firstPerson(client, place.stack())
						: thirdPerson(client, client.thePlayer, place.stack()));
				double difference = ModelView.difference(drawn, place.matrix);
				if (difference > PRECISION) {
					wrong.add(place.view + " " + place.item + " by " + difference);
				}
			}
		}
		LOGGER.info("In {}, {} of {} items are held elsewhere: {}", version.id(), wrong.size(), places, wrong);
		check(places > 0 && wrong.isEmpty(), "in " + version.id() + ", these items are held at the wrong place: " + wrong);
	}

	/** Where {@code stack} is, seen from the arm in first person. */
	private static Matrix4f firstPerson(final Minecraft client, final ItemStack stack) {
		return only(DrawnItems.of(() -> client.getItemRenderer().renderItem(client.thePlayer, stack, TransformType.FIRST_PERSON))).place;
	}

	/** Where {@code stack} is, seen from the raised arm of {@code player} without the way from the shoulder. */
	private static Matrix4f thirdPerson(final Minecraft client, final EntityPlayer player, final ItemStack stack) {
		RenderPlayer renderer = renderer(client, player);
		// This sets the arm's angles, so it comes first.
		Matrix4f drawn = only(drawLayer(renderer, player, stack)).place;
		return ModelView.multiply(ModelView.undo(arm(renderer.getMainModel())), drawn);
	}

	private static List<DrawnItem> drawLayer(final RenderPlayer renderer, final EntityPlayer player, final ItemStack stack) {
		ItemStack held = player.getHeldItem();
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		renderer.getMainModel().bipedRightArm.rotateAngleX = 0.4F;
		renderer.getMainModel().bipedRightArm.rotateAngleY = -0.2F;
		renderer.getMainModel().bipedRightArm.rotateAngleZ = 0.1F;
		renderer.getMainModel().isChild = false;
		try {
			return DrawnItems.of(() -> new LayerHeldItem(renderer).doRenderLayer(player, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE));
		} finally {
			player.inventory.setInventorySlotContents(player.inventory.currentItem, held);
		}
	}

	private static Matrix4f arm(final ModelPlayer model) {
		return ModelView.of(() -> model.postRenderArm(SCALE));
	}

	private static RenderPlayer renderer(final Minecraft client, final EntityPlayer player) {
		Render<?> renderer = client.getRenderManager().getEntityRenderObject(player);
		return (RenderPlayer) renderer;
	}

	private static DrawnItem only(final List<DrawnItem> items) {
		check(items.size() == 1, "one item should be drawn, not " + items.size());
		return items.get(0);
	}

	/** The arm that blocks with a sword follows the head in the newer game, and only sinks in 1.7.10. */
	private static void checkBlockingArm(final ClientGameTestContext context, final GameVersion version) {
		double raise = -0.9424779;
		double turn = -0.5235988;
		boolean newer = version == GameVersion.V26_4_1;
		double turnAhead = version == GameVersion.V1_7_10 ? 0.0 : turn;
		checkBlockingArm(context, version, 0.0F, 0.0F, raise, turnAhead);
		checkBlockingArm(context, version, 20.0F, 10.0F, newer ? raise + 0.1745329 : raise, newer ? turn + 0.3490659 : turnAhead);
		checkBlockingArm(context, version, 70.0F, 80.0F, newer ? raise + 0.4363323 : raise, newer ? 0.0 : turnAhead);
		checkBlockingArm(context, version, -70.0F, -90.0F, newer ? raise - 1.3962634 : raise, newer ? 2.0 * turn : turnAhead);
	}

	private static void checkBlockingArm(final ClientGameTestContext context, final GameVersion version, final float yaw, final float pitch,
			final double raise, final double turn) {
		double[] arm = context.computeOnClient(client -> {
			ModelPlayer model = new ModelPlayer(0.0F, false);
			model.heldItemRight = BLOCKING;
			model.swingProgress = 0.0F;
			model.setRotationAngles(0.0F, 0.0F, 0.0F, yaw, pitch, SCALE, client.thePlayer);
			return new double[] {model.bipedRightArm.rotateAngleX, model.bipedRightArm.rotateAngleY};
		});
		check(Math.abs(arm[0] - raise) < PRECISION && Math.abs(arm[1] - turn) < PRECISION, "in " + version.id()
				+ ", an arm that blocks while the head is turned by " + yaw + " and " + pitch + " should be turned by " + raise + " and " + turn
				+ ", but was by " + arm[0] + " and " + arm[1]);
	}

	/** 1.7.10 turned the sword instead of the arm. */
	private static void checkBlockingSword(final ClientGameTestContext context, final GameVersion version, final List<Place> table) {
		Place sword = find(table, "third", version, "diamond_sword");
		double difference = context.computeOnClient(client -> {
			Matrix4f hand = hand();
			Matrix4f turn = ModelView.of(() -> {
				if (version == GameVersion.V1_7_10) {
					GlStateManager.translate(0.05F, 0.0F, -0.1F);
					GlStateManager.rotate(-50.0F, 0.0F, 1.0F, 0.0F);
					GlStateManager.rotate(-10.0F, 1.0F, 0.0F, 0.0F);
					GlStateManager.rotate(-60.0F, 0.0F, 0.0F, 1.0F);
				}
			});
			ItemStack stack = sword.stack();
			client.thePlayer.setItemInUse(stack, DRAWN);
			Matrix4f drawn = thirdPerson(client, client.thePlayer, stack);
			client.thePlayer.clearItemInUse();
			return ModelView.difference(drawn, ModelView.multiply(hand, turn, ModelView.undo(hand), sword.matrix));
		});
		LOGGER.info("In {}, a blocking sword is {} from what is expected", version.id(), difference);
		check(difference < PRECISION, "in " + version.id() + ", a blocking sword is held at the wrong place, by " + difference);
	}

	/** 1.7.10 showed a stick while the bobber was out. */
	private static void checkFishing(final ClientGameTestContext context, final GameVersion version, final List<Place> table) {
		boolean isStick = version == GameVersion.V1_7_10;
		Place place = find(table, "third", version, isStick ? "stick" : "fishing_rod");
		String[] drawn = context.computeOnClient(client -> {
			EntityFishHook hook = new EntityFishHook(client.theWorld, client.thePlayer);
			client.thePlayer.fishEntity = hook;
			RenderPlayer renderer = renderer(client, client.thePlayer);
			DrawnItem item = only(drawLayer(renderer, client.thePlayer, new ItemStack(Items.fishing_rod)));
			client.thePlayer.fishEntity = null;
			Matrix4f matrix = ModelView.multiply(ModelView.undo(arm(renderer.getMainModel())), item.place);
			return new String[] {item.stack.getUnlocalizedName(), String.valueOf(ModelView.difference(matrix, place.matrix))};
		});
		check(drawn[0].equals(new ItemStack(isStick ? Items.stick : Items.fishing_rod).getUnlocalizedName())
				&& Double.parseDouble(drawn[1]) < PRECISION, "in " + version.id() + ", a player who fishes should hold a " + place.item
				+ ", but held " + drawn[0] + ", " + drawn[1] + " from its place");
	}

	private static void checkSlimHand(final ClientGameTestContext context, final GameVersion version) {
		double hand = context.computeOnClient(client -> (double) arm(new ModelPlayer(0.0F, true)).m30);
		double expected = version == GameVersion.V26_4_1 ? -4.5 / 16.0 : -4.0 / 16.0;
		check(Math.abs(hand - expected) < PRECISION, "in " + version.id() + ", a slim hand should be at " + expected + ", but was at " + hand);
	}

	/** A drawn bow in first person is a fifth longer along another side in 1.7.10. */
	private static void checkBow(final ClientGameTestContext context, final GameVersion version, final List<Place> table) {
		Place vanilla = find(table, "first", GameVersion.VANILLA, "bow");
		Place place = find(table, "first", version, "bow");
		double difference = context.computeOnClient(client -> {
			ItemStack bow = place.stack();
			Settings.chooseNow(Features.FIRST_PERSON_ITEMS, GameVersion.VANILLA);
			Matrix4f before = inUse(client, bow, 0.0F);
			Settings.chooseNow(Features.FIRST_PERSON_ITEMS, version);
			Matrix4f after = inUse(client, bow, 0.0F);
			Matrix4f stretch = ModelView.of(() -> GlStateManager.scale(1.0F, 1.0F, 1.2F));
			Matrix4f older = ModelView.of(() -> {
				GlStateManager.rotate(-335.0F, 0.0F, 0.0F, 1.0F);
				GlStateManager.rotate(-50.0F, 0.0F, 1.0F, 0.0F);
				GlStateManager.translate(0.0F, 0.5F, 0.0F);
				GlStateManager.scale(1.0F, 1.0F, 1.2F);
				GlStateManager.translate(0.0F, -0.5F, 0.0F);
				GlStateManager.rotate(50.0F, 0.0F, 1.0F, 0.0F);
				GlStateManager.rotate(335.0F, 0.0F, 0.0F, 1.0F);
			});
			Matrix4f arm = ModelView.multiply(before, ModelView.undo(ModelView.multiply(stretch, vanilla.matrix)));
			return ModelView.difference(after, ModelView.multiply(arm, version == GameVersion.V1_7_10 ? older : stretch, place.matrix));
		});
		LOGGER.info("In {}, a drawn bow is {} from what is expected", version.id(), difference);
		check(difference < PRECISION, "in " + version.id() + ", a drawn bow is held at the wrong place, by " + difference);
	}

	/** Where {@code stack} is in first person while the player uses it and is at {@code swing} of a swing. */
	private static Matrix4f inUse(final Minecraft client, final ItemStack stack, final float swing) {
		EntityPlayerSP player = client.thePlayer;
		player.prevRotationPitch = player.rotationPitch;
		player.prevRotationYaw = player.rotationYaw;
		player.renderArmPitch = player.rotationPitch;
		player.prevRenderArmPitch = player.rotationPitch;
		player.renderArmYaw = player.rotationYaw;
		player.prevRenderArmYaw = player.rotationYaw;
		float previousSwing = player.prevSwingProgress;
		float currentSwing = player.swingProgress;
		player.prevSwingProgress = swing;
		player.swingProgress = swing;
		player.setItemInUse(stack, stack.getMaxItemUseDuration() - DRAWN);
		ItemRenderer renderer = new ItemRenderer(client);
		Internals.set(renderer, ItemRenderer.class, "itemToRender", stack);
		Internals.set(renderer, ItemRenderer.class, "prevEquippedProgress", 1.0F);
		Internals.set(renderer, ItemRenderer.class, "equippedProgress", 1.0F);
		Matrix4f place = only(DrawnItems.of(() -> renderer.renderItemInFirstPerson(1.0F))).place;
		player.clearItemInUse();
		player.prevSwingProgress = previousSwing;
		player.swingProgress = currentSwing;
		return place;
	}

	/** The item of a sneaking player slides along the arm in 1.8.9, and stays in the hand in the newer game. */
	private static void checkSneakingHand(final ClientGameTestContext context, final List<Place> table) {
		Place stone = find(table, "third", GameVersion.VANILLA, "stone");
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.SNEAK_HELD_ITEM, version);
			double difference = context.computeOnClient(client -> {
				EntityOtherPlayerMP player = otherPlayer(client);
				player.setSneaking(true);
				Matrix4f drawn = thirdPerson(client, player, stone.stack());
				Matrix4f arm = arm(renderer(client, player).getMainModel());
				Matrix4f hand = hand();
				Matrix4f slide = ModelView.of(() -> GlStateManager.translate(0.0F, 0.203125F, 0.0F));
				Matrix4f drop = ModelView.of(() -> GlStateManager.translate(0.0F, 0.2F, 0.0F));
				Matrix4f expected = version == GameVersion.VANILLA ? ModelView.multiply(hand, slide, ModelView.undo(hand), stone.matrix)
						: ModelView.multiply(ModelView.undo(arm), drop, arm, stone.matrix);
				return ModelView.difference(drawn, expected);
			});
			LOGGER.info("In {}, the item of a sneaking player is {} from what is expected", version.id(), difference);
			check(difference < PRECISION, "in " + version.id() + ", a sneaking player holds an item at the wrong place, by " + difference);
		}
		Settings.choose(context, Features.SNEAK_HELD_ITEM, GameVersion.VANILLA);
	}

	/** How much higher than in 1.8.9 the player and others are drawn while they sneak. */
	private static void checkSneakingBody(final ClientGameTestContext context) {
		for (boolean sneaking : new boolean[] {false, true}) {
			for (boolean own : new boolean[] {true, false}) {
				double older = heightOf(context, own, sneaking, GameVersion.V1_7_10) - heightOf(context, own, sneaking, GameVersion.VANILLA);
				double newer = heightOf(context, own, sneaking, GameVersion.V26_4_1) - heightOf(context, own, sneaking, GameVersion.VANILLA);
				String player = (sneaking ? "a sneaking" : "a standing") + (own ? " own player" : " other player");
				LOGGER.info("{} is drawn {} higher in 1.7.10 and {} in 26.4.1", player, older, newer);
				check(Math.abs(older - (sneaking ? 0.1875 : 0.0)) < PRECISION, "in 1.7.10, " + player + " was drawn " + older + " higher");
				check(Math.abs(newer - (sneaking && own ? -0.125 : 0.0)) < PRECISION, "in 26.4.1, " + player + " was drawn " + newer + " higher");
			}
		}
	}

	private static double heightOf(final ClientGameTestContext context, final boolean own, final boolean sneaking,
			final GameVersion version) {
		Settings.choose(context, Features.OWN_SNEAK_OFFSET, version);
		double height = context.computeOnClient(client -> {
			AbstractClientPlayer player = own ? client.thePlayer : otherPlayer(client);
			boolean sneaked = client.thePlayer.movementInput.sneak;
			if (own) {
				client.thePlayer.movementInput.sneak = sneaking;
			} else {
				player.setSneaking(sneaking);
			}
			ItemStack held = player.getHeldItem();
			player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Blocks.stone));
			client.getRenderManager().livingPlayer = client.thePlayer;
			double y = only(DrawnItems.of(() -> renderer(client, player).doRender(player, 0.0, 0.0, 0.0, 0.0F, 1.0F))).place.m31;
			player.inventory.setInventorySlotContents(player.inventory.currentItem, held);
			client.thePlayer.movementInput.sneak = sneaked;
			return y;
		});
		Settings.choose(context, Features.OWN_SNEAK_OFFSET, GameVersion.VANILLA);
		return height;
	}

	/** In 1.7.10 the arm swung while the item in it was in use. */
	private static void checkSwing(final ClientGameTestContext context, final List<Place> table) {
		for (Item item : new Item[] {Items.diamond_sword, Items.bow, Items.apple}) {
			Place place = find(table, "first", GameVersion.VANILLA, item.getRegistryName().replace("minecraft:", ""));
			double[] differences = context.computeOnClient(client -> {
				ItemStack stack = new ItemStack(item);
				Matrix4f rest = inUse(client, stack, 0.0F);
				Matrix4f swung = inUse(client, stack, 0.5F);
				Settings.chooseNow(Features.SWING_WHILE_USING, GameVersion.V1_7_10);
				Matrix4f older = inUse(client, stack, 0.5F);
				Settings.chooseNow(Features.SWING_WHILE_USING, GameVersion.VANILLA);
				Matrix4f arm = swing(client, 0.0F);
				Matrix4f swinging = swing(client, 0.5F);
				// Food is moved to the mouth before the arm swings, a sword and a bow are turned after it.
				Matrix4f expected = item == Items.apple
						? ModelView.multiply(rest, ModelView.undo(place.matrix), ModelView.undo(arm), swinging, place.matrix)
						: ModelView.multiply(swinging, ModelView.undo(arm), rest);
				return new double[] {ModelView.difference(rest, swung), ModelView.difference(older, expected),
						ModelView.difference(older, rest)};
			});
			LOGGER.info("Swinging while using {} moves it by {} in 1.8.9 and by {} in 1.7.10, {} from what is expected", place.item,
					differences[0], differences[2], differences[1]);
			check(differences[0] < PRECISION, "in 1.8.9, a used " + place.item + " should not swing");
			check(differences[1] < PRECISION && differences[2] > 0.1, "in 1.7.10, a used " + place.item + " should swing, but was "
					+ differences[1] + " from there");
		}
	}

	private static Matrix4f swing(final Minecraft client, final float progress) {
		return ModelView.of(() -> Internals.call(SWING_ARM, client.getItemRenderer(), 0.0F, progress));
	}

	/** Which changes of the held item let the hand go down. */
	private static void checkHandUp(final ClientGameTestContext context) {
		ItemStack stone = new ItemStack(Blocks.stone);
		ItemStack named = new ItemStack(Blocks.stone).setStackDisplayName("stone");
		ItemStack sword = new ItemStack(Items.diamond_sword);
		ItemStack worn = new ItemStack(Items.diamond_sword, 1, 1);
		ItemStack enchanted = new ItemStack(Items.diamond_sword, 1, 1);
		enchanted.addEnchantment(Enchantment.unbreaking, 1);
		checkHandUp(context, "the count", stone, new ItemStack(Blocks.stone, 2), true, false);
		checkHandUp(context, "the name", stone, named, true, false);
		checkHandUp(context, "the wear", sword, worn, false, true);
		checkHandUp(context, "the enchantments", worn, enchanted, true, false);
		checkHandUp(context, "the wear and the enchantments", sword, enchanted, false, false);
		checkHandUp(context, "the item", stone, new ItemStack(Blocks.dirt), false, false);
		checkHandUp(context, "the kind of stone", stone, new ItemStack(Blocks.stone, 1, 1), false, false);
	}

	private static void checkHandUp(final ClientGameTestContext context, final String change, final ItemStack before, final ItemStack after,
			final boolean staysOlder, final boolean staysNewer) {
		check(!staysUp(context, null, before, after), "in 1.8.9, the hand should go down when " + change + " changes");
		check(staysUp(context, null, before, before.copy()), "in 1.8.9, the hand should stay up when nothing changes");
		check(staysUp(context, Features.HELD_COUNT, before, after) == staysOlder, "in 1.7.10, the hand should " + (staysOlder ? "stay up"
				: "go down") + " when " + change + " changes");
		check(staysUp(context, Features.HELD_WEAR, before, after) == staysNewer, "in 26.4.1, the hand should " + (staysNewer ? "stay up"
				: "go down") + " when " + change + " changes");
	}

	/** Whether the hand stays up when {@code after} replaces {@code before}, with the other version of {@code feature}. */
	private static boolean staysUp(final ClientGameTestContext context, final Feature feature, final ItemStack before,
			final ItemStack after) {
		return context.computeOnClient(client -> {
			if (feature != null) {
				Settings.chooseNow(feature, feature == Features.HELD_COUNT ? GameVersion.V1_7_10 : GameVersion.V26_4_1);
			}
			EntityPlayerSP player = client.thePlayer;
			ItemStack held = player.getHeldItem();
			player.inventory.setInventorySlotContents(player.inventory.currentItem, after);
			ItemRenderer renderer = new ItemRenderer(client);
			Internals.set(renderer, ItemRenderer.class, "itemToRender", before);
			Internals.set(renderer, ItemRenderer.class, "equippedItemSlot", player.inventory.currentItem);
			Internals.set(renderer, ItemRenderer.class, "equippedProgress", 1.0F);
			renderer.updateEquippedItem();
			float progress = (Float) Internals.get(renderer, ItemRenderer.class, "equippedProgress");
			Object shown = Internals.get(renderer, ItemRenderer.class, "itemToRender");
			player.inventory.setInventorySlotContents(player.inventory.currentItem, held);
			if (feature != null) {
				Settings.chooseNow(feature, GameVersion.VANILLA);
			}
			boolean staysUp = progress == 1.0F;
			check(staysUp || Math.abs(progress - 0.6F) < PRECISION, "the hand was at " + progress);
			check(shown == (staysUp && !ItemStack.areItemStacksEqual(before, after) ? after : before), "the hand shows the wrong item");
			return staysUp;
		});
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		for (String item : new String[] {"diamond_sword", "furnace", "bow"}) {
			context.runCommand("replaceitem entity @p slot.hotbar.0 " + item);
			context.waitFor("the player to hold " + item, client -> client.thePlayer.getHeldItem() != null
					&& client.thePlayer.getHeldItem().getItem() == Item.getByNameOrId(item));
			context.waitTicks(10);
			for (int view = 0; view < 2; view++) {
				int perspective = view * 2;
				context.runOnClient(client -> client.gameSettings.thirdPersonView = perspective);
				for (GameVersion version : GameVersion.values()) {
					chooseHeldItems(context, version);
					context.takeScreenshot("version-held-" + item + (view == 0 ? "-first-" : "-third-") + version.id());
				}
			}
			context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		}
		chooseHeldItems(context, GameVersion.VANILLA);
	}

	/** The way from the raised arm to where 1.8.9 and 1.7.10 hold an item. */
	private static Matrix4f hand() {
		return ModelView.of(() -> GlStateManager.translate(-0.0625F, 0.4375F, 0.0625F));
	}

	private static EntityOtherPlayerMP otherPlayer(final Minecraft client) {
		return new EntityOtherPlayerMP(client.theWorld, new GameProfile(new UUID(0L, 1L), "Other"));
	}

	private static Place find(final List<Place> table, final String view, final GameVersion version, final String item) {
		return table.stream().filter(place -> place.view.equals(view) && place.version.equals(version.id()) && place.item.equals(item))
				.findFirst().orElseThrow(() -> new AssertionError("no place for " + item + " in " + version.id()));
	}

	private static List<Place> table() {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(VersionHeldItemsGameTest.class.getResourceAsStream(TABLE),
				StandardCharsets.UTF_8))) {
			return reader.lines().map(Place::new).collect(Collectors.toList());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Where a version holds an item: the view, the version, the item, and the first three rows of the matrix. */
	private static final class Place {
		private static final int FIRST_ELEMENT = 3;

		private final String view;
		private final String version;
		private final String item;
		private final Matrix4f matrix = new Matrix4f();

		private Place(final String line) {
			String[] words = line.split(" ");
			this.view = words[0];
			this.version = words[1];
			this.item = words[2];
			float[] rows = new float[words.length - FIRST_ELEMENT];
			for (int i = 0; i < rows.length; i++) {
				rows[i] = Float.parseFloat(words[i + FIRST_ELEMENT]);
			}
			this.matrix.m00 = rows[0];
			this.matrix.m10 = rows[1];
			this.matrix.m20 = rows[2];
			this.matrix.m30 = rows[3];
			this.matrix.m01 = rows[4];
			this.matrix.m11 = rows[5];
			this.matrix.m21 = rows[6];
			this.matrix.m31 = rows[7];
			this.matrix.m02 = rows[8];
			this.matrix.m12 = rows[9];
			this.matrix.m22 = rows[10];
			this.matrix.m32 = rows[11];
		}

		private ItemStack stack() {
			return new ItemStack(Item.getByNameOrId(this.item));
		}
	}
}
