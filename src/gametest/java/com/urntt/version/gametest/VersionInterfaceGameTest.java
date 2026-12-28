package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.urntt.version.client.hud.EffectIcons;
import com.urntt.version.client.hud.InventoryEffects;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import com.urntt.version.gametest.DrawnVertices.Batch;
import com.urntt.version.gametest.DrawnVertices.Vertex;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.GuiIngameForge;

/** What the HUD and the inventory draw and write. */
final class VersionInterfaceGameTest implements ClientGameTest {
	private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
	private static final int HEIGHT = 240;
	private static final int NO_MOUSE = -1000;
	private static final int TEXTURE_SIZE = 256;
	/** In a dark part of the flash. */
	private static final int TICKS_AFTER_DAMAGE = 13;
	/** The modifier that weapons of 1.8.9 have. */
	private static final UUID WEAPON_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("gamerule naturalRegeneration false");
		checkEffectIcons(context);
		checkEffectList(context);
		checkCompactList(context);
		checkDurability(context);
		checkTooltips(context);
		checkHunger(context);
		checkCrosshair(context);
		checkChat(context);
		checkPlayerList(context);
		checkHearts(context);
		takeScreenshots(context);
		context.leaveWorld();
	}

	/** Speed, a beacon's Strength, Hunger, and Weakness without particles. */
	private static void addEffects(final EntityPlayerSP player) {
		player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 600, 1));
		player.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 1200, 0, true, true));
		player.addPotionEffect(new PotionEffect(Potion.hunger.id, 100, 0));
		player.addPotionEffect(new PotionEffect(Potion.weakness.id, 72_000, 0, false, false));
	}

	private static void removeEffects(final EntityPlayerSP player) {
		new ArrayList<>(player.getActivePotionEffects()).forEach(effect -> player.removePotionEffectClient(effect.getPotionID()));
	}

	/** What {@code draw} answers while the player has {@link #addEffects these effects} and sees {@code screen}. */
	private static <T> T withEffects(final Minecraft client, final GuiScreen screen, final Function<Minecraft, T> draw) {
		GuiScreen before = client.currentScreen;
		addEffects(client.thePlayer);
		client.currentScreen = screen;
		try {
			return draw.apply(client);
		} finally {
			client.currentScreen = before;
			removeEffects(client.thePlayer);
		}
	}

	private static List<Quad> drawHud(final Minecraft client) {
		return quads(() -> client.ingameGUI.renderGameOverlay(1.0F));
	}

	private static void checkEffectIcons(final ClientGameTestContext context) {
		check(effectIcons(context, 0).isEmpty(), "1.8.9's HUD should not show effects");
		Settings.choose(context, Features.HUD_EFFECTS, GameVersion.V26_4_1);
		// From the right: the beacon's effect, then the one that lasts longer. Hunger is in the second row and blinks.
		List<String> expected = Arrays.asList("ambient frame at 25, 1, 24 wide", "icon 4 at 22, 4, 100%", "frame at 50, 1, 24 wide",
				"icon 0 at 47, 4, 100%", "frame at 25, 27, 24 wide", "icon 9 at 22, 30, 62%");
		check(effectIcons(context, 0).equals(expected), "the HUD should show " + expected);
		// 26.4.1's list needs 32 pixels to the right of the inventory; without them, the icons stay.
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.V26_4_1);
		check(effectIcons(context, 320).isEmpty(), "the HUD should show no icons next to the inventory's list");
		check(effectIcons(context, 240).equals(expected), "the HUD should show icons behind an inventory without room for a list");
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.VANILLA);
		check(effectIcons(context, 240).isEmpty(), "the HUD should show no icons next to 1.8.9's list, which needs no room");
		Settings.choose(context, Features.HUD_EFFECTS, GameVersion.VANILLA);
	}

	/** The icons and their frames, by how far they are from the right, behind an inventory if {@code width} is not 0. */
	private static List<String> effectIcons(final ClientGameTestContext context, final int width) {
		List<String> icons = context.computeOnClient(client -> withEffects(client, width == 0 ? null : inventory(client, width), player -> {
			int right = new ScaledResolution(client).getScaledWidth();
			return drawHud(client).stream().map(quad -> {
				if (quad.isFrom(client, EffectIcons.FRAME) || quad.isFrom(client, EffectIcons.AMBIENT_FRAME)) {
					return (quad.isFrom(client, EffectIcons.FRAME) ? "" : "ambient ") + "frame at " + (right - quad.left) + ", " + quad.top
							+ ", " + (quad.right - quad.left) + " wide";
				}
				return quad.isFrom(client, INVENTORY) ? "icon " + (quad.u / 18 + (quad.v - 198) / 18 * 8) + " at " + (right - quad.left) + ", "
						+ quad.top + ", " + (int) (quad.alpha * 100.0F) + "%" + (quad.depth < 0.0 ? ", behind its frame" : "") : "";
			}).filter(icon -> !icon.isEmpty()).collect(Collectors.toList());
		}));
		LOGGER.info("On a screen {} wide, the HUD shows {}", width, icons);
		return icons;
	}

	private static GuiInventory inventory(final Minecraft client, final int width) {
		GuiInventory screen = new GuiInventory(client.thePlayer);
		screen.setWorldAndResolution(client, width, HEIGHT);
		return screen;
	}

	private static void checkEffectList(final ClientGameTestContext context) {
		List<String> older = context.computeOnClient(client -> withEffects(client, null, player -> {
			GuiInventory screen = inventory(client, 427);
			return quads(() -> screen.drawScreen(NO_MOUSE, NO_MOUSE, 1.0F)).stream()
					.filter(quad -> quad.isFrom(client, INVENTORY) && quad.v == 166 && quad.right - quad.left == 140)
					.map(quad -> quad.left + ", " + quad.top).collect(Collectors.toList());
		}));
		LOGGER.info("In 1.8.9, the inventory lists the effects at {}", older);
		check(older.equals(Arrays.asList("61, 37", "61, 70", "61, 103", "61, 136")), "1.8.9 lists the effects at " + older);

		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.V26_4_1);
		// The effect without particles is listed too, and the beacon's comes last.
		List<String> newer = boxes(context, 427, NO_MOUSE, NO_MOUSE);
		List<String> expected = context.computeOnClient(client -> {
			FontRenderer font = client.fontRendererObj;
			return Arrays.asList("box at 303, 37, " + (39 + Math.max(font.getStringWidth("Hunger"), font.getStringWidth("00:05"))) + " wide",
					"box at 303, 70, " + (39 + font.getStringWidth("Speed II")) + " wide",
					"box at 303, 103, " + (39 + Math.max(font.getStringWidth("Weakness"), font.getStringWidth("01:00:00"))) + " wide",
					"ambient box at 303, 136, " + (39 + font.getStringWidth("Strength")) + " wide",
					"Hunger at 335, 44 in ffffff", "00:05 at 335, 53 in 808080", "Speed II at 335, 77 in ffffff", "00:30 at 335, 86 in 808080",
					"Weakness at 335, 110 in ffffff", "01:00:00 at 335, 119 in 808080", "Strength at 335, 143 in ffffff",
					"01:00 at 335, 152 in 808080");
		});
		check(newer.equals(expected), "26.4.1's list should be " + expected + ", but was " + newer);
		context.runOnClient(client -> withEffects(client, null, player -> {
			GuiInventory screen = inventory(client, 427);
			int left = (Integer) Internals.get(screen, GuiContainer.class, "guiLeft");
			check(left == 125, "26.4.1's inventory should stay in the middle, but was at " + left);
			return left;
		}));
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.VANILLA);
	}

	/** Where there is no room for text, the mouse shows it. */
	private static void checkCompactList(final ClientGameTestContext context) {
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.V26_4_1);
		List<String> small = boxes(context, 320, NO_MOUSE, NO_MOUSE);
		List<String> expected = Arrays.asList("box at 250, 37, 32 wide", "box at 250, 70, 32 wide", "box at 250, 103, 32 wide",
				"ambient box at 250, 136, 32 wide");
		check(small.equals(expected), "26.4.1's small list should be " + expected + ", but was " + small);
		List<String> pointed = boxes(context, 320, 260, 80);
		check(pointed.size() == 6 && pointed.get(4).startsWith("Speed II at") && pointed.get(5).startsWith("00:30 at"),
				"the mouse should show Speed II, but it showed " + pointed);
		List<String> narrow = boxes(context, 400, NO_MOUSE, NO_MOUSE);
		check(narrow.get(0).equals("box at 290, 37, 32 wide"), "110 pixels should be too few for text, but the list was " + narrow);
		check(boxes(context, 427, 310, 80).equals(boxes(context, 427, NO_MOUSE, NO_MOUSE)), "the mouse should show nothing if the text fits");
		check(boxes(context, 240, NO_MOUSE, NO_MOUSE).isEmpty(), "26.4.1 should not list effects without room for them");

		// 120 pixels are the least for text, of which 74 are left for the name.
		List<String> clipped = context.computeOnClient(client -> {
			client.thePlayer.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 600, 3));
			try {
				GuiInventory screen = inventory(client, 420);
				return DrawnTexts.of(() -> screen.drawScreen(310, 45, 1.0F)).stream().map(text -> text.text).collect(Collectors.toList());
			} finally {
				removeEffects(client.thePlayer);
			}
		});
		LOGGER.info("The inventory writes {}", clipped);
		check(clipped.contains("Mining Fatigue...") && clipped.contains("Mining Fatigue IV"),
				"a long name should be cut off and shown by the mouse, but the inventory wrote " + clipped);
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.VANILLA);
	}

	/** The boxes and what is written in the inventory, apart from the word above its crafting grid. */
	private static List<String> boxes(final ClientGameTestContext context, final int width, final int mouseX, final int mouseY) {
		List<String> drawn = context.computeOnClient(client -> withEffects(client, null, player -> {
			GuiInventory screen = inventory(client, width);
			List<String> boxes = new ArrayList<>();
			List<DrawnText> texts = new ArrayList<>();
			List<Quad> quads = quads(() -> texts.addAll(DrawnTexts.of(() -> screen.drawScreen(mouseX, mouseY, 1.0F))));
			for (int i = 0; i < quads.size(); i++) {
				Quad quad = quads.get(i);
				if (quad.isFrom(client, InventoryEffects.BOX) || quad.isFrom(client, InventoryEffects.AMBIENT_BOX)) {
					int last = i;
					while (quads.get(last + 1).texture == quad.texture && quads.get(last + 1).left == quads.get(last).right) {
						last++;
					}
					boxes.add((quad.isFrom(client, InventoryEffects.BOX) ? "" : "ambient ") + "box at " + quad.left + ", " + quad.top + ", "
							+ (quads.get(last).right - quad.left) + " wide");
					i = last;
				}
			}
			texts.stream().filter(text -> !text.text.equals("Crafting")).forEach(text -> boxes.add(text.toString()));
			return boxes;
		}));
		LOGGER.info("On a screen {} wide, the inventory shows {}", width, drawn);
		return drawn;
	}

	private static void checkDurability(final ClientGameTestContext context) {
		checkDurability(context, GameVersion.VANILLA, "0, 0, 0, 13 wide", "32, 64, 0, 12 wide", "128, 127, 0, 6 wide");
		checkDurability(context, GameVersion.V26_4_1, "0, 0, 0, 13 wide", "255, 254, 0, 6 wide");
	}

	private static void checkDurability(final ClientGameTestContext context, final GameVersion version, final String... expected) {
		Settings.choose(context, Features.DURABILITY_BAR, version);
		List<String> bars = context.computeOnClient(client -> {
			ItemStack sword = new ItemStack(Items.diamond_sword, 1, 781);
			return DrawnVertices.batches(() -> client.getRenderItem().renderItemOverlayIntoGUI(client.fontRendererObj, sword, 0, 0, null)).stream()
					.map(batch -> {
						int color = batch.vertices.get(0).color;
						return (color >> 16) + ", " + (color >> 8 & 0xFF) + ", " + (color & 0xFF) + ", "
								+ (int) (batch.vertices.get(2).x - batch.vertices.get(0).x) + " wide";
					}).collect(Collectors.toList());
		});
		LOGGER.info("In {}, the bar of a sword that is half worn is {}", version.id(), bars);
		check(bars.equals(Arrays.asList(expected)), "in " + version.id() + ", the bar should be " + Arrays.toString(expected) + ", but was " + bars);
		Settings.choose(context, Features.DURABILITY_BAR, GameVersion.VANILLA);
	}

	private static void checkTooltips(final ClientGameTestContext context) {
		ItemStack sword = new ItemStack(Items.diamond_sword);
		sword.addEnchantment(Enchantment.sharpness, 2);
		ItemStack hidden = with(new ItemStack(Items.diamond_sword), "{HideFlags:2}");
		ItemStack own = with(new ItemStack(Items.diamond_chestplate), "{AttributeModifiers:[{AttributeName:\"generic.knockbackResistance\","
				+ "Name:\"a\",Amount:0.25d,Operation:0,UUIDLeast:1L,UUIDMost:1L},{AttributeName:\"generic.movementSpeed\",Name:\"b\","
				+ "Amount:-0.5d,Operation:1,UUIDLeast:2L,UUIDMost:2L}]}");
		ItemStack ownSword = with(new ItemStack(Items.diamond_sword), "{AttributeModifiers:[{AttributeName:\"generic.attackDamage\","
				+ "Name:\"a\",Amount:5.0d,Operation:0,UUIDLeast:" + WEAPON_DAMAGE.getLeastSignificantBits() + "L,UUIDMost:"
				+ WEAPON_DAMAGE.getMostSignificantBits() + "L}]}");
		checkTooltip(context, sword, "Sharpness II", "", "[9]+9.5 Attack Damage");
		checkTooltip(context, new ItemStack(Items.diamond_chestplate));

		Settings.choose(context, Features.TOOLTIP_ATTRIBUTES, GameVersion.V26_4_1);
		checkTooltip(context, sword, "Sharpness II", "", "[7]When in Main Hand:", "[2] 8 Attack Damage");
		checkTooltip(context, new ItemStack(Items.diamond_hoe));
		checkTooltip(context, new ItemStack(Items.apple));
		checkTooltip(context, hidden);
		checkTooltip(context, new ItemStack(Items.diamond_chestplate), "", "[7]When on Chest:", "[9]+8 Armor");
		checkTooltip(context, new ItemStack(Items.iron_boots), "", "[7]When on Feet:", "[9]+2 Armor");
		checkTooltip(context, own, "", "[7]When equipped:", "[c]-50% Speed", "[9]+2.5 Knockback Resistance", "", "[7]When on Chest:",
				"[9]+8 Armor");
		checkTooltip(context, ownSword, "", "[7]When equipped:", "[9]+5 Attack Damage");
		checkTooltip(context, new ItemStack(new HealthyChestplate()), "", "[7]When on Chest:", "[9]+4 Max Health", "[9]+8 Armor");

		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.V26_4_1);
		Settings.choose(context, Features.WEAPONS, GameVersion.V26_4_1);
		Settings.choose(context, Features.ARMOR, GameVersion.V26_4_1);
		checkTooltip(context, sword, "Sharpness II", "", "[7]When in Main Hand:", "[2] 7 Attack Damage", "[2] 1.6 Attack Speed");
		checkTooltip(context, ownSword, "", "[7]When equipped:", "[9]+5 Attack Damage");
		check(AttackSpeeds.bonus(ownSword) == 0.0, "a sword with attributes of its own should be as fast as a hand");
		checkTooltip(context, new ItemStack(Items.iron_axe), "", "[7]When in Main Hand:", "[2] 9 Attack Damage", "[2] 0.9 Attack Speed");
		checkTooltip(context, new ItemStack(Items.stone_hoe), "", "[7]When in Main Hand:", "[2] 1 Attack Damage", "[2] 2 Attack Speed");
		checkTooltip(context, new ItemStack(Items.apple));
		checkTooltip(context, new ItemStack(Items.diamond_helmet), "", "[7]When on Head:", "[9]+3 Armor", "[9]+2 Armor Toughness");
		checkTooltip(context, new ItemStack(Items.golden_leggings), "", "[7]When on Legs:", "[9]+3 Armor");
		for (Feature feature : Arrays.asList(Features.ATTACK_COOLDOWN, Features.WEAPONS, Features.ARMOR,
				Features.TOOLTIP_ATTRIBUTES)) {
			Settings.choose(context, feature, GameVersion.VANILLA);
		}
	}

	private static ItemStack with(final ItemStack stack, final String tag) {
		try {
			stack.setTagCompound(JsonToNBT.getTagFromJson(tag));
			return stack;
		} catch (NBTException e) {
			throw new AssertionError(e);
		}
	}

	/** Checks what follows the item's name, with the last color of each line in brackets. */
	private static void checkTooltip(final ClientGameTestContext context, final ItemStack stack, final String... expected) {
		List<String> tooltip = context.computeOnClient(client -> stack.getTooltip(client.thePlayer, false)).stream().skip(1)
				.map(line -> line.indexOf('\u00a7') < 0 ? line : "[" + line.charAt(line.indexOf('\u00a7') + 1) + "]"
						+ EnumChatFormatting.getTextWithoutFormattingCodes(line)).collect(Collectors.toList());
		LOGGER.info("The tooltip of {} goes on with {}", Item.itemRegistry.getNameForObject(stack.getItem()), tooltip);
		check(tooltip.equals(Arrays.asList(expected)), "the tooltip should go on with " + Arrays.toString(expected) + ", but was " + tooltip);
	}

	private static void checkHunger(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.BOAT_FOOD, version);
			boolean isNewer = version == GameVersion.V26_4_1;
			checkHunger(context, version, "nothing", client -> null, true);
			checkHunger(context, version, "a boat", client -> new EntityBoat(client.theWorld), isNewer);
			checkHunger(context, version, "a minecart", client -> new EntityMinecartEmpty(client.theWorld), isNewer);
			checkHunger(context, version, "a horse", client -> new EntityHorse(client.theWorld), false);
		}
		Settings.choose(context, Features.BOAT_FOOD, GameVersion.VANILLA);
	}

	private static void checkHunger(final ClientGameTestContext context, final GameVersion version, final String description,
			final Function<Minecraft, Entity> vehicle, final boolean expected) {
		long icons = context.computeOnClient(client -> {
			client.thePlayer.ridingEntity = vehicle.apply(client);
			try {
				return drawHud(client).stream().filter(quad -> quad.isFrom(client, Gui.icons) && quad.v == 27 && quad.u == 16).count();
			} finally {
				client.thePlayer.ridingEntity = null;
			}
		});
		LOGGER.info("In {}, a player in {} sees {} pieces of food", version.id(), description, icons);
		check(icons == (expected ? 10 : 0), "in " + version.id() + ", a player in " + description + " sees " + icons + " pieces of food");
	}

	private static void checkCrosshair(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.CROSSHAIR_F5, version);
			for (int view = 0; view < 3; view++) {
				int camera = view;
				long drawn = context.computeOnClient(client -> {
					client.gameSettings.thirdPersonView = camera;
					try {
						return drawHud(client).stream().filter(quad -> quad.isFrom(client, Gui.icons) && quad.u == 0 && quad.v == 0
								&& quad.right - quad.left == 16).count();
					} finally {
						client.gameSettings.thirdPersonView = 0;
					}
				});
				LOGGER.info("In {}, {} crosshairs are drawn in view {}", version.id(), drawn, view);
				check(drawn == (version == GameVersion.VANILLA || view == 0 ? 1 : 0), "in " + version.id() + ", " + drawn
						+ " crosshairs are drawn in view " + view);
			}
		}
		Settings.choose(context, Features.CROSSHAIR_F5, GameVersion.VANILLA);
	}

	private static void checkChat(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.ingameGUI.getChatGUI().clearChatMessages();
			client.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("first"));
			client.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("second"));
		});
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.CHAT_POSITION, version);
			int expected = version == GameVersion.VANILLA ? 28 : 40;
			List<Quad> lines = context.computeOnClient(client -> {
				ScaledResolution resolution = new ScaledResolution(client);
				client.entityRenderer.setupOverlayRendering();
				return quads(() -> Internals.call(Internals.method(GuiIngameForge.class, "renderChat", int.class, int.class), client.ingameGUI,
						resolution.getScaledWidth(), resolution.getScaledHeight()));
			});
			int height = context.computeOnClient(client -> new ScaledResolution(client).getScaledHeight());
			LOGGER.info("In {}, the chat's lines end {} above the bottom", version.id(),
					lines.stream().map(line -> height - line.bottom).collect(Collectors.toList()));
			check(lines.size() == 2 && height - lines.get(0).bottom == expected && height - lines.get(1).bottom == expected + 9,
					"in " + version.id() + ", the chat should end " + expected + " above the bottom");
			// The mouse finds the lines where they are drawn.
			String found = context.computeOnClient(client -> {
				client.currentScreen = new GuiChat();
				try {
					GuiNewChat chat = client.ingameGUI.getChatGUI();
					int scale = new ScaledResolution(client).getScaleFactor();
					return Arrays.stream(new int[] {expected - 3, expected + 4, expected + 13, expected + 22})
							.mapToObj(above -> chat.getChatComponent(10 * scale, above * scale)).map(line -> line == null ? "-" : line.getUnformattedText())
							.collect(Collectors.joining(" "));
				} finally {
					client.currentScreen = null;
				}
			});
			LOGGER.info("In {}, the mouse finds {}", version.id(), found);
			check(found.equals("- second first -"), "in " + version.id() + ", the mouse should find the lines, but found " + found);
		}
		Settings.choose(context, Features.CHAT_POSITION, GameVersion.VANILLA);
	}

	private static void checkPlayerList(final ClientGameTestContext context) {
		List<String> newcomers = Arrays.asList("Zoe", "Ada", "Max", "Eve", "Tom");
		List<String> inOrder = context.computeOnClient(client -> {
			List<String> names = new ArrayList<>();
			names.add(client.thePlayer.getName());
			names.addAll(newcomers);
			return names;
		});
		List<String> sorted = new ArrayList<>(inOrder);
		Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);
		context.runOnClient(client -> {
			Map<UUID, NetworkPlayerInfo> players = players(client);
			for (String name : newcomers) {
				NetworkPlayerInfo player = new NetworkPlayerInfo(new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
				players.put(player.getGameProfile().getId(), player);
			}
			client.ingameGUI.getTabList().setHeader(new ChatComponentText("header"));
			client.ingameGUI.getTabList().setFooter(new ChatComponentText("footer"));
		});

		PlayerList vanilla = PlayerList.of(context, 8, false);
		List<String> withHeader = new ArrayList<>(sorted);
		withHeader.add(0, "header");
		withHeader.add("footer");
		check(vanilla.slots.size() == 6 && vanilla.texts.equals(withHeader), "1.8.9's list should show " + withHeader + ", but was " + vanilla);

		Settings.choose(context, Features.TAB_LIST, GameVersion.V1_7_10);
		PlayerList eight = PlayerList.of(context, 8, false);
		check(eight.slots.size() == 8 && eight.columns() == 1 && eight.slots.get(0).right - eight.slots.get(0).left == 149,
				"1.7.10's list should have 8 slots of 149, but was " + eight);
		check(eight.texts.equals(inOrder), "1.7.10's list should show " + inOrder + ", but was " + eight);
		check(eight.pingEnds.stream().allMatch(end -> end == eight.slots.get(0).right - 1), "the ping should end with its slot: " + eight);
		PlayerList many = PlayerList.of(context, 45, true);
		check(many.slots.size() == 45 && many.columns() == 3 && many.slots.get(0).right - many.slots.get(0).left == 99,
				"1.7.10's list should have 45 slots of 99 in 3 columns, but was " + many);
		List<String> withScores = inOrder.stream().flatMap(name -> Arrays.asList(name, name.equals("Max") ? "7" : "0").stream())
				.collect(Collectors.toList());
		check(many.texts.equals(withScores), "1.7.10's list should show " + withScores + ", but was " + many);
		// Players are next to each other before the next row starts.
		check(many.slots.get(1).left > many.slots.get(0).left && many.slots.get(3).top == many.slots.get(0).top + 9,
				"1.7.10's list should be filled row by row, but was " + many);
		Settings.choose(context, Features.TAB_LIST, GameVersion.VANILLA);
		context.runOnClient(client -> {
			newcomers.forEach(name -> players(client).remove(UUID.nameUUIDFromBytes(name.getBytes())));
			client.ingameGUI.getTabList().setHeader(null);
			client.ingameGUI.getTabList().setFooter(null);
		});
	}

	@SuppressWarnings("unchecked")
	private static Map<UUID, NetworkPlayerInfo> players(final Minecraft client) {
		return (Map<UUID, NetworkPlayerInfo>) Internals.get(client.thePlayer.sendQueue, NetHandlerPlayClient.class, "playerInfoMap");
	}

	/** In 1.8.9, the hearts flash for a second after damage, and half a second after healing in that time. */
	private static void checkHearts(final ClientGameTestContext context) {
		// Whether the first of the 10 ticks after healing is seen depends on when the server tells the client. If it does so late, the last
		// flash after the damage has started.
		checkHearts(context, GameVersion.VANILLA, "xxx...xxx...xxx", "(x{1,3}\\.*)?xx?\\.\\.\\.xxx");
		checkHearts(context, GameVersion.V1_7_10, "ooo...oo", "");
		Settings.choose(context, Features.HEART_FLASH, GameVersion.VANILLA);
	}

	private static void checkHearts(final ClientGameTestContext context, final GameVersion version, final String afterDamage,
			final String afterHealing) {
		Settings.choose(context, Features.HEART_FLASH, version);
		context.runOnServer(server -> player(server).heal(20.0F));
		context.waitTicks(60);
		String damage = flashes(context, player -> player.attackEntityFrom(DamageSource.generic, 4.0F));
		context.runOnServer(server -> player(server).attackEntityFrom(DamageSource.generic, 4.0F));
		context.waitTicks(TICKS_AFTER_DAMAGE);
		String healing = flashes(context, player -> player.heal(3.0F));
		LOGGER.info("In {}, the hearts flash \"{}\" after damage and \"{}\" after healing", version.id(), damage, healing);
		check(damage.equals(afterDamage), "in " + version.id() + ", the hearts should flash \"" + afterDamage + "\" after damage, but was \""
				+ damage + "\"");
		check(healing.matches(afterHealing), "in " + version.id() + ", the hearts should flash \"" + afterHealing
				+ "\" after healing, but was \"" + healing + "\"");
	}

	private static EntityPlayerMP player(final MinecraftServer server) {
		return server.getConfigurationManager().getPlayerList().get(0);
	}

	/** For each tick, x if the hearts flash with the lost ones, o if they flash without them, and a dot if they do not. */
	private static String flashes(final ClientGameTestContext context, final Consumer<EntityPlayerMP> change) {
		context.runOnServer(server -> change.accept(player(server)));
		StringBuilder flashes = new StringBuilder();
		for (int i = 0; i < 40; i++) {
			context.waitTick();
			String flash = context.computeOnClient(client -> {
				List<Quad> hearts = drawHud(client).stream().filter(quad -> quad.isFrom(client, Gui.icons) && quad.v == 0
						&& quad.right - quad.left == 9).collect(Collectors.toList());
				boolean isLight = hearts.stream().anyMatch(quad -> quad.u == 25);
				boolean isLost = hearts.stream().anyMatch(quad -> quad.u == 70 || quad.u == 79);
				return isLight ? isLost ? "x" : "o" : ".";
			});
			flashes.append(flash);
		}
		return flashes.toString().replaceAll("^\\.+|\\.+$", "");
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		String[] effects = {"1 1000 1", "5 1000 0", "19 1000 0", "4 1000 2", "14 1000 0"};
		for (String effect : effects) {
			context.runCommand("effect @p " + effect);
		}
		context.runCommand("replaceitem entity @p slot.hotbar.0 diamond_sword 1 781 {ench:[{id:16,lvl:2}]}");
		context.runCommand("replaceitem entity @p slot.hotbar.1 diamond_chestplate 1 200");
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			for (Feature feature : Arrays.asList(Features.HUD_EFFECTS, Features.INVENTORY_EFFECTS,
					Features.TOOLTIP_ATTRIBUTES, Features.DURABILITY_BAR, Features.CHAT_POSITION)) {
				Settings.choose(context, feature, version);
			}
			context.runOnClient(client -> client.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("A line of chat")));
			context.waitTicks(2);
			context.takeScreenshot("version-hud-" + version.id());
			context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
			int left = version == GameVersion.VANILLA ? 185 : 125;
			context.moveCursor(left + 16, 37 + 150);
			context.waitTicks(2);
			context.takeScreenshot("version-inventory-" + version.id());
			context.setScreen(() -> null);
		}
		for (Feature feature : Arrays.asList(Features.HUD_EFFECTS, Features.INVENTORY_EFFECTS,
				Features.TOOLTIP_ATTRIBUTES, Features.DURABILITY_BAR, Features.CHAT_POSITION)) {
			Settings.choose(context, feature, GameVersion.VANILLA);
		}
	}

	private static List<Quad> quads(final Runnable draw) {
		return DrawnVertices.batches(draw).stream().filter(batch -> batch.vertices.size() == 4).map(Quad::new).collect(Collectors.toList());
	}

	/** Armor of another mod that has attributes besides its points. */
	private static final class HealthyChestplate extends ItemArmor {
		private HealthyChestplate() {
			super(ItemArmor.ArmorMaterial.DIAMOND, 0, 1);
		}

		@Override
		public Multimap<String, AttributeModifier> getAttributeModifiers(final ItemStack stack) {
			return ImmutableMultimap.of(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName(), new AttributeModifier("a", 4.0, 0));
		}
	}

	/** The list of players as it is drawn on a screen 427 wide. */
	private static final class PlayerList {
		private final List<Quad> slots;
		private final List<Integer> pingEnds;
		private final List<String> texts;

		private PlayerList(final List<Quad> slots, final List<Integer> pingEnds, final List<String> texts) {
			this.slots = slots;
			this.pingEnds = pingEnds;
			this.texts = texts;
		}

		private static PlayerList of(final ClientGameTestContext context, final int maxPlayers, final boolean hasScores) {
			PlayerList list = context.computeOnClient(client -> {
				NetHandlerPlayClient connection = client.thePlayer.sendQueue;
				int before = connection.currentServerMaxPlayers;
				connection.currentServerMaxPlayers = maxPlayers;
				Scoreboard scoreboard = new Scoreboard();
				ScoreObjective objective = scoreboard.addScoreObjective("points", IScoreObjectiveCriteria.DUMMY);
				scoreboard.getValueFromObjective("Max", objective).setScorePoints(7);
				List<DrawnText> texts = new ArrayList<>();
				try {
					List<Quad> quads = quads(() -> texts.addAll(DrawnTexts.of(() ->
							client.ingameGUI.getTabList().renderPlayerlist(427, scoreboard, hasScores ? objective : null))));
					return new PlayerList(quads.stream().filter(quad -> quad.bottom - quad.top == 8 && Math.abs(quad.alpha - 0.125F) < 0.01F)
							.collect(Collectors.toList()),
							quads.stream().filter(quad -> quad.isFrom(client, Gui.icons) && quad.v >= 176).map(quad -> quad.right).collect(Collectors.toList()),
							texts.stream().map(text -> text.text).collect(Collectors.toList()));
				} finally {
					connection.currentServerMaxPlayers = before;
				}
			});
			LOGGER.info("With room for {} players, their list is {}", maxPlayers, list);
			return list;
		}

		private long columns() {
			return this.slots.stream().map(slot -> slot.left).distinct().count();
		}

		@Override
		public String toString() {
			return this.slots.size() + " slots in " + this.columns() + " columns with " + this.texts + ", the first at "
					+ (this.slots.isEmpty() ? "-" : this.slots.get(0)) + ", pings that end at " + this.pingEnds;
		}
	}

	/** A rectangle on the screen, and which part of a texture it shows. */
	private static final class Quad {
		private final int left;
		private final int top;
		private final int right;
		private final int bottom;
		private final int u;
		private final int v;
		private final int texture;
		private final float alpha;
		/** More is closer. */
		private final double depth;

		private Quad(final Batch batch) {
			List<Vec3> corners = batch.vertices.stream().map(vertex -> ModelView.transform(batch.state.place, vertex.x, vertex.y, vertex.z))
					.collect(Collectors.toList());
			this.left = (int) Math.round(corners.stream().mapToDouble(corner -> corner.xCoord).min().getAsDouble());
			this.top = (int) Math.round(corners.stream().mapToDouble(corner -> corner.yCoord).min().getAsDouble());
			this.right = (int) Math.round(corners.stream().mapToDouble(corner -> corner.xCoord).max().getAsDouble());
			this.bottom = (int) Math.round(corners.stream().mapToDouble(corner -> corner.yCoord).max().getAsDouble());
			this.u = (int) Math.round(batch.vertices.stream().mapToDouble((Vertex vertex) -> vertex.u).min().getAsDouble() * TEXTURE_SIZE);
			this.v = (int) Math.round(batch.vertices.stream().mapToDouble((Vertex vertex) -> vertex.v).min().getAsDouble() * TEXTURE_SIZE);
			this.texture = batch.state.texture;
			this.alpha = batch.state.alpha;
			this.depth = batch.vertices.get(0).z;
		}

		private boolean isFrom(final Minecraft client, final ResourceLocation location) {
			return client.getTextureManager().getTexture(location) != null
					&& client.getTextureManager().getTexture(location).getGlTextureId() == this.texture;
		}

		@Override
		public String toString() {
			return this.left + ", " + this.top + " to " + this.right + ", " + this.bottom;
		}
	}
}
