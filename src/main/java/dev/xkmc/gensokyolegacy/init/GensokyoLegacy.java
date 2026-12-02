package dev.xkmc.gensokyolegacy.init;

import com.tterrag.registrate.providers.ProviderType;
import dev.xkmc.gensokyolegacy.compat.datagen.DataProviderInitializer;
import dev.xkmc.gensokyolegacy.compat.l2lib.GLRegistrate;
import dev.xkmc.gensokyolegacy.compat.l2lib.Reg;
import dev.xkmc.gensokyolegacy.content.attachment.party.food.BlockFoods;
import dev.xkmc.gensokyolegacy.content.cooldown.CooldownRates;
import dev.xkmc.gensokyolegacy.content.cooldown.LivelySource;
import dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen;
import dev.xkmc.gensokyolegacy.content.entity.behavior.move.YoukaiNodeEvaluatorRegistry;
import dev.xkmc.gensokyolegacy.content.entity.misc.FairyIce;
import dev.xkmc.gensokyolegacy.content.entity.misc.FrozenFrog;
import dev.xkmc.gensokyolegacy.content.entity.misc.HexBrewBottleEntity;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.debug.InteriorWandSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaSelectionListener;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.spell.card.TouhouSpellCards;
import dev.xkmc.gensokyolegacy.event.GLAttackListener;
import dev.xkmc.gensokyolegacy.event.GLClickHandler;
import dev.xkmc.gensokyolegacy.init.data.*;
import dev.xkmc.gensokyolegacy.init.data.biome.GLBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.GLOverworldRegion;
import dev.xkmc.gensokyolegacy.init.data.loot.GiftLootGen;
import dev.xkmc.gensokyolegacy.init.data.rpg.*;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureLootGen;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureTagGen;
import dev.xkmc.gensokyolegacy.init.data.structure.ReportBlocksInStructure;
import dev.xkmc.gensokyolegacy.init.registrate.*;
import dev.xkmc.gensokyolegacy.util.ProjectileDispenser;
import dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler;
import dev.xkmc.l2library.capability.entity.GeneralCapabilityHolder;
import dev.xkmc.l2library.compat.patchouli.PatchouliHelper;
import dev.xkmc.l2library.serial.config.PacketHandlerWithConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.CapabilityStore;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import terrablender.api.Regions;
import vazkii.patchouli.api.PatchouliAPI;

import java.util.Set;

@Mod(GensokyoLegacy.MODID)
@EventBusSubscriber(modid = GensokyoLegacy.MODID, bus = EventBusSubscriber.Bus.MOD)
public class GensokyoLegacy implements net.fabricmc.api.ModInitializer {

	public static final Logger LOGGER = LogManager.getLogger();

	public static final String MODID = "gensokyolegacy";
	public static final PacketHandlerWithConfig HANDLER = GLPackets.create(5);
	public static final Reg REG = new Reg(MODID, HANDLER);
	public static final GLRegistrate REGISTRATE = new GLRegistrate(MODID);

	static {
		// Providers are built lazily on first capability lookup (see CapabilityStore).
		CapabilityStore.setAttacher(GensokyoLegacy::attach);
		dev.xkmc.l2library.init.events.CapabilityEvents.init();
	}

	public GensokyoLegacy() {
	}

