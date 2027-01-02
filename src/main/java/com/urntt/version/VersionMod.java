package com.urntt.version;

import com.urntt.version.advancement.AdvancementEvents;
import com.urntt.version.advancement.Advancements;
import com.urntt.version.block.BlockBoxEvents;
import com.urntt.version.block.ChestPairEvents;
import com.urntt.version.boat.BoatPlacement;
import com.urntt.version.command.AdvancementCommand;
import com.urntt.version.command.LocateCommand;
import com.urntt.version.command.RecipeCommand;
import com.urntt.version.command.ReloadCommand;
import com.urntt.version.command.TickCommand;
import com.urntt.version.command.VersionCommand;
import com.urntt.version.command.data.DataCommand;
import com.urntt.version.command.data.ItemCommand;
import com.urntt.version.command.data.TagCommand;
import com.urntt.version.command.entity.AttributeCommand;
import com.urntt.version.command.entity.DamageCommand;
import com.urntt.version.command.entity.RideCommand;
import com.urntt.version.command.entity.RotateCommand;
import com.urntt.version.command.entity.SpectateCommand;
import com.urntt.version.command.entity.SwingCommand;
import com.urntt.version.command.form.ExperienceCommand;
import com.urntt.version.command.function.FunctionCommand;
import com.urntt.version.command.function.Functions;
import com.urntt.version.command.function.RandomCommand;
import com.urntt.version.command.function.ReturnCommand;
import com.urntt.version.command.function.ScheduleCommand;
import com.urntt.version.command.show.BossBarCommand;
import com.urntt.version.command.show.StopSoundCommand;
import com.urntt.version.command.show.StopwatchCommand;
import com.urntt.version.command.team.TeamCommand;
import com.urntt.version.command.team.TeamMessageCommand;
import com.urntt.version.command.world.FillBiomeCommand;
import com.urntt.version.command.world.ForceLoadCommand;
import com.urntt.version.command.world.ForcedChunks;
import com.urntt.version.command.world.PlaceCommand;
import com.urntt.version.effect.EffectEvents;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.enchantment.EnchantmentEvents;
import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.gamerule.GameRuleEvents;
import com.urntt.version.gamerule.NeutralMobs;
import com.urntt.version.hand.HandEvents;
import com.urntt.version.locator.Locator;
import com.urntt.version.network.ClientMessages;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.potion.PotionCloud;
import com.urntt.version.potion.PotionEvents;
import com.urntt.version.potion.TippedArrowRecipe;
import com.urntt.version.recipe.RecipeEvents;
import com.urntt.version.server.ServerRules;
import com.urntt.version.survival.WorldRuleEvents;
import com.urntt.version.tick.TickEvents;
import com.urntt.version.tick.Ticks;
import com.urntt.version.water.ServerRelighting;
import com.urntt.version.water.WaterEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.RecipeSorter;

/**
 * The mod's entry point, and the part of it that both sides load: the server's rules, the payload that suggests them to
 * clients, and the {@code /version} command. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build. The mixins in {@code mixins.version.json} are loaded by
 * Mixin's tweaker, which the jar's manifest names.
 */
@Mod(
		modid = VersionMod.MOD_ID,
		useMetadata = true,
		acceptedMinecraftVersions = "[1.8.9]",
		// Players and servers may each have the mod without the other.
		acceptableRemoteVersions = "*",
		guiFactory = "com.urntt.version.client.config.VersionGuiFactory")
public final class VersionMod {
	public static final String MOD_ID = "version";

	@SidedProxy(clientSide = "com.urntt.version.client.ClientProxy", serverSide = "com.urntt.version.CommonProxy")
	public static CommonProxy proxy;

	@Mod.Instance(MOD_ID)
	public static VersionMod instance;

