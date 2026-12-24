package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hand.DrawnHand;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import javax.vecmath.Matrix4f;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockBeacon;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockDragonEgg;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFurnace;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;

/**
 * Where newer and older versions hold items, for {@link Features#FIRST_PERSON_ITEMS} and {@link Features#THIRD_PERSON_ITEMS}.
 *
 * <p>1.8.9 places an item by the display transform of its model, after the arm's own transform. The newer game does so
 * too, but its transforms are for a frame that is turned another way: in first person it leaves out the arm's turn of
 * 45 degrees and scale of 0.4, and in third person it turns the hand's frame. 1.7.10 had no such transforms, its code
 * drew flat items, tools, and blocks at fixed places. Here both are converted into 1.8.9's frame. Each replaces one of
 * vanilla's transforms, so that a resource pack that changes the transform of an item keeps its change.
 *
 * <p>The items that are missing here are held alike, except for skulls and banners, which keep 1.8.9's places.
 */
public final class HeldItems {
	private static final float PIXEL = 1.0F / 16.0F;
	/** The scale that every model is drawn with, and the one in the hand that undoes it. */
	private static final float MODEL_SCALE = 0.5F;
	private static final float HAND_SCALE = 1.0F / MODEL_SCALE;
	private static final float ARM_SCALE = 0.4F;
	private static final float ARM_TURN = 45.0F;

	/** Vanilla's transforms in first person; most blocks have none. */
	private static final Matrix4f FLAT_FIRST = vanilla(0, -135, 25, 0, 4, 2, 1.7F);
	private static final Matrix4f ROD_FIRST = vanilla(0, 45, 25, 0, 4, 2, 1.7F);
	private static final Matrix4f GATE_FIRST = vanilla(0, 90, 0, 0, 0, 0, 1);
	private static final Matrix4f TRAPDOOR_FIRST = vanilla(0, 0, 0, 0, 5, 0, 1);
	private static final Matrix4f CARPET_FIRST = vanilla(0, 0, 0, 0, 5.25F, 0, 1);
	private static final Matrix4f NONE = new Pose().matrix();

	/** And in third person, where some flat items are held a little further back than the rest. */
	private static final Matrix4f FLAT_THIRD = vanilla(-90, 0, 0, 0, 1, -3, 0.55F);
	private static final Matrix4f FLAT_THIRD_2_5 = vanilla(-90, 0, 0, 0, 1, -2.5F, 0.55F);
	private static final Matrix4f FLAT_THIRD_2_25 = vanilla(-90, 0, 0, 0, 1, -2.25F, 0.55F);
	private static final Matrix4f FLAT_THIRD_2 = vanilla(-90, 0, 0, 0, 1, -2, 0.55F);
	private static final Matrix4f TOOL_THIRD = vanilla(0, 90, -35, 0, 1.25F, -3.5F, 0.85F);
	private static final Matrix4f BLAZE_ROD_THIRD = vanilla(0, 90, -35, 0, 0.75F, -3.5F, 0.85F);
	private static final Matrix4f ROD_THIRD = vanilla(180, 90, -35, 0, 0, -3.5F, 0.85F);
	private static final Matrix4f BOW_THIRD = vanilla(5, 80, -45, 0.75F, 0, 0.25F, 1);
	private static final Matrix4f BLOCK_THIRD = vanilla(10, -45, 170, 0, 1.5F, -2.75F, 0.375F);
	private static final Matrix4f FENCE_THIRD = vanilla(0, 0, 180, 0, 1.5F, -2.75F, 0.375F);
	private static final Matrix4f GATE_THIRD = vanilla(0, -90, 170, 0, 1.5F, -2.75F, 0.375F);
	private static final Matrix4f ANVIL_THIRD = vanilla(10, -45, 170, 0.25F, 1.5F, -2.5F, 0.375F);
	private static final Matrix4f BUTTON_THIRD = vanilla(10, -45, 170, 0, 1, -1.75F, 0.375F);
	private static final Matrix4f THIN_BLOCK_THIRD = vanilla(10, -45, 170, 0, 0.25F, -2.75F, 0.375F);

