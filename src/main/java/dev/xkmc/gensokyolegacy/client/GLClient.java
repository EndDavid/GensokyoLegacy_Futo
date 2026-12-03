package dev.xkmc.gensokyolegacy.client;

import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.AlchemyHintOverlay;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.TileClientTooltip;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.TileTooltip;
import dev.xkmc.gensokyolegacy.content.client.debug.DebugOverlay;
import dev.xkmc.gensokyolegacy.content.client.model.*;
import dev.xkmc.gensokyolegacy.content.entity.characters.rumia.BlackBallModel;
import dev.xkmc.gensokyolegacy.content.entity.characters.rumia.RumiaModel;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorItem;
import dev.xkmc.gensokyolegacy.content.item.common.ClientInvTooltip;
import dev.xkmc.gensokyolegacy.content.item.common.InvTooltip;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveItem;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanItem;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveItem;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollAttackStatusOverlay;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollClientLoadoutTooltip;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollGloveOverlay;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollLoadoutTooltip;
import dev.xkmc.gensokyolegacy.content.item.hakkero.ClientHakkeroTooltip;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroTooltip;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaItem;
import dev.xkmc.gensokyolegacy.content.ui.quest.QuestOverlay;
import dev.xkmc.gensokyolegacy.content.ui.quest.QuestTab;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.content.block.deco.misc.PlaqueItem;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollItem;
import dev.xkmc.gensokyolegacy.content.item.tool.Dowser;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.content.client.model.DevilScrollLayer;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.fastprojectileapi.render.ProjectileRenderHelper;
import dev.xkmc.l2tabs.tabs.core.TabRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.FrogRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client-side content registration, the Fabric-side counterpart of Forge's {@code GLClient}.
 *
 * <p>Forge reached these hooks through mod-bus events; here the events are posted by
 * {@link dev.xkmc.gensokyolegacy.init.GensokyoLegacy} during deferred setup and this class only
 * fills the tables. Extra render layers (hats, wings, the frog hat) are attached from
 * {@link EntityBridges}, because Fabric hands renderers over per entity type rather than as a map.
 */