	@Override
	public void onInitialize() {
		// Forge instantiated every @Mod class during construction; the merged libraries keep their
		// setup in their constructors (config registration, packet handlers, screen trackers), so
		// they have to be constructed here or that work never happens.
		new dev.xkmc.l2library.init.L2Library();
		new dev.xkmc.l2tabs.init.L2Tabs();
		new dev.xkmc.l2screentracker.init.L2ScreenTracker();
		new dev.xkmc.l2itemselector.init.L2ItemSelector();
		new dev.xkmc.danmakuapi.init.DanmakuAPI();

		GLItems.register();
		GLEntities.register();
		CodecRegistry.register();

		GLRecipes.register();
		GLMeta.register();
		GLMisc.register();
		GLWorldGen.register();
		GLBrains.register();
		YoukaiNodeEvaluatorRegistry.init();
		GLSounds.register();
		GLCriteriaTriggers.register();
		GLModConfig.init();
		// Every library's config has to be registered with ForgeConfigAPI Port, or reading any of
		// its values throws "Cannot get config value before config is loaded". This one was missed.
		dev.xkmc.l2damagetracker.init.data.L2DamageTrackerConfig.init();
		TouhouSpellCards.registerSpells();
		if (ModList.get().isLoaded(PatchouliAPI.MOD_ID)) {
			new PatchouliHelper(REGISTRATE, "tools_guide")
					.buildModel("guide_book").buildShapelessRecipe(e -> e
									.requires(Items.BOOK).requires(GLItems.MAGIC_BOOK.get()),
							() -> Items.BOOK)
					.buildBook("Gensokyo Tools Guide",
							"This volume documents the working side of Gensokyo Legacy: brewing in the Alchemy Pot, paper talismans, combat dolls and their glove, special and everyday tools, and the decoration blocks you can sit on, cover and slide.",
							1, GLItems.TAB.key());
		}

		new GLClickHandler(loc("main"));
		AttackEventHandler.register(1765, new GLAttackListener());

		GLBiomeGen.register();
		GLStructureTagGen.register();

		// Forge fired this so mods could declare their dynamic registries; nothing posted it here, so
		// dialog/quest/trade registries were never created.
		net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus()
				.post(new net.minecraftforge.registries.DataPackRegistryEvent.NewRegistry());

		// Fabric applies reload listeners at the next reload, so they have to exist before the server
		// loads its data packs — i.e. here, not in the deferred setup.
		dev.xkmc.gensokyolegacy.init.ServerDataReloadBridge.register();
		dev.xkmc.gensokyolegacy.init.LevelTickBridge.registerServer();
		dev.xkmc.gensokyolegacy.init.CommandRegistrationBridge.register();
		// tick / interaction / natural spawns: Forge events that no bridge fired yet
		dev.xkmc.gensokyolegacy.init.TickBridge.registerServer();
		dev.xkmc.gensokyolegacy.event.InteractBridge.register();
		dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.registerServer();
		dev.xkmc.gensokyolegacy.init.P2Bridges.registerServer();

		forceInitRegistrationClasses();

		// Forge discovered @Mod.EventBusSubscriber classes by scanning mod jars; register them here
		// so their @SubscribeEvent methods actually run.
		SubscriberRegistry.registerAll();

		// Forge fired these as mod-bus lifecycle events; replay them in the same order now that
		// every registration call has run. Registrate's RegisterEvent listeners flush the entries.
		var context = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get();
		context.fireRegistries();

		// Block entities that expose an item handler but are not vanilla Containers (alchemy pot).
		dev.xkmc.gensokyolegacy.init.GLBlockEntityCaps.register();

		// Needs the entity types, so it has to run after the registries are flushed; Fabric applies
		// biome modifications when the server starts, which is later still.
		dev.xkmc.gensokyolegacy.init.GLBiomeSpawns.register();
		dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.registerFluidStorage();
		registerTrinkets();
		LOGGER.info("worldgen/feature size={} hasTemplate={}", 
				net.minecraft.core.registries.BuiltInRegistries.FEATURE.size(),
				net.minecraft.core.registries.BuiltInRegistries.FEATURE.containsKey(
						new net.minecraft.resources.ResourceLocation("gensokyolegacy", "template")));


		resolveSpawnEggTypes();

		// Item groups are built by Fabric, so replay the recorded tab contents once here.
		net.minecraftforge.event.BuildCreativeModeTabContentsEvent.bridgeToFabric(context.getModEventBus());

		scheduleDeferredSetup();
	}