	private static final Predicate<ItemStack> ANY = stack -> true;
	private static final Predicate<ItemStack> CHESTS = blocks(BlockChest.class, BlockEnderChest.class);
	/** Blocks with a front to the north, which includes chests, because the game turns them around before it draws them. */
	private static final Predicate<ItemStack> FRONTS = blocks(BlockFurnace.class, BlockDispenser.class, BlockPumpkin.class).or(CHESTS);
	private static final Predicate<ItemStack> PLATES = blocks(BlockBasePressurePlate.class);
	private static final Predicate<ItemStack> TRAPDOORS = blocks(BlockTrapDoor.class);
	/** 1.7.10 turned most blocks by another 90 degrees than the models of 1.8.9 are turned, but not these. */
	private static final Predicate<ItemStack> NOT_TURNED_1_7_10 =
			blocks(BlockFence.class, BlockAnvil.class, BlockCactus.class, BlockBeacon.class, BlockDragonEgg.class);

	private static final Predicate<ItemStack> STAIRS = blocks(BlockStairs.class);
	private static final Predicate<ItemStack> TOOLS =
			stack -> stack.getItem().isFull3D() || stack.getItem() instanceof ItemFishingRod || stack.getItem() instanceof ItemBow;
	private static final float HALF_TURN = 180.0F;

	/** How far the middle of 1.8.9's pressure plates in the hand is above that of the newer ones, which lie on the ground. */
	private static final float PLATE_RISE = 7.5F * PIXEL * MODEL_SCALE;

	private static final List<Rule> FIRST_PERSON_26_4_1 = Arrays.asList(
			new Rule(ANY, ROD_FIRST, newerFirst(0, 90, 25, 0, 1.6F, 0.8F, 0.68F)),
			new Rule(ANY, GATE_FIRST, newerFirst(0, 45, 0, 0, 0, 0, 0.4F)),
			new Rule(ANY, TRAPDOOR_FIRST, newerFirst(0, 45, 0, 0, 4.2F, 0, 0.4F)),
			new Rule(FRONTS, NONE, newerFirst(0, 135, 0, 0, 0, 0, 0.4F)),
			new Rule(PLATES, NONE, newerFirst(0, 45, 0, 0, 4.2F, 0, 0.4F).translate(0.0F, -PLATE_RISE, 0.0F)));

	/** Thin blocks sat at the bottom of their block's space, except trapdoors, in its middle. */
	private static final List<Rule> FIRST_PERSON_1_7_10 = Arrays.asList(
			new Rule(ANY, FLAT_FIRST, inHand(sprite(new Pose()))),
			new Rule(ANY, ROD_FIRST, inHand(sprite(new Pose().rotateY(180.0F)))),
			new Rule(FRONTS, NONE, inHand(new Pose().rotateY(-90.0F))),
			new Rule(NOT_TURNED_1_7_10.negate(), NONE, inHand(new Pose().rotateY(90.0F))),
			new Rule(TRAPDOORS, TRAPDOOR_FIRST, inHand(new Pose().rotateY(90.0F).translate(0.0F, 6.5F * PIXEL, 0.0F))),
			new Rule(ANY, TRAPDOOR_FIRST, inHand(new Pose().rotateY(90.0F))),
			new Rule(ANY, CARPET_FIRST, inHand(new Pose().rotateY(90.0F))));

	private static final Pose NEWER_FLAT = newerThird(0, 0, 0, 0, 3, 1, 0.55F);
	private static final Pose NEWER_BLOCK = newerThird(75, 45, 0, 0, 2.5F, 0, 0.375F);
	private static final Pose NEWER_THIN_BLOCK = newerThird(75, 45, 0, 0, 2.5F, 2, 0.375F);
	private static final List<Rule> THIRD_PERSON_26_4_1 = Arrays.asList(
			new Rule(ANY, FLAT_THIRD, NEWER_FLAT),
			new Rule(ANY, FLAT_THIRD_2_5, NEWER_FLAT),
			new Rule(ANY, FLAT_THIRD_2_25, NEWER_FLAT),
			new Rule(ANY, FLAT_THIRD_2, NEWER_FLAT),
			new Rule(ANY, ROD_THIRD, newerThird(0, 90, 55, 0, 4, 2.5F, 0.85F)),
			new Rule(ANY, BOW_THIRD, newerThird(-80, 260, -40, -1, -2, 2.5F, 0.9F)),
			new Rule(ANY, BLAZE_ROD_THIRD, newerThird(0, -90, 55, 0, 4, 0.5F, 0.85F)),
			new Rule(ANY, FENCE_THIRD, NEWER_BLOCK),
			new Rule(ANY, GATE_THIRD, NEWER_BLOCK),
			new Rule(ANY, ANVIL_THIRD, NEWER_BLOCK),
			new Rule(ANY, BUTTON_THIRD, NEWER_BLOCK),
			new Rule(ANY, THIN_BLOCK_THIRD, NEWER_THIN_BLOCK),
			new Rule(PLATES, BLOCK_THIRD, newerThird(75, 45, 0, 0, 2.5F, 2, 0.375F).translate(0.0F, -PLATE_RISE, 0.0F)),
			new Rule(ANY, BLOCK_THIRD, NEWER_BLOCK),
			// Chests have their front to the south, and 1.8.9 turns them around before it draws them.
			new Rule(CHESTS, NONE, chest(newerThird(75, 315, 0, 0, 2.5F, 0, 0.375F).rotateY(180.0F))));