@EventBusSubscriber(modid = GensokyoLegacy.MODID, bus = EventBusSubscriber.Bus.MOD,
		value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public class GLClient {

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			QuestTab.TOKEN = TabRegistry.registerTab(3750, QuestTab::new, () -> Items.BOOK,
					GLLang.Quest.TAB.get());
			ItemProperties.register(GLItems.BORDER_UMBRELLA.get(),
					GensokyoLegacy.loc("umbrella_open"), BorderUmbrellaItem::isOpen);
			ItemProperties.register(GLItems.BORDER_UMBRELLA.get(),
					GensokyoLegacy.loc("umbrella_display"), BorderUmbrellaItem::displayPredicate);
			ItemProperties.register(GLItems.DOLL_GLOVE.get(),
					GensokyoLegacy.loc("glove_display"), DollGloveItem::displayPredicate);
			ItemProperties.register(GLItems.DAGGER_GLOVE.get(),
					GensokyoLegacy.loc("dagger_glove_display"), DaggerGloveItem::displayPredicate);
			ItemProperties.register(GLItems.MINAMITSU_ANCHOR.get(),
					GensokyoLegacy.loc("anchor_display"), AnchorItem::displayPredicate);
			ItemProperties.register(GLItems.YUYUKO_FAN.get(),
					GensokyoLegacy.loc("yuyuko_fan_mode"), YuyukoFanItem::modePredicate);
			ItemProperties.register(GLItems.YUYUKO_FAN.get(),
					GensokyoLegacy.loc("yuyuko_fan_display"), YuyukoFanItem::displayPredicate);
			ItemProperties.register(GLItems.DEVILS_SCROLL.get(),
					GensokyoLegacy.loc("devils_scroll_mode"), DevilScrollItem::displayPredicate);
			ItemProperties.register(GLItems.DOWSER.get(),
					GensokyoLegacy.loc("dowser_half"), Dowser::halfPredicate);
			ItemProperties.register(dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks.LOCUST_PLAQUE.asItem(),
					PlaqueItem.ALTERNATE_MODEL, (stack, level, entity, seed) ->
							PlaqueItem.isAlternate(stack) ? 1.0F : 0.0F);

			GLItems.STAR.get().getTypeForRender();
			GLItems.PINK_BUTTERFLY.get().getTypeForRender();
			GLItems.BLUE_BUTTERFLY.get().getTypeForRender();
			GLItems.IRON_DAGGER.get().getTypeForRender();
			GLItems.NUE_TRIDENT.get().getTypeForRender();
			GLItems.MINAMITSU_ANCHOR.get().getTypeForRender();
			GLItems.ANCHOR_WET.get().getTypeForRender();
			GLItems.DROPLET.get().getTypeForRender();
			GLItems.COIN.get().getTypeForRender();
			ProjectileRenderHelper.setup();

			// Upstream registered TouhouHatRenderer with Curios per hat item; Trinkets needs the
			// equivalent, or it draws the item model (a flat sprite) instead of the hat model.
			int hats = 0;
			for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
				if (item instanceof dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem) {
					dev.emi.trinkets.api.client.TrinketRendererRegistry
							.registerRenderer(item, HatTrinketRenderer.INSTANCE);
					hats++;
				}
			}
			int glasses = 0;
			for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
				if (item instanceof dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem) {
					dev.emi.trinkets.api.client.TrinketRendererRegistry
							.registerRenderer(item, StrangeGlassesRenderer.INSTANCE);
					glasses++;
				}
			}
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
					.info("Registered {} hat and {} glasses trinket renderers", hats, glasses);
		});
	}

	@SubscribeEvent
	public static void addGuiLayer(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "debug", new DebugOverlay());
		event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "quest", new QuestOverlay());
		event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "alchemy_hint", new AlchemyHintOverlay());
		event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "doll_glove", new DollGloveOverlay());
		event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "doll_attack_status",
				new DollAttackStatusOverlay());
	}

	@SubscribeEvent
	public static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
		event.register(TileTooltip.class, TileClientTooltip::new);
		event.register(InvTooltip.class, ClientInvTooltip::new);
		event.register(DollLoadoutTooltip.class, DollClientLoadoutTooltip::new);
		event.register(HakkeroTooltip.class, ClientHakkeroTooltip::new);
	}

	@SubscribeEvent
	public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
		event.registerLayerDefinition(RumiaModel.LAYER_LOCATION, RumiaModel::createBodyLayer);
		event.registerLayerDefinition(BlackBallModel.LAYER_LOCATION, BlackBallModel::createBodyLayer);
		event.registerLayerDefinition(SuwakoHatModel.SUWAKO, SuwakoHatModel::createSuwakoHat);
		event.registerLayerDefinition(SuwakoHatModel.STRAW, SuwakoHatModel::createStrawHat);
		event.registerLayerDefinition(FrogStrawHatModel.STRAW, FrogStrawHatModel::createHat);
	}

	/**
	 * Attaches the layers that vanilla has no slot renderer for. Called from the Fabric feature
	 * registration callback, which supplies one renderer at a time.
	 */
	@SuppressWarnings({"unchecked", "rawtypes"})
	/**
	 * Logs the player renderer's layer list once, so a duplicated or missing hat layer shows up in
	 * the log instead of being guessed at from a screenshot.
	 */
	public static void dumpLayers() {
		var minecraft = net.minecraft.client.Minecraft.getInstance();
		if (minecraft.player == null) return;
		var renderer = minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
		if (!(renderer instanceof LivingEntityRenderer<?, ?> living)) return;
		var layers = new java.util.ArrayList<String>();
		for (var layer : living.layers) layers.add(layer.getClass().getSimpleName());
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.info("player renderer layers: {}", layers);
	}

	public static void addCharacterLayers(EntityType<?> type, EntityRenderer<?> renderer) {
		if (type == EntityType.FROG && renderer instanceof FrogRenderer frog) {
			frog.addLayer(new FrogHatLayer<>(frog, net.minecraft.client.Minecraft.getInstance()
					.getEntityModels()));
		}
		if (renderer instanceof LivingEntityRenderer ler && ler.getModel() instanceof HumanoidModel) {
			ler.addLayer(new TouhouHatLayer<>(ler));
			ler.addLayer(new dev.xkmc.gensokyolegacy.content.client.model.StrangeGlassesLayer<>(ler));
			ler.addLayer(new IceWingsLayer<>(ler));
			ler.addLayer(new DevilScrollLayer<>(ler));
		}
	}

}
