package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.advancement.AdvancementsScreen;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.data.EntityNames;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiCustomizeSkin;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiScreenOptionsSounds;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.gui.GuiSleepMP;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import org.lwjgl.opengl.GL11;

/**
 * Goes through all blocks, entities, items, and screens with every feature as in the newer version, which is how players have
 * them. The other tests look at one feature at a time, so they miss what only goes wrong together, or in things that no
 * feature is about. Most of that only shows in the log, which {@link LogWatch} watches.
 */
final class VersionEverythingGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	/** Blocks stand in rows of so many, with a gap between them. */
	private static final int COLUMNS = 40;
	private static final int METADATA = 16;
	/** Boats, minecarts, and what else is placed stay until so many items were used. */
	private static final int USES_AT_ONCE = 20;
	/** Where items are used, some blocks away from the ground's edge. */
	private static final BlockPos TARGET = new BlockPos(0, GROUND, 2);
	/** They destroy what the others stand on. */
	private static final List<String> DESTROYERS = Arrays.asList("ender_dragon", "wither", "lightning_bolt", "tnt", "tnt_minecart", "fireball");

	@Override
	public void run(final ClientGameTestContext context) {
		Settings.configure(context, config -> config.applyPreset(GameVersion.V26_4_1));
		context.createWorld(new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
		GameRuleValues.moveToOrigin(context);
		for (String rule : new String[] {"doMobSpawning", "doFireTick", "doDaylightCycle", "mobGriefing"}) {
			context.runCommand("gamerule " + rule + " false");
		}
		showBlocks(context);
		showEntities(context);
		showItems(context);
		useItems(context);
		showScreens(context);
		context.leaveWorld();
		Settings.configure(context, config -> config.applyPreset(GameVersion.VANILLA));
	}

	/** Every state that a block can be saved in, all at once, from above. */
	private static void showBlocks(final ClientGameTestContext context) {
		List<IBlockState> states = new ArrayList<>();
		for (Block block : Block.blockRegistry) {
			Set<IBlockState> own = new LinkedHashSet<>();
			for (int metadata = 0; metadata < METADATA; metadata++) {
				try {
					own.add(block.getStateFromMeta(metadata));
				} catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
					// The block has no such state.
					continue;
				}
			}
			states.addAll(own);
		}
		int rows = (states.size() + COLUMNS - 1) / COLUMNS;
		context.runOnServer(server -> {
			WorldServer world = world(server);
			for (int index = 0; index < states.size(); index++) {
				BlockPos pos = new BlockPos(index % COLUMNS * 2 - COLUMNS, GROUND + 1, index / COLUMNS * 2 - rows);
				world.setBlockState(pos.down(), Blocks.stone.getDefaultState(), 2);
				// Without telling the others, or half of them would break.
				world.setBlockState(pos, states.get(index), 2);
			}
		});
		look(context, 0.0, GROUND + COLUMNS, 0.0, 90.0F);
		context.waitTicks(40);
		context.waitForFrames(2);
		context.tryTakeScreenshot("everything-blocks");
		LOGGER.info("All {} states of blocks are shown", states.size());
		check(states.size() > 1000, "there should be more states of blocks than " + states.size());
		context.runOnServer(server -> {
			for (int index = 0; index < states.size(); index++) {
				BlockPos pos = new BlockPos(index % COLUMNS * 2 - COLUMNS, GROUND + 1, index / COLUMNS * 2 - rows);
				world(server).setBlockState(pos, Blocks.air.getDefaultState(), 2);
				world(server).setBlockState(pos.down(), Blocks.air.getDefaultState(), 2);
			}
		});
		removeEntities(context);
	}

	/** Everything that can be summoned, some of it at a time. */
	private static void showEntities(final ClientGameTestContext context) {
		List<String> names = EntityNames.summonable();
		look(context, 0.0, GROUND + 4, 0.0, 20.0F);
		int seen = 0;
		for (int index = 0; index < names.size(); index++) {
			String name = names.get(index);
			boolean isDestroyer = DESTROYERS.contains(name);
			context.runOnServer(server -> {
				String place = isDestroyer ? "0 60 20" : names.indexOf(name) % 10 * 2 - 9 + " 4 12";
				new TestSender(world(server), BlockPos.ORIGIN, 4).use(server, "execute positioned " + place + " summon " + name + " run testfor @s");
				world(server).loadedEntityList.stream().filter(entity -> entity instanceof EntityLiving).forEach(entity -> ((EntityLiving) entity).setNoAI(true));
			});
			if (isDestroyer || index % 10 == 9 || index == names.size() - 1) {
				context.waitTicks(5);
				context.waitForFrames(2);
				context.tryTakeScreenshot("everything-entities-" + index);
				seen += context.computeOnClient(client -> client.theWorld.loadedEntityList.size() - 1);
				removeEntities(context);
			}
		}
		LOGGER.info("A player saw {} entities of {} kinds", seen, names.size());
		check(seen > names.size() / 2, "a player should see more than half of the kinds, not " + seen);
	}

	/** Draws every item in every way that the game has, and reads its tooltip. */
	private static void showItems(final ClientGameTestContext context) {
		List<ItemStack> stacks = context.computeOnClient(client -> stacks());
		LOGGER.info("There are {} stacks", stacks.size());
		check(stacks.size() > 500, "there should be more items than " + stacks.size());
		context.runOnClient(client -> {
			RenderItem renderer = client.getRenderItem();
			for (ItemStack stack : stacks) {
				for (TransformType type : TransformType.values()) {
					client.getItemRenderer().renderItem(client.thePlayer, stack, type);
				}
				renderer.renderItemAndEffectIntoGUI(stack, 0, 0);
				renderer.renderItemOverlays(client.fontRendererObj, stack, 0, 0);
				check(!stack.getTooltip(client.thePlayer, true).isEmpty(), "every item should have a tooltip, but not " + stack);
				int error = GL11.glGetError();
				check(error == 0, "drawing " + stack + " should not cause the OpenGL error " + error);
			}
		});
	}

	/** Uses every item on a block, on an animal, and in the air, and lets players see what comes of it. */
	private static void useItems(final ClientGameTestContext context) {
		List<ItemStack> stacks = context.computeOnClient(client -> stacks());
		look(context, 0.0, GROUND, -2.0, 30.0F);
		for (int start = 0; start < stacks.size(); start += USES_AT_ONCE) {
			List<ItemStack> some = stacks.subList(start, Math.min(start + USES_AT_ONCE, stacks.size()));
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				for (ItemStack stack : some) {
					world(server).setBlockState(TARGET.down(), Blocks.grass.getDefaultState(), 2);
					world(server).setBlockToAir(TARGET);
					hold(player, stack);
					player.theItemInWorldManager.activateBlockOrUseItem(player, world(server), player.getHeldItem(), TARGET.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
					hold(player, stack);
					player.theItemInWorldManager.tryUseItem(player, world(server), player.getHeldItem());
					player.onUpdateEntity();
					player.stopUsingItem();
					player.closeScreen();
				}
			});
			context.waitTicks(2);
			removeEntities(context);
			context.runOnClient(client -> client.displayGuiScreen(null));
		}
	}

	private static void hold(final EntityPlayerMP player, final ItemStack stack) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack.copy());
	}

	/** Everything in the creative inventory. */
	private static List<ItemStack> stacks() {
		List<ItemStack> stacks = new ArrayList<>();
		for (Item item : Item.itemRegistry) {
			if (item != null && item.getCreativeTab() != null) {
				item.getSubItems(item, null, stacks);
			}
		}
		return stacks;
	}

	private static void showScreens(final ClientGameTestContext context) {
		Minecraft client = Minecraft.getMinecraft();
		List<Supplier<GuiScreen>> screens = Arrays.asList(() -> new GuiInventory(client.thePlayer), () -> new GuiContainerCreative(client.thePlayer),
				() -> new AdvancementsScreen(null), () -> new VersionConfigScreen(null), () -> new GuiChat("/"), GuiSleepMP::new, GuiIngameMenu::new,
				GuiGameOver::new, () -> new GuiOptions(null, client.gameSettings), () -> new GuiVideoSettings(null, client.gameSettings),
				() -> new GuiControls(null, client.gameSettings), () -> new GuiCustomizeSkin(null), () -> new GuiScreenOptionsSounds(null, client.gameSettings),
				() -> new GuiScreenResourcePacks(null), () -> new GuiLanguage(null, client.gameSettings, client.getLanguageManager()),
				() -> new GuiShareToLan(null), () -> new GuiCreateWorld(null), () -> new GuiSelectWorld(null), () -> new GuiMultiplayer(null),
				() -> new GuiStats(null, client.thePlayer.getStatFileWriter()), () -> new GuiAchievements(null, client.thePlayer.getStatFileWriter()),
				() -> new GuiScreenBook(client.thePlayer, new ItemStack(Items.writable_book), true));
		for (int scale = 1; scale <= 3; scale++) {
			int chosen = scale;
			context.runOnClient(minecraft -> minecraft.gameSettings.guiScale = chosen);
			for (Supplier<GuiScreen> screen : screens) {
				context.setScreen(screen);
				context.waitTicks(1);
				context.waitForFrames(1);
				context.runOnClient(minecraft -> minecraft.thePlayer.closeScreen());
			}
		}
		context.runOnClient(minecraft -> minecraft.gameSettings.guiScale = 0);
		context.waitTicks(1);
	}

	private static void look(final ClientGameTestContext context, final double x, final double y, final double z, final float pitch) {
		context.runOnServer(server -> {
			player(server).capabilities.isFlying = true;
			player(server).sendPlayerAbilities();
			player(server).playerNetServerHandler.setPlayerLocation(x, y, z, 0.0F, pitch);
		});
		context.waitFor("the place to look from", client -> client.thePlayer.capabilities.isFlying && Math.abs(client.thePlayer.posZ - z) < 1.0
				&& Math.abs(client.thePlayer.posY - y) < 1.0);
	}

	private static void removeEntities(final ClientGameTestContext context) {
		context.runOnServer(server -> new ArrayList<>(world(server).loadedEntityList).stream().filter(entity -> !(entity instanceof EntityPlayer))
				.forEach(Entity::setDead));
		context.waitTicks(1);
	}
}