	private static final Pose OLDER_FLAT = inHand(flat());
	private static final List<Rule> THIRD_PERSON_1_7_10 = Arrays.asList(
			new Rule(ANY, FLAT_THIRD, OLDER_FLAT),
			new Rule(ANY, FLAT_THIRD_2_5, OLDER_FLAT),
			new Rule(ANY, FLAT_THIRD_2_25, OLDER_FLAT),
			new Rule(ANY, FLAT_THIRD_2, OLDER_FLAT),
			new Rule(ANY, BLAZE_ROD_THIRD, OLDER_FLAT),
			new Rule(ANY, TOOL_THIRD, inHand(tool(new Pose()))),
			new Rule(ANY, ROD_THIRD, inHand(tool(new Pose().rotateZ(180.0F).translate(0.0F, -0.125F, 0.0F)))),
			new Rule(ANY, BOW_THIRD, inHand(bow())),
			new Rule(NOT_TURNED_1_7_10, BLOCK_THIRD, inHand(block(0.0F))),
			new Rule(FRONTS, BLOCK_THIRD, inHand(block(-90.0F))),
			new Rule(ANY, BLOCK_THIRD, inHand(block(90.0F))),
			new Rule(ANY, FENCE_THIRD, inHand(block(0.0F))),
			new Rule(ANY, ANVIL_THIRD, inHand(block(0.0F))),
			new Rule(ANY, GATE_THIRD, inHand(block(90.0F))),
			new Rule(ANY, BUTTON_THIRD, inHand(block(90.0F))),
			new Rule(TRAPDOORS, THIN_BLOCK_THIRD, inHand(block(90.0F).translate(0.0F, 6.5F * PIXEL, 0.0F))),
			new Rule(ANY, THIN_BLOCK_THIRD, inHand(block(90.0F))),
			new Rule(CHESTS, NONE, chest(inHand(block(-90.0F)))));

	private HeldItems() {
	}

	/**
	 * Applies the transform of {@code model} for {@code view}, or the one that the version chosen for held items has instead.
	 *
	 * @return the model to draw
	 */
	public static IBakedModel place(final ItemStack stack, final IBakedModel model, final TransformType view) {
		List<Rule> rules = rules(view);
		if (!rules.isEmpty()) {
			ModelPlace vanilla = ModelPlace.of(model, view);
			for (Rule rule : rules) {
				if (vanilla.is(rule.vanilla) && rule.items.test(stack)) {
					ForgeHooksClient.multiplyCurrentGlMatrix(rule.place);
					return vanilla.model;
				}
			}
		}
		return ForgeHooksClient.handleCameraTransforms(model, view);
	}

	/**
	 * Undoes the mirroring of what a left hand holds, after {@link #place}. The newer game then holds most items like in the
	 * right hand, seen in a mirror, but turns some around, so that a sword still points forwards.
	 */
	public static void unmirror(final ItemStack stack, final IBakedModel model, final TransformType view) {
		if (DrawnHand.isLeft() && (view == TransformType.FIRST_PERSON || view == TransformType.THIRD_PERSON)) {
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
			GlStateManager.rotate(leftTurn(stack, model, view), 0.0F, 1.0F, 0.0F);
		}
	}