	/**
	 * Runs the mod-bus setup events once every mod's entrypoint has finished.
	 *
	 * <p>Forge dispatched {@code FMLCommonSetupEvent} after all mods were constructed; firing it from
	 * inside our own entrypoint is too early: other mods (TerraBlender, for one) have not initialised
	 * the state their setup code reads. The first client tick and the server-starting callback both
	 * happen after loading, while still being before any world exists.
	 */
	private static void scheduleDeferredSetup() {
		// The client callback lives in a client-only class, so it must not be linked on a server.
		// The lambda is kept inside ClientSetupHooks: a lambda whose parameter is
		// net.minecraft.client.Minecraft would leave a synthetic client-typed method on this
		// common class, which is what a dedicated server trips over when it reflects subscribers.
		net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
				net.minecraftforge.api.distmarker.Dist.CLIENT,
				() -> () -> dev.xkmc.gensokyolegacy.client.ClientSetupHooks
						.runOnFirstClientTick(GensokyoLegacy::runDeferredSetup));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server ->
				runDeferredSetup());
	}

	private static boolean deferredSetupDone = false;

	private static void runDeferredSetup() {
		if (deferredSetupDone) return;
		deferredSetupDone = true;
		var context = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get();
		context.fireCommonSetup();

		// Library setup hooks: Forge reached these through annotated subscribers that this port does
		// not discover, and packet registration must happen before any player joins.
		var setup = new net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent(null);
		dev.xkmc.l2library.serial.config.PacketHandler.setup(setup);

		// Forge fired these mod-bus events so mods could fill renderer/attribute tables. Nothing
		// posted them in the port, so those tables stayed empty: mobs had no renderer and no
		// attributes at all.
		context.getModEventBus().post(new net.minecraftforge.client.event.EntityAttributeCreationEvent());
		net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
				net.minecraftforge.api.distmarker.Dist.CLIENT,
				() -> dev.xkmc.gensokyolegacy.client.ClientSetupHooks::run);
		dev.xkmc.gensokyolegacy.client.EntityBridges.registerAttributes();

		// Porting Lib creates its own registries in *its* entrypoint, which may run after ours; a
		// second pass here catches every deferred entry that could not find its registry yet.
		net.minecraftforge.registries.DeferredRegister.flushAll();

		LOGGER.info("Deferred mod setup finished");
		if (!net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) return;
		var tabs = new java.util.ArrayList<String>();
		for (var key : net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.keySet())
			if (!key.getNamespace().equals("minecraft")) tabs.add(key.toString());
		java.util.Collections.sort(tabs);
		LOGGER.info("creative tabs: {}", tabs);
	}

	/**
	 * L2Library only attaches entity capabilities on its own; chunks and levels need the same
	 * pass so {@code AttVal.type().getOrCreate(...)} finds a provider.
	 */
	/**
	 * L2Library only attaches entity capabilities on its own; chunks and levels need the same
	 * pass so {@code AttVal.type().getOrCreate(...)} finds a provider.
	 *
	 * <p>Forge fired {@code AttachCapabilitiesEvent} from the patched vanilla classes. This port
	 * does not patch them, so {@code CapabilityStore} calls this once per object on first lookup.
	 */
	@SuppressWarnings({"unchecked", "rawtypes"})
	static void attach(Object obj) {
		AttachCapabilitiesEvent<Object> event = new AttachCapabilitiesEvent<>(obj);
		for (GeneralCapabilityHolder holder : GeneralCapabilityHolder.INTERNAL_MAP.values()) {
			if (holder.entity_class.isInstance(obj) && holder.shouldHaveCap(obj)) {
				event.addCapability(holder.id, holder.generateSerializer(obj));
			}
		}
		net.minecraftforge.common.capabilities.CapabilityStore.attach(obj, event.getCapabilities());
	}

	@SubscribeEvent
	public static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockFoods.register();
			BorderUmbrellaSelectionListener.register();
			DollGloveSelectionListener.register();
			DaggerGloveSelectionListener.register();
			YuyukoFanSelectionListener.register();
			InteriorWandSelectionListener.register();
			AnchorSelectionListener.register();
			DevilScrollSelectionListener.register();
			CooldownRates.register(new LivelySource());

			ProjectileDispenser.register(GLItems.FROZEN_FROG_COLD.get(), ProjectileDispenser.thrown(FrozenFrog::new));
			ProjectileDispenser.register(GLItems.FROZEN_FROG_WARM.get(), ProjectileDispenser.thrown(FrozenFrog::new));
			ProjectileDispenser.register(GLItems.FROZEN_FROG_TEMPERATE.get(), ProjectileDispenser.thrown(FrozenFrog::new));
			ProjectileDispenser.register(GLItems.FAIRY_ICE_CRYSTAL.get(), ProjectileDispenser.thrown(FairyIce::new));
			ProjectileDispenser.register(HexBrew.EXPLOSIVE_HEXBREW.bottle.get(),
					ProjectileDispenser.thrown(HexBrewBottleEntity::new));
			ProjectileDispenser.register(HexBrew.MIASMA_HEXBREW.bottle.get(),
					ProjectileDispenser.thrown(HexBrewBottleEntity::new));
			ProjectileDispenser.register(HexBrew.REFINED_EXPLOSIVE_HEXBREW.bottle.get(),
					ProjectileDispenser.thrown(HexBrewBottleEntity::new));
			ProjectileDispenser.register(HexBrew.REFINED_MIASMA_HEXBREW.bottle.get(),
					ProjectileDispenser.thrown(HexBrewBottleEntity::new));

			net.minecraftforge.common.CraftingRemainingItems.register(Items.POTION, Items.GLASS_BOTTLE);
			net.minecraftforge.common.CraftingRemainingItems.register(Items.SPLASH_POTION, Items.GLASS_BOTTLE);
			net.minecraftforge.common.CraftingRemainingItems.register(Items.LINGERING_POTION, Items.GLASS_BOTTLE);
			net.minecraftforge.common.CraftingRemainingItems.register(Items.HONEY_BOTTLE, Items.GLASS_BOTTLE);
			net.minecraftforge.common.CraftingRemainingItems.register(Items.DRAGON_BREATH, Items.GLASS_BOTTLE);

			// TerraBlender is optional: without it the overworld region is skipped and the
			// Gensokyo dimension still works.
			if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("terrablender"))
				dev.xkmc.gensokyolegacy.init.data.biome.TerraBlenderCompat.registerRegions();
		});
	}

	public static ResourceLocation loc(String id) {
		return new ResourceLocation(MODID, id);
	}

	/**
	 * Registers every accessory item with Trinkets. Trinkets looks items up in its own map rather
	 * than testing for the interface, so this has to run once the item registry is populated.
	 */
	private static void registerTrinkets() {
		for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			if (item instanceof dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem
					|| item instanceof dev.xkmc.gensokyolegacy.content.item.character.WingItem
					|| item instanceof dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem
					|| item instanceof dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanCurioItem)
				dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets.register(item);
		}
	}



	/**
	 * Loads the classes that own registrate entries before the registry events fire. Forge did this
	 * implicitly by instantiating every mod class during construction; here classes load on demand,
	 * so an entry first read by another entry's factory would register after its event had run.
	 */
	private static void forceInitRegistrationClasses() {
		String[] classes = {
				"dev.xkmc.gensokyolegacy.init.registrate.GLEffects",
				"dev.xkmc.gensokyolegacy.init.registrate.GLItems",
				"dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks",
				"dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks",
				"dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks",
				"dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture",
				"dev.xkmc.gensokyolegacy.init.registrate.GLEntities",
				"dev.xkmc.gensokyolegacy.init.registrate.GLSounds",
				"dev.xkmc.gensokyolegacy.init.registrate.GLFluids",
				"dev.xkmc.gensokyolegacy.init.registrate.GLItemDataMaps",
				"dev.xkmc.gensokyolegacy.init.registrate.GLWorldGen",
				"dev.xkmc.gensokyolegacy.init.registrate.GLBrains",
				"dev.xkmc.gensokyolegacy.init.registrate.GLMeta",
				"dev.xkmc.gensokyolegacy.init.registrate.GLMisc",
				"dev.xkmc.gensokyolegacy.init.registrate.GLRecipes",
				"dev.xkmc.gensokyolegacy.init.registrate.GLParticles",
				"dev.xkmc.gensokyolegacy.init.registrate.GLCriteriaTriggers",
				"dev.xkmc.l2damagetracker.init.L2DamageTracker",
				"dev.xkmc.l2library.init.L2Library",
				"dev.xkmc.danmakuapi.init.DanmakuAPI",
				"dev.xkmc.danmakuapi.init.registrate.DanmakuItems",
		};
		for (String name : classes) {
			try {
				Class.forName(name, true, GensokyoLegacy.class.getClassLoader());
			} catch (Throwable t) {
				LOGGER.warn("Could not initialise {} before registry events", name, t);
			}
		}
	}



	/**
	 * Spawn eggs are built from a supplier, so vanilla's field is still null when the creative tab
	 * collects items. Fill it now that the entity types are registered.
	 */
	private static void resolveSpawnEggTypes() {
		int resolved = 0, missing = 0;
		for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			if (!(item instanceof net.minecraftforge.common.ForgeSpawnEggItem egg)) continue;
			egg.resolveType();
			if (((dev.xkmc.gensokyolegacy.mixin.SpawnEggItemAccessor) egg)
					.gensokyolegacy$getDefaultType() != null) resolved++;
			else missing++;
		}
		LOGGER.info("Spawn eggs resolved: {} (unresolved: {})", resolved, missing);
	}


}
