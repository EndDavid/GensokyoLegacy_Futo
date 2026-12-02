package dev.xkmc.gensokyolegacy.init;

import net.minecraftforge.eventbus.impl.SimpleEventBus;

/**
 * Classes annotated with {@code @EventBusSubscriber}.
 *
 * <p>Forge discovered these by scanning mod jars and registered their {@code @SubscribeEvent}
 * methods automatically. The port cannot afford a full classpath scan at startup, so the list is
 * generated from the sources by {@code port/gen-subscribers.py} and registered explicitly. Any new
 * subscriber class must be regenerated into this list -- otherwise its handlers silently never run.
 *
 * <p>The list is split by side at generation time: a client-only subscriber cannot be loaded on a
 * dedicated server at all, so inspecting its annotation at runtime is not an option.
 */
public final class SubscriberRegistry {

	private SubscriberRegistry() {
	}

	public static void registerAll() {
		String[] classes = {
			"dev.xkmc.danmakuapi.content.entity.DanmakuTrackHandler",
			"dev.xkmc.danmakuapi.init.DanmakuAPI",
			"dev.xkmc.gensokyolegacy.compat.l2lib.SchedulerHandler",
			"dev.xkmc.gensokyolegacy.content.command.GLCommands",
			"dev.xkmc.gensokyolegacy.event.AnchorEventHandlers",
			"dev.xkmc.gensokyolegacy.event.DollEventHandlers",
			"dev.xkmc.gensokyolegacy.event.GLMetaEventHandlers",
			"dev.xkmc.gensokyolegacy.event.GhostEventHandlers",
			"dev.xkmc.gensokyolegacy.event.MiscEventHandlers",
			"dev.xkmc.gensokyolegacy.event.MobEffectEventHandlers",
			"dev.xkmc.gensokyolegacy.event.StunEventHandlers",
			"dev.xkmc.gensokyolegacy.event.TreasureBasketEventHandlers",
			"dev.xkmc.gensokyolegacy.event.MissingTowerEventHandlers",
			"dev.xkmc.gensokyolegacy.event.DevilScrollEventHandlers",
			"dev.xkmc.gensokyolegacy.content.command.StructureScan",
			"dev.xkmc.gensokyolegacy.init.GLCommonEvents",
			"dev.xkmc.gensokyolegacy.init.GensokyoLegacy",
			"dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler",
			"dev.xkmc.l2damagetracker.events.GeneralEventHandler",
			"dev.xkmc.l2itemselector.events.GeneralEventHandler",
			"dev.xkmc.l2itemselector.init.L2ItemSelector",
			"dev.xkmc.l2library.init.L2Library",
			"dev.xkmc.l2library.init.events.EffectSyncEvents",
			"dev.xkmc.l2library.init.events.GeneralEventHandler",
			"dev.xkmc.l2screentracker.init.L2ScreenTracker",
			"dev.xkmc.l2tabs.init.L2Tabs",
		};
		register(classes, "event subscribers");
	}

	/** Client-only subscribers; called from the client entrypoint. */
	public static void registerClient() {
		String[] classes = {
			"dev.xkmc.danmakuapi.init.BulletTextureLoader",
			"dev.xkmc.danmakuapi.init.DanmakuClient",
			"dev.xkmc.fastprojectileapi.render.ProjectileRenderHelper",
			"dev.xkmc.gensokyolegacy.client.GLClient",
			"dev.xkmc.gensokyolegacy.event.GLClientEventHandlers",
			"dev.xkmc.gensokyolegacy.event.PlayerRenderEvent",
			"dev.xkmc.gensokyolegacy.content.client.render.StrayDollLinkRenderer",
			"dev.xkmc.gensokyolegacy.init.GLClientTick",
			"dev.xkmc.l2damagetracker.init.L2DamageTrackerClient",
			"dev.xkmc.l2itemselector.events.ClientGeneralEventHandler",
			"dev.xkmc.l2itemselector.init.L2ItemSelectorClient",
			"dev.xkmc.l2library.init.L2LibraryClient",
			"dev.xkmc.l2library.init.events.ClientEffectRenderEvents",
			"dev.xkmc.l2library.init.events.ClientGeneralEventHandler",
			"dev.xkmc.l2screentracker.click.SlotClickEventHandler",
			"dev.xkmc.l2screentracker.init.L2ScreenTrackerClient",
			"dev.xkmc.l2tabs.init.L2TabsClient",
			"dev.xkmc.l2tabs.tabs.contents.TabInventory",
		};
		register(classes, "client event subscribers");
	}

	private static void register(String[] classes, String what) {
		int registered = 0;
		for (String name : classes) {
			try {
				SimpleEventBus.registerAnnotated(null, Class.forName(name, true,
						SubscriberRegistry.class.getClassLoader()));
				registered++;
			} catch (Throwable t) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.warn("Could not register {}: {}", what, name, t);
			}
		}
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.info("Registered {} {}", registered, what);
	}

}