	private static float leftTurn(final ItemStack stack, final IBakedModel model, final TransformType view) {
		if (TOOLS.test(stack)) {
			return HALF_TURN;
		}
		if (view == TransformType.THIRD_PERSON) {
			return STAIRS.test(stack) ? HALF_TURN : 0.0F;
		}
		if (!model.isGui3d() || model.isBuiltInRenderer()) {
			return 0.0F;
		}
		return FRONTS.test(stack) && VersionRules.client(Features.FIRST_PERSON_ITEMS) == GameVersion.V26_4_1 ? HALF_TURN + 90.0F : HALF_TURN;
	}

	private static List<Rule> rules(final TransformType view) {
		if (view == TransformType.FIRST_PERSON) {
			GameVersion version = VersionRules.client(Features.FIRST_PERSON_ITEMS);
			return version == GameVersion.V26_4_1 ? FIRST_PERSON_26_4_1
					: version == GameVersion.V1_7_10 ? FIRST_PERSON_1_7_10 : Collections.emptyList();
		}
		if (view == TransformType.THIRD_PERSON) {
			GameVersion version = VersionRules.client(Features.THIRD_PERSON_ITEMS);
			return version == GameVersion.V26_4_1 ? THIRD_PERSON_26_4_1
					: version == GameVersion.V1_7_10 ? THIRD_PERSON_1_7_10 : Collections.emptyList();
		}
		return Collections.emptyList();
	}

	/** 1.7.10 made a drawn bow longer along its own side, not along that of the hand. */
	public static void stretchBow(final float x, final float y, final float z) {
		if (VersionRules.client(Features.FIRST_PERSON_ITEMS) == GameVersion.V1_7_10) {
			ForgeHooksClient.multiplyCurrentGlMatrix(new Pose().rotateZ(-335.0F).rotateY(-50.0F).scale(x, y, z).rotateY(50.0F).rotateZ(335.0F)
					.matrix());
		} else {
			GlStateManager.scale(x, y, z);
		}
	}

	/** 1.7.10 turned a sword that its holder blocks with, seen from outside, and not the arm. */
	public static void turnBlockingSword(final EntityLivingBase holder, final ItemStack stack) {
		if (VersionRules.client(Features.THIRD_PERSON_ITEMS) == GameVersion.V1_7_10 && holder instanceof EntityPlayer
				&& DrawnHand.useCount((EntityPlayer) holder) > 0 && stack.getItemUseAction() == EnumAction.BLOCK) {
			ForgeHooksClient.multiplyCurrentGlMatrix(new Pose().translate(0.05F, 0.0F, -0.1F).rotateY(-50.0F).rotateX(-10.0F)
					.rotateZ(-60.0F).matrix());
		}
	}

	/** In 1.7.10 a fishing rod whose bobber is out was a stick, seen from outside. */
	public static ItemStack shownInThirdPerson(final ItemStack stack, final EntityLivingBase holder) {
		return VersionRules.client(Features.THIRD_PERSON_ITEMS) == GameVersion.V1_7_10 && holder instanceof EntityPlayer
				&& DrawnHand.bobber((EntityPlayer) holder) != null ? new ItemStack(Items.stick) : stack;
	}

	/** How far an arm that blocks with a sword is turned in, in radians, instead of {@code vanilla}, while the head turns by {@code head}. */
	public static float blockingTurn(final float vanilla, final float head) {
		GameVersion version = VersionRules.client(Features.THIRD_PERSON_ITEMS);
		if (version == GameVersion.V26_4_1) {
			return vanilla + MathHelper.clamp_float(head, (float) (-Math.PI / 6.0), (float) (Math.PI / 6.0));
		}
		return version == GameVersion.V1_7_10 ? 0.0F : vanilla;
	}

	/** How far such an arm follows the head up and down, in radians. */
	public static float blockingRaise(final float head) {
		return VersionRules.client(Features.THIRD_PERSON_ITEMS) == GameVersion.V26_4_1
				? MathHelper.clamp_float(head, (float) (-Math.PI * 4.0 / 9.0), 0.43633232F) : 0.0F;
	}

	/** How far slim arms move the hand out, in pixels: 1.8.9's {@code vanilla} is one. */
	public static float slimHandOffset(final float vanilla) {
		return VersionRules.client(Features.THIRD_PERSON_ITEMS) == GameVersion.V26_4_1 ? vanilla / 2.0F : vanilla;
	}

	/** The newer game's transform, which it applies in the frame before the arm's turn and scale. */
	private static Pose newerFirst(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return inHand(newer(new Pose().scale(1.0F / ARM_SCALE).rotateY(-ARM_TURN), rotationX, rotationY, rotationZ, x, y, z, scale));
	}