	@Mod.EventHandler
	public void preInit(final FMLPreInitializationEvent event) {
		MinecraftForge.EVENT_BUS.register(new VersionNetworking());
		MinecraftForge.EVENT_BUS.register(new GameRuleEvents());
		MinecraftForge.EVENT_BUS.register(new NeutralMobs());
		MinecraftForge.EVENT_BUS.register(new RecipeEvents());
		MinecraftForge.EVENT_BUS.register(new BlockBoxEvents());
		MinecraftForge.EVENT_BUS.register(new WorldRuleEvents());
		MinecraftForge.EVENT_BUS.register(new TickEvents());
		MinecraftForge.EVENT_BUS.register(new EnchantmentEvents());
		MinecraftForge.EVENT_BUS.register(new EffectEvents());
		MinecraftForge.EVENT_BUS.register(new HandEvents());
		MinecraftForge.EVENT_BUS.register(new Locator());
		MinecraftForge.EVENT_BUS.register(new AdvancementEvents());
		MinecraftForge.EVENT_BUS.register(new PotionEvents());
		MinecraftForge.EVENT_BUS.register(new ChestPairEvents());
		MinecraftForge.EVENT_BUS.register(new WaterEvents());
		MinecraftForge.EVENT_BUS.register(new ServerRelighting());
		ForcedChunks.register(this);
		ClientMessages.register();
		NewerEffect.register();
		PotionCloud.register();
		proxy.preInit(event.getModConfigurationDirectory());
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		BoatPlacement.registerDispenser();
		RecipeSorter.register(MOD_ID + ":tipped_arrow", TippedArrowRecipe.class, RecipeSorter.Category.SHAPED, "after:minecraft:shaped");
		GameRegistry.addRecipe(new TippedArrowRecipe());
		proxy.init();
	}

	/** Other mods have registered their enchantments. */
	@Mod.EventHandler
	public void postInit(final FMLPostInitializationEvent event) {
		NewerEnchantment.register();
	}

	/**
	 * The rules belong to the running server: a dedicated server reads them from its file when it starts, an integrated
	 * server follows its host. They are dropped when the server stops.
	 */
	@Mod.EventHandler
	public void serverAboutToStart(final FMLServerAboutToStartEvent event) {
		ServerRules.start(event.getServer());
		Ticks.startServer();
		Advancements.clear();
		Functions.clear();
	}

	@Mod.EventHandler
	public void serverStarting(final FMLServerStartingEvent event) {
		event.registerServerCommand(new VersionCommand());
		event.registerServerCommand(new LocateCommand());
		event.registerServerCommand(new TickCommand());
		event.registerServerCommand(new AdvancementCommand());
		event.registerServerCommand(new RecipeCommand());
		event.registerServerCommand(new ReloadCommand());
		event.registerServerCommand(new DataCommand());
		event.registerServerCommand(new ItemCommand());
		event.registerServerCommand(new TagCommand());
		event.registerServerCommand(new AttributeCommand());
		event.registerServerCommand(new DamageCommand());
		event.registerServerCommand(new RideCommand());
		event.registerServerCommand(new RotateCommand());
		event.registerServerCommand(new SpectateCommand());
		event.registerServerCommand(new SwingCommand());
		event.registerServerCommand(new FillBiomeCommand());
		event.registerServerCommand(new ForceLoadCommand());
		event.registerServerCommand(new PlaceCommand());
		event.registerServerCommand(new FunctionCommand());
		event.registerServerCommand(new RandomCommand());
		event.registerServerCommand(new ReturnCommand());
		event.registerServerCommand(new ScheduleCommand());
		event.registerServerCommand(new TeamCommand());
		event.registerServerCommand(new TeamMessageCommand());
		event.registerServerCommand(new BossBarCommand());
		event.registerServerCommand(new StopSoundCommand());
		event.registerServerCommand(new StopwatchCommand());
		event.registerServerCommand(new ExperienceCommand());
	}

	@Mod.EventHandler
	public void serverStopped(final FMLServerStoppedEvent event) {
		ServerRules.stop();
	}
}