	/** The newer game's transform after the hand's frame, as it turns it, in the place of 1.8.9's. */
	private static Pose newerThird(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		Pose hand = new Pose().undo(hand()).rotateX(-90.0F).rotateY(180.0F).translate(PIXEL, 2.0F * PIXEL, -10.0F * PIXEL);
		return inHand(newer(hand, rotationX, rotationY, rotationZ, x, y, z, scale));
	}

	private static Pose newer(final Pose before, final float rotationX, final float rotationY, final float rotationZ, final float x,
			final float y, final float z, final float scale) {
		return before.translate(x * PIXEL, y * PIXEL, z * PIXEL).rotateX(rotationX).rotateY(rotationY).rotateZ(rotationZ).scale(scale);
	}

	/** The way from the arm to where 1.8.9 and 1.7.10 hold an item. */
	private static Pose hand() {
		return new Pose().translate(-PIXEL, 7.0F * PIXEL, PIXEL);
	}

	/** What a display transform has to be for {@code place} to come out between the two scales it is applied between. */
	private static Pose inHand(final Pose place) {
		return new Pose().scale(1.0F / HAND_SCALE).multiply(place.matrix()).scale(1.0F / MODEL_SCALE);
	}

	/** Undoes the place that 1.8.9's code gives chests in third person, because their models have no transform. */
	private static Pose chest(final Pose place) {
		return new Pose().scale(1.0F / HAND_SCALE).undo(block(0.0F)).scale(HAND_SCALE).multiply(place.matrix());
	}

	/** Appends the place of 1.7.10's sprite of a flat item, and the way from 1.8.9's model to it. */
	private static Pose sprite(final Pose before) {
		return before.translate(0.0F, -0.3F, 0.0F).scale(1.5F).rotateY(50.0F).rotateZ(335.0F).translate(-0.9375F, -PIXEL, 0.0F)
				.translate(1.0F, 0.0F, 7.5F * PIXEL).rotateY(180.0F).translate(0.5F, 0.5F, 0.5F);
	}

	/** Where 1.7.10 drew items seen from outside: flat ones, tools, bows, and blocks. */
	private static Pose flat() {
		return sprite(new Pose().translate(0.25F, 0.1875F, -0.1875F).scale(0.375F).rotateZ(60.0F).rotateX(-90.0F).rotateZ(20.0F));
	}

	private static Pose tool(final Pose before) {
		return mirrored(before.translate(0.0F, 0.1875F, 0.0F));
	}

	private static Pose bow() {
		return mirrored(new Pose().translate(0.0F, 0.125F, 0.3125F).rotateY(-20.0F));
	}

	/**
	 * Appends the turn of a tool or a bow, which 1.7.10 drew mirrored. Its sprite looks the same mirrored front to back, so
	 * the mirroring is undone there, which leaves a turn.
	 */
	private static Pose mirrored(final Pose before) {
		return sprite(before.scale(0.625F, -0.625F, 0.625F).rotateX(-100.0F).rotateY(45.0F)).scale(1.0F, 1.0F, -1.0F);
	}

	private static Pose block(final float turn) {
		return new Pose().translate(0.0F, 0.1875F, -0.3125F).rotateX(20.0F).rotateY(45.0F).scale(-0.375F, -0.375F, 0.375F)
				.rotateY(turn);
	}

	@SafeVarargs
	private static Predicate<ItemStack> blocks(final Class<? extends Block>... classes) {
		return stack -> Arrays.stream(classes).anyMatch(type -> type.isInstance(Block.getBlockFromItem(stack.getItem())));
	}

	private static Matrix4f vanilla(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return ModelPlace.transform(rotationX, rotationY, rotationZ, x * PIXEL, y * PIXEL, z * PIXEL, scale, scale, scale);
	}

	/** Which items, among those with vanilla's transform {@code vanilla}, are held at {@code place}. */
	private static final class Rule {
		private final Predicate<ItemStack> items;
		private final Matrix4f vanilla;
		private final Matrix4f place;

		private Rule(final Predicate<ItemStack> items, final Matrix4f vanilla, final Pose place) {
			this.items = items;
			this.vanilla = vanilla;
			this.place = place.matrix();
		}
	}
}
