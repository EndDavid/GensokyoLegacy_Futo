package dev.xkmc.gensokyolegacy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Fabric client entrypoint.
 *
 * <p>Forge reached the client bridges through mod-bus events; here they are registered directly
 * (see {@link GLClientBridges}). {@link FMLClientSetupEvent} is posted on the first client tick so
 * every other mod's entrypoint has already run: client setup code reads state that TerraBlender and
 * friends initialise in their own entrypoints, and posting earlier crashed world creation.
 */
public class GLClientFabric implements ClientModInitializer {

	private static boolean clientSetupDone = false;

	private static int hatTicks = 0;

	private static int keyTicks = 0;

	private static int chairTicks = 0;

	private static int bedTicks = 0;

	private static int structTicks = 0;

	private static int dialogTicks = 0;

	private static int dlgStructTicks = 0;

	private static int coinTicks = 0;

	private static int cmdTicks = 0;

	private static int visitTicks = 0;

	private static String firstId(net.minecraft.server.MinecraftServer server, String name) {
		var key = net.minecraft.resources.ResourceKey.<net.minecraft.core.Registry<Object>>createRegistryKey(
				new net.minecraft.resources.ResourceLocation("gensokyolegacy", name));
		return server.registryAccess().registry(key)
				.flatMap(reg -> reg.keySet().stream().findFirst())
				.map(net.minecraft.resources.ResourceLocation::toString)
				.orElse("gensokyolegacy:none");
	}
	private static int coinId = -1;
	private static java.util.UUID coinUuid = null;

	// Client tick events: Forge fired these for the client and for every player on it.
	private static boolean prevAttackDown = false;
	static int clientTicks;

	private static int p0Ticks = 0;

	private static int p1Ticks = 0;

	private static int p2Ticks = 0;

	private static int reiTicks = 0;

	private static int trinketTicks = 0;

	private static int tabTicks = 0;

	private static int modelTicks = 0;

	private static int foodTicks = 0;

	private static int glassTicks = 0;

	private static int model3dTicks = 0;

	private static int menuTicks = 0;

	private static int joinTicks = 0;

	private static int eventTicks = 0;

	private static int reachTicks = 0;

	private static int rpgTicks = 0;

	private static int capTicks = 0;

	// Forge's client connection events: JOIN/DISCONNECT map directly, Clone is detected by the local
	// player instance changing (respawn or dimension change), which is exactly when Forge fired it.
	static final class PlayerSyncClient {

		private static net.minecraft.client.player.LocalPlayer lastPlayer = null;
		static int loggingIn, loggingOut, cloned;

		static void register() {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register(
					(handler, sender, client) -> {
						if (client.player == null) return;
						loggingIn++;
						net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
								new net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn(
										handler, client.player));
					});
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
					(handler, client) -> {
						loggingOut++;
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
								"p1test client: LoggingOut posted (player={})", client.player);
						// the player may already be gone here; the handlers only clear client caches
						net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
								new net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut(
										handler, client.player));
					});
		}

		static void tick(net.minecraft.client.Minecraft client) {
			var current = client.player;
			if (current == lastPlayer) return;
			if (current != null && lastPlayer != null && client.getConnection() != null) {
				cloned++;
				net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
						new net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone(
								client.getConnection(), lastPlayer, current));
			}
			lastPlayer = current;
		}

	}

	// Client half of P2: chunk load for the client level, and the item tooltip event.
	static final class P2ClientBridges {

		static int chunkLoad, tooltipCalls;

		static void register() {
			net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register(
					(level, chunk) -> {
						chunkLoad++;
						net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
								new net.minecraftforge.event.level.ChunkEvent.Load(level, chunk));
					});
			net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register(
					(stack, context, tooltip) -> {
						var player = net.minecraft.client.Minecraft.getInstance().player;
						tooltipCalls++;
						net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
								new net.minecraftforge.event.entity.player.ItemTooltipEvent(
										stack, player, tooltipLines(tooltip, stack, context),
										context.isAdvanced()));
					});
		}

		// The Fabric callback hands us the live list; the Forge event wants the same list, so the
		// helper only exists to keep the lambda readable.
		private static java.util.List<net.minecraft.network.chat.Component> tooltipLines(
				java.util.List<net.minecraft.network.chat.Component> live,
				net.minecraft.world.item.ItemStack stack,
				net.minecraft.world.item.TooltipFlag flags) {
			return live;
		}

	}

	private static void clientticks(net.minecraft.client.Minecraft client,
									net.minecraftforge.event.TickEvent.Phase phase) {
		var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
		if (phase == net.minecraftforge.event.TickEvent.Phase.START) clientTicks++;
		if (phase == net.minecraftforge.event.TickEvent.Phase.START) {
			bus.post(new net.minecraftforge.event.TickEvent.ClientTickEvent(phase));
		}
		if (client.level != null) {
			for (var player : client.level.players()) {
				bus.post(new net.minecraftforge.event.TickEvent.PlayerTickEvent(phase, player));
			}
		}
		if (phase == net.minecraftforge.event.TickEvent.Phase.END) {
			bus.post(new net.minecraftforge.event.TickEvent.ClientTickEvent(phase));
		}
	}

	// LeftClickEmpty has no Fabric callback: fire it on the attack key's rising edge with no target.
	private static void leftClickEmpty(net.minecraft.client.Minecraft client) {
		if (client.player == null || client.screen != null) return;
		boolean down = client.options.keyAttack.isDown();
		boolean miss = client.hitResult == null
				|| client.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
		if (down && !prevAttackDown && miss) {
			dev.xkmc.gensokyolegacy.event.InteractBridge.leftEmpty++;
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
					new net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty(client.player));
		}
		prevAttackDown = down;
	}

	@Override
	public void onInitializeClient() {
		// Must happen before the client setup event runs, or GLClient's hooks are not registered.
		dev.xkmc.gensokyolegacy.init.SubscriberRegistry.registerClient();

		// Registers the Fabric equivalent of Forge's forge:separate_transforms model loader; the
		// plugin itself only records which item model ids use that loader.
		dev.xkmc.gensokyolegacy.client.model.SeparateTransformsModelLoader.register();

		// Dev harness for lava swimming: -Pgllavaswim=none|affinity|fireres.
		dev.xkmc.gensokyolegacy.client.dev.LavaSwimHarness.register();

		// These four are IModBusEvent registration events: the handlers live on the mod bus, so post
		// them before the bridges read the lists they fill — otherwise every bridge sees an empty list
		// and silently registers nothing (HUD overlays, danmaku textures, item decorations, particles).
		var clientBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
		clientBus.post(new net.minecraftforge.client.event.RegisterClientReloadListenersEvent());
		clientBus.post(new net.minecraftforge.client.event.RegisterGuiOverlaysEvent());
		clientBus.post(new net.minecraftforge.client.event.RegisterItemDecorationsEvent());
		clientBus.post(new net.minecraftforge.client.event.RegisterParticleProvidersEvent());
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
				"ClientRegistrationEvents: listeners={} overlays={} decorations={}",
				net.minecraftforge.client.event.ClientRegistration.RELOAD_LISTENERS.size(),
				net.minecraftforge.client.event.ClientRegistration.OVERLAYS.size(),
				net.minecraftforge.client.event.RegisterItemDecorationsEvent.ENTRIES.size());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK
				.register(client -> {
					clientticks(client, net.minecraftforge.event.TickEvent.Phase.START);
					dev.xkmc.gensokyolegacy.init.LevelTickBridge.post(client.level, true);
				});
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK
				.register(client -> {
					clientticks(client, net.minecraftforge.event.TickEvent.Phase.END);
					PlayerSyncClient.tick(client);
					dev.xkmc.gensokyolegacy.init.LevelTickBridge.post(client.level, false);
					leftClickEmpty(client);
				});
		dev.xkmc.gensokyolegacy.client.RenderStageBridge.register();
		PlayerSyncClient.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register(
				(entity, world) -> {
					if (entity instanceof net.minecraft.world.entity.LivingEntity living)
						dev.xkmc.gensokyolegacy.init.DamageAttributes.apply(living);
				});
		P2ClientBridges.register();

		// Fabric requires key bindings before GameOptions is initialised, so the mod-bus event cannot
		// be used here: fill the table directly and hand it to Fabric during client init.
		dev.xkmc.l2itemselector.init.L2ItemSelectorClient.registerKeyMaps(
				new net.minecraftforge.client.event.RegisterKeyMappingsEvent());
		GLClientBridges.registerKeyMappings();

		GLClientBridges.registerOverlays();
		GLClientBridges.registerReloadListeners();
		GLClientBridges.registerColorProviders();
		GLClientBridges.registerItemDecorations();
		GLClientBridges.registerParticleProviders();

		// Forge called Item#initializeClient once per item at client startup.
		ClientExtensions.registerAll();

		// Audit/диагностика runs when the main menu is up, i.e. once models are baked.
		ModelAudit.schedule();

		// Dev-only harness: -Dgl.hattest=true auto-equips suwako_hat so the head render can be
		// checked without clicking through the inventory.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.shot") == null || !client.isSameThread()) return;
			if (client.player == null) return;
			client.options.pauseOnLostFocus = false;
			if (client.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON) {
				client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			}
			var head = client.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
			if (head.isEmpty() && System.getProperty("gl.hattest") != null) {
				client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
						new net.minecraft.world.item.ItemStack(
								dev.xkmc.gensokyolegacy.init.registrate.GLItems.SUWAKO_HAT.get()));
				client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			}
			// Grab one frame so the head render can be inspected without a manual screenshot.
			if (hatTicks++ == 120) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, "hattest.png",
						client.getMainRenderTarget(), component -> { });
				client.options.pauseOnLostFocus = true;
				client.options.save();
			}
		});

		// Dev harness: -Dgl.keytest=true presses sneak programmatically, to tell a broken key
		// dispatch apart from a broken sneak path.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.keytest") == null || client.player == null) return;
			// A paused single-player world does not tick the player, so the input state never updates.
			client.options.pauseOnLostFocus = false;
			keyTicks++;
			if (keyTicks == 40) {
				net.minecraft.client.KeyMapping.set(client.options.keyShift.getDefaultKey(), true);
			} else if (keyTicks == 46) {
				// Give KeyboardInput a few ticks to translate the mapping state into the input flags.
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
						"keytest: mappingDown={} playerCrouching={} pose={}",
						client.options.keyShift.isDown(), client.player.isShiftKeyDown(),
						client.player.getPose());
				net.minecraft.client.KeyMapping.set(client.options.keyShift.getDefaultKey(), false);
			}
		});

		// Dev harness: -Dgl.chairtest=true places a chair on the server, then performs a real client
		// click on it and reports the resulting server state.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.chairtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			chairTicks++;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			if (chairTicks == 40) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var pos = sp.blockPosition();
					var chair = net.minecraft.core.registries.BuiltInRegistries.BLOCK
							.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", System.getProperty("gl.chairblock", "oak_chair")));
					sp.serverLevel().setBlockAndUpdate(pos, chair.defaultBlockState());
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("chairtest: placed {}", sp.serverLevel().getBlockState(pos));
				});
			} else if (chairTicks == 80) {
				var player = client.player;
				var pos = player.blockPosition();
				var hit = new net.minecraft.world.phys.BlockHitResult(
						player.position(), net.minecraft.core.Direction.UP, pos, false);
				var result = client.gameMode.useItemOn(player,
						net.minecraft.world.InteractionHand.MAIN_HAND, hit);
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("chairtest(client click at {}): result={} clientBlock={} clientVehicle={}",
								pos, result, client.level.getBlockState(pos), player.getVehicle());
			} else if (chairTicks == 100) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("chairtest(client after click): vehicle={} pos={}",
								client.player.getVehicle(), client.player.position());
			} else if (chairTicks == 115) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var pos = sp.blockPosition();
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
							"chairtest(server after click): vehicle={} seats={} block={}",
							sp.getVehicle(),
							sp.serverLevel().getEntitiesOfClass(
									dev.xkmc.gensokyolegacy.content.block.deco.seat.ChairEntity.class,
									new net.minecraft.world.phys.AABB(pos).inflate(3)).size(),
							sp.serverLevel().getBlockState(pos));
				});
			}
		});

		// Dev harness: -Dgl.bedtest=true places a youkai bed; used to confirm the block entity ticks.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.bedtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			if (bedTicks++ != 40) return;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			server.execute(() -> {
				if (server.getPlayerList().getPlayers().isEmpty()) return;
				var sp = server.getPlayerList().getPlayers().get(0);
				var pos = sp.blockPosition();
				var bed = net.minecraft.core.registries.BuiltInRegistries.BLOCK
						.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", "reimu_bed"));
				sp.serverLevel().setBlockAndUpdate(pos, bed.defaultBlockState());
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("bedtest: placed {} be={}", sp.serverLevel().getBlockState(pos),
								sp.serverLevel().getBlockEntity(pos));
			});
		});

		// Dev harness: -Dgl.structtest=true teleports to the nearest cirno_nest and reports whether its
		// beds link to the structure (that link is what lets the structure spawn its visitor).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.structtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			structTicks++;
			if (structTicks == 40) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var reg = sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
					var holder = reg.getHolder(net.minecraft.resources.ResourceKey.create(
							net.minecraft.core.registries.Registries.STRUCTURE,
							new net.minecraft.resources.ResourceLocation("gensokyolegacy", "cirno_nest")));
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					log.info("structtest: holder present={}", holder.isPresent());
					if (holder.isEmpty()) return;
					var tag = net.minecraft.tags.TagKey.create(
							net.minecraft.core.registries.Registries.STRUCTURE,
							new net.minecraft.resources.ResourceLocation("gensokyolegacy",
									System.getProperty("gl.structure", "cirno_nest")));
					var found = sl.findNearestMapStructure(tag, sp.blockPosition(), 256, false);
					log.info("structtest: nearest={}", found);
					if (found == null) return;
					var pos = found;
					// Force the chunk to load first: an unloaded column reports the void height.
					sl.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
					int surface = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
							pos.getX(), pos.getZ());
					sp.teleportTo(sl, pos.getX() + 0.5, surface + 1, pos.getZ() + 0.5,
							sp.getYRot(), sp.getXRot());
				});
			} else if (structTicks == 300) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var beds = sl.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,
							new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(48));
					int bedCount = 0, linked = 0;
					for (var pos : net.minecraft.core.BlockPos.betweenClosed(
							sp.blockPosition().offset(-48, -32, -48), sp.blockPosition().offset(48, 32, 48))) {
						var be = sl.getBlockEntity(pos);
						if (be instanceof dev.xkmc.gensokyolegacy.content.block.base.LocatedBlockEntity located) {
							bedCount++;
							if (located.linked()) linked++;
						}
					}
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
							"structtest: at={} locatedBlocks={} linked={} youkaiNearby={}",
							sp.blockPosition(), bedCount, linked,
							sl.getEntitiesOfClass(dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity.class,
									new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(64)).size());
				});
			}
		});

		// Dev harness: -Dgl.dialogtest=true spawns a character, right-clicks it on the server and
		// reports whether the dialogue screen opened on the client.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.dialogtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			dialogTicks++;
			if (dialogTicks == 40) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
							.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", "cirno"));
					var youkai = type.create(sp.serverLevel());
					if (youkai != null) {
						youkai.moveTo(sp.getX() + 2, sp.getY(), sp.getZ(), 0, 0);
						sp.serverLevel().addFreshEntity(youkai);
					}
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("dialogtest: spawned {}", youkai);
				});
			} else if (dialogTicks == 80) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var list = sp.serverLevel().getEntitiesOfClass(
							dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity.class,
							new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(8));
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					if (list.isEmpty()) { log.info("dialogtest: no youkai nearby"); return; }
					var target = list.get(0);
					var result = sp.interactOn(target, net.minecraft.world.InteractionHand.MAIN_HAND);
					log.info("dialogtest: interact={} result={} target={}", target, result,
							target.getClass().getSimpleName());
				});
			} else if (dialogTicks == 110) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("dialogtest: client screen={}",
								client.screen == null ? "null" : client.screen.getClass().getName());
			} else if (dialogTicks == 140) {
				// Click the first option through the screen's own handler, which sends
				// DialogClickToServer — that exercises the client -> server direction too.
				if (client.screen instanceof dev.xkmc.gensokyolegacy.content.ui.dialog.DialogScreen screen) {
					boolean clicked = false;
					try {
						var m = dev.xkmc.gensokyolegacy.content.ui.dialog.DialogScreen.class
								.getDeclaredMethod("click", int.class);
						m.setAccessible(true);
						clicked = (Boolean) m.invoke(screen, 0);
					} catch (Throwable t) {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.warn("dialogtest: click failed", t);
					}
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("dialogtest: clicked first option={}", clicked);
				}
			} else if (dialogTicks == 175) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("dialogtest: after click screen={}",
								client.screen == null ? "null" : client.screen.getClass().getName());
			}
		});

		// Dev harness: -Dgl.loottest=true reports how many global loot modifiers were decoded after
		// joining a world (the manager decodes them on the data reload, not at startup).
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			if (System.getProperty("gl.loottest") == null) return;
			var manager = io.github.fabricators_of_create.porting_lib.loot.LootModifierManager
					.getLootModifierManager();
			var all = manager.getAllLootMods();
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"accessorcheck: clientLevel={} serverLevel={}",
					client.level instanceof dev.xkmc.fastprojectileapi.mixin.ClientLevelAccessor,
					client.getSingleplayerServer() == null ? "no-server"
							: client.getSingleplayerServer().overworld()
									instanceof dev.xkmc.fastprojectileapi.mixin.ServerLevelAccessor);
			new Thread(() -> {
				try {
					Thread.sleep(4000);
					var srv = client.getSingleplayerServer();
					if (srv == null) return;
					srv.execute(() -> {
						var pl = srv.getPlayerList().getPlayers().get(0);
						try {
							// mobAttack goes through DamageSources#source -> CreateSourceEvent, which is
							// the path that used to throw (ResourceKey in a natural-order TreeMap).
							var hurt = pl.hurt(pl.damageSources().mobAttack(pl), 1.0F);
							org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
									.info("damagetest: ok hurt={} health={}", hurt, pl.getHealth());
						} catch (Throwable t) {
							org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
									.info("damagetest: failed {}", t);
						}
					});
				} catch (Throwable ignored) {
				}
			}, "damagetest").start();
			var access = client.level.registryAccess();
			for (var name : new String[]{"dialog", "dialog_starter", "quest", "trade"}) {
				var key = net.minecraft.resources.ResourceKey.createRegistryKey(
						new net.minecraft.resources.ResourceLocation("gensokyolegacy", name));
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
						"dynreg {} -> {}", name, access.registry(key).map(r -> r.size()).orElse(-1));
			}
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"loottest: {} global loot modifiers loaded", all.size());
			int i = 0;
			for (var mod : all) {
				if (i++ >= 5) break;
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("loottest:  {}", mod.getClass().getSimpleName());
			}
		});

		// Dev harness: -Dgl.dialogatstructure=true teleports to cirno_nest, waits for its visitor to
		// spawn, right-clicks her and reports the topic list the client receives.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.dialogatstructure") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			dlgStructTicks++;
			if (dlgStructTicks == 40) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var tag = net.minecraft.tags.TagKey.create(
							net.minecraft.core.registries.Registries.STRUCTURE,
							new net.minecraft.resources.ResourceLocation("gensokyolegacy",
							System.getProperty("gl.structure", "alice_house")));
					var found = sl.findNearestMapStructure(tag, sp.blockPosition(), 256, false);
					if (found == null) {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("dialogstruct: no structure found");
						return;
					}
					sl.getChunk(found.getX() >> 4, found.getZ() >> 4);
					int surface = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
							found.getX(), found.getZ());
					sp.teleportTo(sl, found.getX() + 0.5, surface + 1, found.getZ() + 0.5,
							sp.getYRot(), sp.getXRot());
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("dialogstruct: teleported to {} surface={}", found, surface);
				});
			} else if (dlgStructTicks == 700) {
				server.execute(() -> {
					if (server.getPlayerList().getPlayers().isEmpty()) return;
					var sp = server.getPlayerList().getPlayers().get(0);
					var list = sp.serverLevel().getEntitiesOfClass(
							dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity.class,
							new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(32));
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					log.info("dialogstruct: youkai nearby={}", list.size());
					if (list.isEmpty()) return;
					var target = list.get(0);
					target.teleportTo(sp.getX(), sp.getY(), sp.getZ());
					var result = sp.interactOn(target, net.minecraft.world.InteractionHand.MAIN_HAND);
					log.info("dialogstruct: interact={} result={}", target.getClass().getSimpleName(), result);
				});
			}
		});

		// Dev harness: -Dgl.cointest=true spawns a thrown coin the way the item does and reports the
		// entity's lifecycle on both sides (alive? removed? ticking?).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.cointest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			coinTicks++;
			if (coinTicks == 55 && client.level != null) {
				client.level.setDayTime(6000);
			}
			if (coinTicks == 60) {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var stack = new net.minecraft.world.item.ItemStack(
							dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.get());
					sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
					var before = sp.serverLevel().getEntitiesOfClass(
							dev.xkmc.gensokyolegacy.content.entity.misc.CoinDanmakuBulletEntity.class,
							new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(4));
					stack.use(sp.serverLevel(), sp, net.minecraft.world.InteractionHand.MAIN_HAND);
					var after = sp.serverLevel().getEntitiesOfClass(
							dev.xkmc.gensokyolegacy.content.entity.misc.CoinDanmakuBulletEntity.class,
							new net.minecraft.world.phys.AABB(sp.blockPosition()).inflate(4));
					after.removeAll(before);
					if (!after.isEmpty()) {
						var coin = after.get(0);
						coinId = coin.getId();
						coinUuid = coin.getUUID();
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: thrown id={} at {}", coinId, coin.position());
					} else {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: no bullet spawned");
					}
				});
			} else if (coinTicks == 62) {
				// park the coin three blocks in front of the camera so the screenshot is unambiguous
				// Move the *client* copy: the entity updates rarely, so a server-side move never reaches
				// the client. This makes the screenshot show exactly what the renderer draws.
				var ce2 = client.level.getEntity(coinId);
				if (ce2 != null) {
					ce2.setPos(client.player.getEyePosition().add(client.player.getLookAngle().scale(3)));
					ce2.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
					ce2.xOld = ce2.getX();
					ce2.yOld = ce2.getY();
					ce2.zOld = ce2.getZ();
				}
			} else if (coinTicks == 65 || coinTicks == 75 || coinTicks == 95) {
				var tick = coinTicks;
				var ce = client.level.getEntity(coinId);
				String renderer = "none";
				try {
					renderer = ce == null ? "no-entity"
							: String.valueOf(client.getEntityRenderDispatcher().getRenderer(ce) != null);
				} catch (Throwable t) {
					renderer = "error:" + t;
				}
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
						"cointest client t={} entity={} renderer={}", tick,
						ce == null ? "null" : ce.getId() + "@" + ce.position(), renderer);
				if (tick == 65) {
					try {
						var cache = dev.xkmc.danmakuapi.content.virtual.ClientDanmakuCache.get(client.level);
						var field = cache.getClass().getDeclaredField("all");
						field.setAccessible(true);
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: render cache size={}",
										((java.util.List<?>) field.get(cache)).size());
					} catch (Throwable t) {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: cache probe failed {}", t);
					}
					try {
						net.minecraft.client.Screenshot.grab(client.gameDirectory,
								client.getMainRenderTarget(), c -> {
								});
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: screenshot taken");
					} catch (Throwable t) {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
								.info("cointest: screenshot failed {}", t);
					}
				}
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var e = sp.serverLevel().getEntity(coinUuid);
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
							"cointest server t={} entity={}", tick,
							e == null ? "null" : e.getId() + "@" + e.position() + " removed=" + e.isRemoved());
				});
			}
		});

		// Dev harness: -Dgl.cmdtest=true runs every /gensokyo branch as an op and reports failures.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.cmdtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			cmdTicks++;
			if (cmdTicks != 100) return;
			server.execute(() -> {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				var sp = server.getPlayerList().getPlayers().get(0);
				var src = sp.createCommandSourceStack().withPermission(4).withSuppressedOutput();
				var dispatcher = server.getCommands().getDispatcher();
				String q = firstId(server, "quest");
				String t = firstId(server, "trade");
				log.info("cmdtest: quest={} trade={}", q, t);
				// put a large table in front of the player and aim at it, so the party branches have
				// the table their planner requires
				var tablePos = sp.blockPosition().relative(sp.getDirection(), 2);
				var tableTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
						new net.minecraft.resources.ResourceLocation("gensokyolegacy", "large_table"));
				sp.serverLevel().registryAccess()
						.registryOrThrow(net.minecraft.core.registries.Registries.BLOCK)
						.getTag(tableTag)
						.flatMap(tag -> tag.stream().findFirst())
						.ifPresent(holder -> sp.serverLevel().setBlockAndUpdate(tablePos,
								holder.value().defaultBlockState()));
				var eye = sp.getEyePosition();
				var target = net.minecraft.world.phys.Vec3.atCenterOf(tablePos);
				var d = target.subtract(eye).normalize();
				sp.setYRot((float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90);
				sp.setXRot((float) (-Math.asin(d.y) * 180 / Math.PI));
				log.info("cmdtest: table at {} aimed at {} tag={} placed={} pick={}",
						tablePos, sp.getLookAngle(),
						tableTag != null && sp.serverLevel().getBlockState(tablePos)
								.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
										new net.minecraft.resources.ResourceLocation("gensokyolegacy", "large_table"))),
						sp.serverLevel().getBlockState(tablePos),
						sp.pick(8, 0, false));
				String[] cmds = {
						"gensokyo character gensokyolegacy:cirno info " + sp.getGameProfile().getName(),
						"gensokyo character gensokyolegacy:cirno reputation " + sp.getGameProfile().getName() + " set 50",
						"gensokyo character gensokyolegacy:cirno reputation " + sp.getGameProfile().getName() + " add 10",
						"gensokyo character gensokyolegacy:cirno reputation " + sp.getGameProfile().getName() + " setCap 80",
						"gensokyo character gensokyolegacy:cirno reputation " + sp.getGameProfile().getName() + " reset",
						"gensokyo character gensokyolegacy:kirisame_marisa quest " + sp.getGameProfile().getName() + " " + q + " info",
						"gensokyo character gensokyolegacy:kirisame_marisa quest " + sp.getGameProfile().getName() + " " + q + " start",
						"gensokyo character gensokyolegacy:kirisame_marisa quest " + sp.getGameProfile().getName() + " " + q + " complete",
						"gensokyo character gensokyolegacy:kirisame_marisa quest " + sp.getGameProfile().getName() + " " + q + " reset",
						"gensokyo character gensokyolegacy:kirisame_marisa trade " + sp.getGameProfile().getName() + " " + t + " info",
						"gensokyo character gensokyolegacy:kirisame_marisa trade " + sp.getGameProfile().getName() + " " + t + " restock",
						"gensokyo character gensokyolegacy:cirno completeAll " + sp.getGameProfile().getName(),
						"gensokyo character gensokyolegacy:cirno restockAll " + sp.getGameProfile().getName(),
						"gensokyo character gensokyolegacy:cirno reset " + sp.getGameProfile().getName(),
						"gensokyo quest " + sp.getGameProfile().getName() + " " + q + " info",
						"gensokyo trade " + sp.getGameProfile().getName() + " restockAll",
						"gensokyo completeAll " + sp.getGameProfile().getName(),
						"gensokyo resetAll " + sp.getGameProfile().getName(),
						"gensokyo visit info",
						"gensokyo visit end",
						"gensokyo party " + sp.getGameProfile().getName() + " info",
						"gensokyo party " + sp.getGameProfile().getName() + " preview",
						"gensokyo party " + sp.getGameProfile().getName() + " end",
				};
				for (var cmd : cmds) {
					try {
						int r = dispatcher.execute(cmd, src);
						log.info("cmdtest OK   [{}] = {}", cmd, r);
					} catch (Throwable e) {
						log.info("cmdtest FAIL [{}] : {}", cmd, e);
					}
				}
			});
		});

		// Dev harness: -Dgl.visitcmd=true teleports into a structure home, then runs the visit branches.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.visitcmd") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			visitTicks++;
			if (visitTicks == 60) {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
							new net.minecraft.resources.ResourceLocation("gensokyolegacy",
									System.getProperty("gl.structure", "alice_house")));
					var found = sl.findNearestMapStructure(tag, sp.blockPosition(), 256, false);
					if (found == null) return;
					sl.getChunk(found.getX() >> 4, found.getZ() >> 4);
					int surface = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
							found.getX(), found.getZ());
					sp.teleportTo(sl, found.getX() + 0.5, surface + 1, found.getZ() + 0.5,
							sp.getYRot(), sp.getXRot());
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("visitcmd: teleported to {} surface={}", found, surface);
				});
			} else if (visitTicks == 260) {
				server.execute(() -> {
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					var sp = server.getPlayerList().getPlayers().get(0);
					var src = sp.createCommandSourceStack().withPermission(4).withSuppressedOutput();
					var dispatcher = server.getCommands().getDispatcher();
					String[] cmds = {
							"gensokyo visit info",
							"gensokyo visit gensokyolegacy:cirno",
							"gensokyo visit info",
							"gensokyo visit end",
					};
					for (var cmd : cmds) {
						try {
							log.info("visitcmd OK   [{}] = {}", cmd, dispatcher.execute(cmd, src));
						} catch (Throwable e) {
							log.info("visitcmd FAIL [{}] : {}", cmd, e);
						}
					}
					// the forced visitor needs time to arrive before it can be dismissed
					new Thread(() -> {
						try {
							Thread.sleep(8000);
						} catch (InterruptedException ignored) {
						}
						server.execute(() -> {
							var pl = server.getPlayerList().getPlayers().get(0);
							var near = pl.serverLevel().getEntitiesOfClass(
									dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity.class,
									new net.minecraft.world.phys.AABB(pl.blockPosition()).inflate(64));
							log.info("visitcmd scan: {} youkai in 64 blocks", near.size());
							for (var y : near) {
								log.info("visitcmd scan:  {} at {} visiting={} dist={}",
										y.getType(), y.blockPosition(),
										y.isVisiting(), Math.sqrt(y.distanceToSqr(pl)));
							}
							for (var cmd : new String[]{"gensokyo visit info", "gensokyo visit end"}) {
								try {
									log.info("visitcmd late OK   [{}] = {}",
											cmd, dispatcher.execute(cmd, src));
								} catch (Throwable e) {
									log.info("visitcmd late FAIL [{}] : {}", cmd, e);
								}
							}
						});
					}, "visitlate").start();
				});
			}
		});

		// Dev harness: -Dgl.p0test=true verifies the P0 bridges (tick events, interaction events, spawns).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.p0test") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			p0Ticks++;
			if (p0Ticks == 60) {
				// drive a real right-click-on-block and left-click-on-block through the client
				// drive both client interaction entry points against the block under the player
				var pos = client.player.blockPosition().below();
				var block = new net.minecraft.world.phys.BlockHitResult(
						net.minecraft.world.phys.Vec3.atCenterOf(pos),
						net.minecraft.core.Direction.UP, pos, false);
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("p0test: hitResult={} driving pos={}", client.hitResult, pos);
				client.gameMode.useItemOn(client.player, net.minecraft.world.InteractionHand.MAIN_HAND, block);
				client.gameMode.startDestroyBlock(pos, net.minecraft.core.Direction.UP);
				// rightItem: use the held item with no block in front
				client.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
						new net.minecraft.world.item.ItemStack(
								dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.get()));
				client.gameMode.useItem(client.player, net.minecraft.world.InteractionHand.MAIN_HAND);
				// entity: right-click a character
				var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
						.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", "cirno"));
				var youkai = type.create(client.level);
				if (youkai != null) {
					youkai.setPos(client.player.getX() + 1, client.player.getY(), client.player.getZ());
					client.level.addFreshEntity(youkai);
					client.gameMode.interactAt(client.player, youkai,
							new net.minecraft.world.phys.EntityHitResult(youkai),
							net.minecraft.world.InteractionHand.MAIN_HAND);
					client.gameMode.interact(client.player, youkai,
							net.minecraft.world.InteractionHand.MAIN_HAND);
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("p0test: rightItem/entity driven with {}", youkai);
				}
			} else if (p0Ticks == 55) {
				// spawn server-side so the client gets a real entity and the use-entity packet is valid
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
							.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", "cirno"));
					var e = type.create(sp.serverLevel());
					if (e != null) {
						e.setPos(sp.getX() + 1, sp.getY(), sp.getZ());
						sp.serverLevel().addFreshEntity(e);
					}
				});
			} else if (p0Ticks == 75) {
				// entity event: right-click the synced character (client -> packet -> server callback)
				var list = client.level.getEntitiesOfClass(
						dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity.class,
						new net.minecraft.world.phys.AABB(client.player.blockPosition()).inflate(8));
				if (!list.isEmpty()) {
					var target = list.get(0);
					client.gameMode.interactAt(client.player, target,
							new net.minecraft.world.phys.EntityHitResult(target),
							net.minecraft.world.InteractionHand.MAIN_HAND);
					client.gameMode.interact(client.player, target,
							net.minecraft.world.InteractionHand.MAIN_HAND);
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("p0test: entity via packet -> {}", target);
				}
			} else if (p0Ticks == 85) {
				// left-click-empty: look at the sky so the ray misses, then hold attack for two ticks
				client.player.setXRot(-90);
				client.player.setYRot(0);
			} else if (p0Ticks == 87) {
				client.options.keyAttack.setDown(true);
			} else if (p0Ticks == 89) {
				client.options.keyAttack.setDown(false);
			} else if (p0Ticks == 100) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				log.info("p0test ticks: server={} player={} client={}",
						dev.xkmc.gensokyolegacy.init.TickBridge.serverTicks,
						dev.xkmc.gensokyolegacy.init.TickBridge.playerTicks, clientTicks);
				log.info("p0test interact: rightBlock={} rightItem={} leftBlock={} entity={} leftEmpty={}",
						dev.xkmc.gensokyolegacy.event.InteractBridge.rightBlock,
						dev.xkmc.gensokyolegacy.event.InteractBridge.rightItem,
						dev.xkmc.gensokyolegacy.event.InteractBridge.leftBlock,
						dev.xkmc.gensokyolegacy.event.InteractBridge.entityInteract,
						dev.xkmc.gensokyolegacy.event.InteractBridge.leftEmpty);
				server.execute(() -> {
					var biomes = server.registryAccess()
							.registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
					int fairy = 0, ghost = 0;
					for (var biome : biomes) {
						for (var spawn : biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE)
								.unwrap()) {
							var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
									.getKey(spawn.type);
							if (key.getPath().equals("plain_fairy")) fairy++;
							if (key.getPath().equals("stray_ghost")) ghost++;
						}
					}
					log.info("p0test spawns: biomes with plain_fairy={} stray_ghost={}", fairy, ghost);
				});
			}
		});

		// Dev harness: -Dgl.p1test=true drives login/tracking/respawn and reports the event counters.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.p1test") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			p1Ticks++;
			if (p1Ticks == 60) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				log.info("p1test join: login={} tracking={}",
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.login,
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.startTracking);
			} else if (p1Ticks == 70) {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
							.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", "cirno"));
					var e = type.create(sp.serverLevel());
					if (e != null) {
						e.setPos(sp.getX() + 2, sp.getY(), sp.getZ());
						sp.serverLevel().addFreshEntity(e);
					}
				});
			} else if (p1Ticks == 100) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				log.info("p1test tracking: start={} stop={}",
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.startTracking,
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.stopTracking);
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					server.getPlayerList().respawn(sp, false);
				});
			} else if (p1Ticks == 190) {
				// quit gracefully so the disconnect path (LoggingOut / PlayerLoggedOutEvent) runs
				var conn = client.getConnection();
				if (conn != null) conn.getConnection().disconnect(
						net.minecraft.network.chat.Component.literal("p1test quit"));
			} else if (p1Ticks == 160) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				log.info("p1test client: LoggingIn={} Clone={} LoggingOut={}",
						PlayerSyncClient.loggingIn, PlayerSyncClient.cloned, PlayerSyncClient.loggingOut);
				log.info("p1test respawn: clone={} respawn={} start={} stop={}",
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.clone,
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.respawn,
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.startTracking,
						dev.xkmc.gensokyolegacy.init.PlayerSyncBridge.stopTracking);
			}
		});

		// Dev harness: -Dgl.p2test=true drives the P2 paths and reports the counters.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.p2test") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var server = client.getSingleplayerServer();
			if (server == null) return;
			p2Ticks++;
			if (p2Ticks == 60) {
				// tooltip: ask for an item's lines, which runs the Fabric tooltip callback
				var stack = new net.minecraft.world.item.ItemStack(
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.get());
				stack.getTooltipLines(client.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL);
			} else if (p2Ticks == 70) {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					// effect applicable + expired
					sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
							net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 2, 0));
					// pickup
					var item = new net.minecraft.world.entity.item.ItemEntity(sl,
							sp.getX(), sp.getY(), sp.getZ(), new net.minecraft.world.item.ItemStack(
							net.minecraft.world.item.Items.STONE, 1));
					sl.addFreshEntity(item);
					item.playerTouch(sp);
					// attack + crit + xp drop: a vanilla mob, hit while the player is falling
					var zombieType = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
							.get(new net.minecraft.resources.ResourceLocation("minecraft", "zombie"));
					var zombie = zombieType.create(sl);
					if (zombie != null) {
						zombie.setPos(sp.getX() + 1, sp.getY(), sp.getZ());
						sl.addFreshEntity(zombie);
						sp.setPos(sp.getX(), sp.getY() + 2, sp.getZ());
						sp.fallDistance = 1.0F;
						sp.setOnGround(false);
						sp.attack(zombie);                        // AttackEntityEvent + CriticalHitEvent
						zombie.hurt(sp.damageSources().playerAttack(sp), 1000F);   // dies -> xp drop
						sp.setPos(sp.getX(), sp.getY() - 2, sp.getZ());
						sp.setOnGround(true);
						log.info("p2test: zombie dead={} xpDone",
								zombie instanceof net.minecraft.world.entity.LivingEntity le && le.isDeadOrDying());
					}
					// shield block: raise the shield this tick, take the hit next tick
					var shield = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD);
					sp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, shield);
					sp.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
					log.info("p2test: blocking={} useItem={}", sp.isBlocking(), sp.getUseItem());
					// anvil: build a menu and let vanilla recompute the result
					var menu = new net.minecraft.world.inventory.AnvilMenu(1, sp.getInventory());
					menu.setItem(0, 0, new net.minecraft.world.item.ItemStack(
							net.minecraft.world.item.Items.DIAMOND_SWORD));
					menu.setItem(1, 0, new net.minecraft.world.item.ItemStack(
							net.minecraft.world.item.Items.DIAMOND));
					menu.createResult();
					log.info("p2test: driven");
				});
			} else if (p2Ticks == 80) {
				server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					// shield attacker in front of the player: the source position must be in front of
					// the blocker, and a self-attack has a degenerate (zero) source offset
					var sl = sp.serverLevel();
					var zt = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
							.get(new net.minecraft.resources.ResourceLocation("minecraft", "zombie"));
					var z = zt.create(sl);
					if (z != null) {
						var at = sp.getEyePosition().add(sp.getLookAngle().scale(2));
						z.setPos(at.x, sp.getY(), at.z);
						sl.addFreshEntity(z);
						var src = z.damageSources().mobAttack(
								(net.minecraft.world.entity.LivingEntity) z);
						log.info("p2test crit/shield/xp: blocking={} shielded={}",
								sp.isBlocking(), sp.isDamageSourceBlocked(src));
						sp.hurt(src, 4F);
					}
				});
			} else if (p2Ticks == 130) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				log.info("p2test combat: attack={} crit={} shield={} xpDrop={} hurtSeen={}",
						dev.xkmc.gensokyolegacy.init.P2Counters.attack,
						dev.xkmc.gensokyolegacy.init.P2Counters.crit,
						dev.xkmc.gensokyolegacy.init.P2Counters.shield,
						dev.xkmc.gensokyolegacy.init.P2Counters.xpDrop,
						dev.xkmc.gensokyolegacy.init.P2Counters.hurtSeen);
				log.info("p2test world: chunkLoad={} watch={} unwatch={} datapack={} unload={}",
						dev.xkmc.gensokyolegacy.init.P2Bridges.chunkLoad,
						dev.xkmc.gensokyolegacy.init.P2Bridges.watch,
						dev.xkmc.gensokyolegacy.init.P2Bridges.unwatch,
						dev.xkmc.gensokyolegacy.init.P2Bridges.datapackSync,
						dev.xkmc.gensokyolegacy.init.P2Bridges.levelUnload);
				log.info("p2test misc: applicable={} expired={} pickup={} anvil={} tooltip={}",
						dev.xkmc.gensokyolegacy.init.P2Counters.applicable,
						dev.xkmc.gensokyolegacy.init.P2Counters.expired,
						dev.xkmc.gensokyolegacy.init.P2Counters.pickup,
						dev.xkmc.gensokyolegacy.init.P2Counters.anvil,
						P2ClientBridges.tooltipCalls);
			}
		});

		// Dev harness: -Dgl.reishot=true opens a mod category in REI and screenshots it.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.reishot") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			reiTicks++;
			if (reiTicks == 60) {
				try {
					var builder = me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder();
					builder.addCategory(switch (System.getProperty("gl.reicat", "alchemy")) {
						case "trade" -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.TRADE;
						case "quest" -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.QUEST;
						case "gift" -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.GIFT;
						case "interaction" -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.INTERACTION;
						case "shelf" -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.SHELF_OFFER;
						default -> dev.xkmc.gensokyolegacy.compat.rei.GensokyoLegacyIds.ALCHEMY;
					});
					boolean opened = me.shedaniel.rei.api.client.ClientHelper.getInstance()
							.openView(builder);
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("reishot: opened={}", opened);
				} catch (Throwable t) {
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("reishot: failed {}", t);
				}
			} else if (reiTicks == 80) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("reishot: captured");
			}
		});

		// Dev harness: -Dgl.trinkettest=true reports the Trinkets registration and opens the screens.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.trinkettest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			trinketTicks++;
			if (trinketTicks == 40) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				var hat = dev.xkmc.gensokyolegacy.init.registrate.GLItems.SUWAKO_HAT.get();
				var api = dev.emi.trinkets.api.TrinketsApi.getTrinket(hat);
				log.info("trinkettest: registered={} trinket={}", api != null, api);
				log.info("trinkettest: slotLoader={} entitySlots={} playerSlots={}",
						dev.emi.trinkets.data.SlotLoader.INSTANCE.getSlots().keySet(),
						dev.emi.trinkets.data.EntitySlotLoader.SERVER
								.getEntitySlots(net.minecraft.world.entity.EntityType.PLAYER).keySet(),
						dev.emi.trinkets.api.TrinketsApi.getPlayerSlots().keySet());
				var srv0 = client.getSingleplayerServer();
				if (srv0 != null) srv0.execute(() -> {
					var sp0 = srv0.getPlayerList().getPlayers().get(0);
					dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp0).ifPresent(c ->
							log.info("trinkettest: server groups={}", c.getInventory().keySet()));
					log.info("trinkettest: server entitySlots={} playerSlots={}",
							dev.emi.trinkets.data.EntitySlotLoader.SERVER
									.getEntitySlots(net.minecraft.world.entity.EntityType.PLAYER).keySet(),
							dev.emi.trinkets.api.TrinketsApi.getPlayerSlots(sp0.serverLevel()).keySet());
				});
				var comp = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(client.player);
				log.info("trinkettest: component={}", comp.isPresent());
				if (comp.isPresent()) {
					var c = comp.get();
					log.info("trinkettest: groups={}", c.getInventory().keySet());
					for (var group : c.getInventory().entrySet()) {
						for (var slot : group.getValue().entrySet()) {
							log.info("trinkettest: slot {}/{} size={}", group.getKey(),
									slot.getKey(), slot.getValue().getContainerSize());
						}
					}
				}
				// can a hat actually go into the head/hat slot?
				var srv1 = client.getSingleplayerServer();
				if (srv1 != null) srv1.execute(() -> {
					var sp = srv1.getPlayerList().getPlayers().get(0);
					var c = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp).orElse(null);
					if (c == null) return;
					var head = c.getInventory().get("head");
					if (head == null) return;
					var inv = head.get("hat");
					if (inv == null) return;
					var ref = new dev.emi.trinkets.api.SlotReference(inv, 0);
					var probe = new net.minecraft.world.item.ItemStack(
							dev.xkmc.gensokyolegacy.init.registrate.GLItems.SUWAKO_HAT.get());
					log.info("trinkettest: canInsert hat={} trinket={}",
							dev.emi.trinkets.TrinketSlot.canInsert(probe, ref, sp),
							dev.emi.trinkets.api.TrinketsApi.getTrinket(probe.getItem()));
					inv.setItem(0, probe);
					log.info("trinkettest: equipped={}", c.isEquipped(stack -> stack.is(probe.getItem())));
				});
				// survival so the vanilla inventory (not the creative tab) is what gets captured
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				});
				client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
			} else if (trinketTicks == 60) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("trinkettest: inventory captured");
			}
		});

		// Dev harness: -Dgl.tabtest=true opens the attribute tab and screenshots it.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.tabtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			tabTicks++;
			if (tabTicks == 40) {
				try {
					var ctor = dev.xkmc.l2tabs.tabs.contents.AttributeScreen.class
							.getDeclaredConstructor(net.minecraft.network.chat.Component.class, int.class);
					ctor.setAccessible(true);
					client.setScreen((net.minecraft.client.gui.screens.Screen) ctor.newInstance(
							net.minecraft.network.chat.Component.translatable("menu.tabs.attribute"), 0));
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("tabtest: opened");
				} catch (Throwable t) {
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("tabtest: failed {}", t);
				}
			} else if (tabTicks == 60) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("tabtest: captured");
			}
		});

		// Dev harness: -Dgl.modeltest=true inspects the baked quads of the plant models.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.modeltest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			modelTicks++;
			if (modelTicks == 60) {
				var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
				var mm = client.getModelManager();
				for (var id : new String[]{"broom_grass", "bracken", "star_flower", "tower_grass_small"}) {
					var loc = new net.minecraft.client.resources.model.ModelResourceLocation(
							new net.minecraft.resources.ResourceLocation("gensokyolegacy", id), "");
					var model = mm.getModel(loc);
					model = model.getOverrides().resolve(model, net.minecraft.world.item.ItemStack.EMPTY,
							client.level, client.player, 0);
					var random = net.minecraft.util.RandomSource.create(42);
					var quads = model.getQuads(null, null, random);
					float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
					float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
					for (var q : quads) {
						var data = q.getVertices();
						for (int i = 0; i < 4; i++) {
							float vx = Float.intBitsToFloat(data[i * 8]);
							float vy = Float.intBitsToFloat(data[i * 8 + 1]);
							float vz = Float.intBitsToFloat(data[i * 8 + 2]);
							minX = Math.min(minX, vx); maxX = Math.max(maxX, vx);
							minY = Math.min(minY, vy); maxY = Math.max(maxY, vy);
							minZ = Math.min(minZ, vz); maxZ = Math.max(maxZ, vz);
						}
					}
					log.info("modeltest {}: quads={} bounds=({},{},{})-({},{},{}) class={}",
							id, quads.size(), minX, minY, minZ, maxX, maxY, maxZ,
							model.getClass().getSimpleName());
				}
			} else if (modelTicks == 80) {
				// plant render check: place the reported blocks and photograph them
				var server = client.getSingleplayerServer();
				if (server != null) server.execute(() -> {
					var sp = server.getPlayerList().getPlayers().get(0);
					var sl = sp.serverLevel();
					var base = sp.blockPosition();
					for (var name : new String[]{"broom_grass", "bracken", "star_flower", "tower_grass_small"}) {
						var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK
								.get(new net.minecraft.resources.ResourceLocation("gensokyolegacy", name));
						var pos = base.offset(2 + java.util.Arrays.asList("broom_grass", "bracken",
								"star_flower", "tower_grass_small").indexOf(name), 0, 0);
						sl.setBlockAndUpdate(pos, block.defaultBlockState());
					}
					sp.teleportTo(sl, base.getX() + 0.5, base.getY(), base.getZ() + 4.5, 180, 10);
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.info("modeltest: plants placed at {}", base);
				});
			} else if (modelTicks == 100) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("modeltest: captured");
			}
		});

		// Dev harness: -Dgl.foodtest=true reports the banquet food handlers and what they claim.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.foodtest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			foodTicks++;
			if (foodTicks != 60) return;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var counts = new java.util.LinkedHashMap<String, Integer>();
			var examples = new java.util.ArrayList<String>();
			int claimed = 0;
			for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
				var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
				if (!id.getNamespace().equals("farmersdelight")
						&& !id.getNamespace().equals("kaleidoscope_cookery")) continue;
				var handler = dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyFoodHandler
						.claims(block);
				if (handler == null) continue;
				claimed++;
				counts.merge(handler.getClass().getSimpleName(), 1, Integer::sum);
				int already = (int) examples.stream()
						.filter(e -> e.contains(" -> " + handler.getClass().getSimpleName() + " "))
						.count();
				if (already < 2) {
					try {
						var state = block.defaultBlockState();
						var food = handler.food(state);
					examples.add(id + " -> " + handler.getClass().getSimpleName()
							+ " serves=" + handler.serves(state)
							+ " serving=" + handler.serving(state).getItem()
							+ " food=" + (food == null ? "null" : food.getNutrition() + "pt"));
					} catch (Throwable t) {
						examples.add(id + " -> " + handler.getClass().getSimpleName() + " ERR " + t);
					}
				}
			}
			log.info("foodtest: claimed={} by={}", claimed, counts);
			for (var line : examples) log.info("foodtest:  {}", line);
		});

		// Dev harness: -Dgl.model3d=true audits every item whose model is a Fabric
		// separate_transforms replacement: the GUI icon must exist and the in-hand model must exist,
		// then the hand and the inventory icon are photographed.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.model3d") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			model3dTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			if (model3dTicks == 30) {
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
					sp.getInventory().clearContent();
					var hand = new net.minecraft.world.item.ItemStack[]{
							modelItem("iron_dagger"), modelItem("mini_shield"), modelItem("plate"),
							modelItem("tower_grass_large"), modelItem("doll_lance"), modelItem("ibuki_gourd")};
					for (int i = 0; i < hand.length; i++) sp.getInventory().setItem(i, hand[i]);
					sp.getInventory().selected = 0;
					log.info("model3d: holding {}", hand[0].getItem());
				});
			} else if (model3dTicks == 40) {
				var ir = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
				int wrappers = 0, guiOk = 0, handOk = 0, bad = 0;
				for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
					var stack = new net.minecraft.world.item.ItemStack(item);
					var model = ir.getModel(stack, client.level, client.player, 0);
					if (!(model instanceof dev.xkmc.gensokyolegacy.client.model.SeparateTransformsBaked st)) continue;
					wrappers++;
					var gui = st.perspective(net.minecraft.world.item.ItemDisplayContext.GUI);
					var hand = st.perspective(node("FIRST_PERSON_RIGHT_HAND"));
					int guiQuads = gui.getQuads(null, null, net.minecraft.util.RandomSource.create(0)).size();
					int handQuads = hand.getQuads(null, null, net.minecraft.util.RandomSource.create(0)).size();
					if (guiQuads > 0) guiOk++;
					if (handQuads > 0) handOk++;
					if (guiQuads <= 0 || handQuads <= 0) {
						bad++;
						log.warn("model3d: {} guiQuads={} handQuads={}", item, guiQuads, handQuads);
					}
				}
				log.info("model3d summary: wrappers={} guiIcon={} handModel={} bad={}", wrappers, guiOk, handOk, bad);
				String[] expected = {"anchor_wet", "dagger_glove", "doll_glove", "doll_lance",
						"glove_suicide", "glove_summon", "glove_super", "glove_volley", "ibuki_gourd",
						"iron_dagger", "koishi_hat", "minamitsu_anchor", "mini_shield", "nue_trident",
						"plate", "strange_glasses", "tower_grass_large", "tower_grass_small"};
				for (String id : expected) {
					var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
							new net.minecraft.resources.ResourceLocation("gensokyolegacy", id));
					if (item == net.minecraft.world.item.Items.AIR) {
						log.info("model3d item {}: not an item", id);
						continue;
					}
					var model = ir.getModel(new net.minecraft.world.item.ItemStack(item), client.level, client.player, 0);
					log.info("model3d item {}: wrapped={} model={}", id,
							model instanceof dev.xkmc.gensokyolegacy.client.model.SeparateTransformsBaked,
							model.getClass().getSimpleName());
				}
			} else if (model3dTicks == 50) {
				client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			} else if (model3dTicks == 60) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("model3d: hand screenshot captured");
			} else if (model3dTicks == 75) {
				client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
			} else if (model3dTicks == 90) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("model3d: inventory screenshot captured");
			} else if (model3dTicks == 105) {
				client.stop();
			}
		});

		// Dev harness: -Dgl.menu=true opens the three menu-layout screens through their real
		// server-side providers, so the split MenuLayoutConfigClient half gets exercised end to end.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.menu") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			menuTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var srv = client.getSingleplayerServer();
			if (srv == null) return;
			if (menuTicks == 25) srv.execute(() -> {
				var key = net.minecraft.resources.ResourceKey.createRegistryKey(
						new net.minecraft.resources.ResourceLocation("l2screentracker", "item_source"));
				var reg = net.minecraftforge.registries.RegistryManager.ACTIVE.getRegistry(key);
				log.info("menu: item_source own={} registry={} values={}", net.minecraftforge.registries.RegistryManager.isOwn(key),
						reg == null ? "null" : reg.getKeys().size(), reg == null ? -1 : reg.getValues().size());
				try {
					log.info("menu: IS_INVENTORY={}", dev.xkmc.l2screentracker.screen.base.ScreenTrackerRegistry.IS_INVENTORY.get());
				} catch (Throwable t) {
					log.warn("menu: IS_INVENTORY failed: {}", t.toString());
				}
			});
			if (menuTicks == 30) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				sp.getInventory().clearContent();
				sp.getInventory().setItem(0, menuItem("mini_hakkero"));
				sp.getInventory().setItem(1, menuItem("talisman_pocket"));
				sp.getInventory().setItem(2, menuItem("doll"));
				dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroProvider.open(sp,
						dev.xkmc.l2screentracker.screen.source.PlayerSlot.ofInventory(0));
				log.info("menu: opened HakkeroProvider");
			});
			if (menuTicks == 45) reportMenu(client, log, "HakkeroScreen");
			else if (menuTicks == 55) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.closeContainer();
				dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketProvider.open(sp,
						dev.xkmc.l2screentracker.screen.source.PlayerSlot.ofInventory(1));
				log.info("menu: opened TalismanPocketProvider");
			});
			else if (menuTicks == 70) reportMenu(client, log, "TalismanPocketScreen");
			else if (menuTicks == 80) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.closeContainer();
				dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollItemLoadoutProvider.open(sp,
						dev.xkmc.l2screentracker.screen.source.PlayerSlot.ofInventory(2));
				log.info("menu: opened DollItemLoadoutProvider");
			});
			else if (menuTicks == 95) reportMenu(client, log, "DollLoadoutScreen");
			else if (menuTicks == 110) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.closeContainer();
				// trade is the other extended menu type (NetworkHooks + extra data); verify it opens too
				var dir = sp.getDirection();
				var ch = dev.xkmc.gensokyolegacy.init.registrate.GLEntities.REIMU.get()
						.create(sp.serverLevel());
				if (ch != null) {
					ch.moveTo(sp.getX() + dir.getStepX() * 2.0, sp.getY(), sp.getZ() + dir.getStepZ() * 2.0, 0, 0);
					sp.serverLevel().addFreshEntity(ch);
					dev.xkmc.gensokyolegacy.content.ui.trade.TradeProvider.open(sp, ch);
					log.info("menu: opened TradeProvider for {}", ch.getType());
				}
			});
			else if (menuTicks == 125) reportMenu(client, log, "TradeScreen");
			else if (menuTicks == 140) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.closeContainer();
			});
			else if (menuTicks == 150) client.stop();
		});

		// Dev harness: -Dgl.join=true (via -Pgljoin=host:port) verifies the dedicated-server join
		// path from a real client: once a player exists, report the world/connection state, take a
		// screenshot and quit.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.join") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			joinTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			if (joinTicks == 60) {
				var conn = client.getConnection();
				log.info("jointest: level={} players={} server={}",
						client.level == null ? "null" : client.level.dimension().location(),
						conn == null ? -1 : conn.getOnlinePlayers().size(),
						client.getCurrentServer() == null ? "singleplayer" : client.getCurrentServer().ip);
			} else if (joinTicks == 80) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("jointest: screenshot captured");
			} else if (joinTicks == 100) {
				client.stop();
			}
		});

		// Dev harness: -Dgl.event=true checks the client event bridges fire from their real hooks:
		// scroll is injected through MouseHandler, the rest are counted while the player is inside a
		// water pocket (screen effect + fog) and the frame loop runs (hand/fov).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.event") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			eventTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var srv = client.getSingleplayerServer();
			if (eventTicks == 30 && srv != null) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				var base = sp.blockPosition().above(8);
				for (int x = -2; x <= 2; x++)
					for (int z = -2; z <= 2; z++)
						for (int y = 0; y <= 3; y++)
							sp.serverLevel().setBlockAndUpdate(base.offset(x, y, z),
									net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
				sp.teleportTo(sp.serverLevel(), base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5, 0, 0);
				log.info("eventtest: water pocket placed at {}", base);
			});
			if (eventTicks == 45) {
				injectScroll(client);
				log.info("eventtest: injected scroll");
			} else if (eventTicks == 60) {
				log.info("eventtest: counters interaction={} scroll={} renderHand={} screenEffect={} renderFog={} fov={} inWater={}",
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedInteraction,
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedScroll,
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedRenderHand,
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedScreenEffect,
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedRenderFog,
						dev.xkmc.gensokyolegacy.event.ClientEventBridges.firedFov,
						client.player.isInWater());
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
			} else if (eventTicks == 75) {
				client.stop();
			}
		});

		// Dev harness: -Dgl.reach=true checks the reach attributes are the vanilla bonus values
			// (0 base) and that reach-entity-attributes computes vanilla reach, not doubled reach.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.reach") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			reachTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var srv = client.getSingleplayerServer();
			if (srv == null) return;
			if (reachTicks == 30) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var block = sp.getAttribute(net.minecraftforge.common.ForgeMod.BLOCK_REACH.value());
				var attack = sp.getAttribute(net.minecraftforge.common.ForgeMod.ENTITY_REACH.value());
				log.info("reachtest: blockBase={} attackBase={} pickBase6={} attackBase3={}",
						block == null ? "null" : block.getBaseValue(),
						attack == null ? "null" : attack.getBaseValue(),
						com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes
								.getReachDistance(sp, 6.0),
						com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes
								.getAttackRange(sp, 3.0));
			});
			if (reachTicks == 45) client.stop();
		});

		// Dev harness: -Dgl.rpg=true reproduces the Reimu dialog crash: it spawns Reimu next to the
		// player, starts the conversation and logs the client screen/registry state (the crash was
		// DialogScreen#renderQuestInfo not finding the synced quest registry).
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.rpg") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			rpgTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var srv = client.getSingleplayerServer();
			if (srv == null) return;
			if (rpgTicks == 30) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				var dir = sp.getDirection();
				var reimu = dev.xkmc.gensokyolegacy.init.registrate.GLEntities.REIMU.get()
						.create(sp.serverLevel());
				if (reimu == null) {
					log.warn("rpgtest: could not create Reimu");
					return;
				}
				reimu.moveTo(sp.getX() + dir.getStepX() * 2.0, sp.getY(), sp.getZ() + dir.getStepZ() * 2.0,
						sp.getYRot(), 0);
				sp.serverLevel().addFreshEntity(reimu);
				// earlier dev harnesses may have left items in the save's inventory; a non-empty
				// hand makes TalkModule decline the interaction
				sp.getInventory().clearContent();
				sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
				var res = reimu.interact(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
				log.info("rpgtest: spawned Reimu at {} result={}", reimu.blockPosition(), res);
			});
			if (rpgTicks == 45) {
				var access = client.level == null ? null : client.level.registryAccess();
				log.info("rpgtest: screen={} questReg={} tradeReg={} dialogReg={}",
						client.screen == null ? "null" : client.screen.getClass().getSimpleName(),
						access != null && access.registry(dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry.Keys.QUEST).isPresent(),
						access != null && access.registry(dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry.Keys.TRADE).isPresent(),
						access != null && access.registry(dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry.Keys.DIALOG).isPresent());
				if (client.screen != null) {
					client.screen.mouseMoved(client.getWindow().getGuiScaledWidth() / 2,
							client.getWindow().getGuiScaledHeight() * 3 / 4);
					forceQuestOption(client.screen, log);
				}
			} else if (rpgTicks == 70) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("rpgtest: screenshot captured");
			} else if (rpgTicks == 90) {
				client.stop();
			}
		});

		// Dev harness: -Dgl.glassestest=true equips the glasses both ways and photographs the face.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.glassestest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			glassTicks++;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			if (glassTicks == 30) {
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					// the test save has a hat equipped; clear it so only the glasses show
					sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
							net.minecraft.world.item.ItemStack.EMPTY);
					// empty sky, so nothing (plants, trees) can sit between camera and face
					sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
					sp.teleportTo(sp.serverLevel(), sp.getX(), 120, sp.getZ(), 180, 0);
					sp.getAbilities().flying = true;
					sp.onUpdateAbilities();
					// the save also has a hat in the head/hat trinket slot: clear every trinket slot
					var comp = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp).orElse(null);
					var tlog = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
					if (comp != null) {
						for (var group : comp.getInventory().entrySet()) {
							for (var slot : group.getValue().entrySet()) {
								var inv = slot.getValue();
								tlog.info("glassestest trinket before: {}/{} = {}", group.getKey(), slot.getKey(),
										inv.getItem(0));
								for (int i = 0; i < inv.getContainerSize(); i++) {
									inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
								}
							}
						}
					} else tlog.info("glassestest: no trinket component");
				});
			}
			if (glassTicks == 40) {
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					var glasses = new net.minecraft.world.item.ItemStack(
							dev.xkmc.gensokyolegacy.init.registrate.GLItems.STRANGE_GLASSES.get());
					sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, glasses);
					log.info("glassestest head slot: wearing={}",
							dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem.isWearing(sp));
				});
				client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			} else if (glassTicks == 60) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("glassestest: head slot captured");
			} else if (glassTicks == 80) {
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
							net.minecraft.world.item.ItemStack.EMPTY);
					var glasses = new net.minecraft.world.item.ItemStack(
							dev.xkmc.gensokyolegacy.init.registrate.GLItems.STRANGE_GLASSES.get());
					var comp = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp).orElse(null);
					if (comp != null) {
						var head = comp.getInventory().get("head");
						if (head != null && head.get("face") != null) {
							head.get("face").setItem(0, glasses);
						}
					}
					log.info("glassestest face slot: wearing={}",
							dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem.isWearing(sp));
				});
			} else if (glassTicks == 100) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("glassestest: face slot captured");
			} else if (glassTicks == 110) {
				// survival inventory shows the player preview, where the head model must also appear
				var srv = client.getSingleplayerServer();
				if (srv != null) srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				});
				client.player.getInventory().add(new net.minecraft.world.item.ItemStack(
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.STRANGE_GLASSES.get()));
				client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
			} else if (glassTicks == 125) {
				net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
				});
				log.info("glassestest: inventory captured");
			}
		});

		// Dev harness: -Dgl.captest=set|check verifies player-capability persistence across a
		// save / reload (B2). "set" writes a distinctive reputation and saves the world, "check"
		// reads it back in the next run after the world has been reloaded.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (System.getProperty("gl.captest") == null || client.player == null) return;
			client.options.pauseOnLostFocus = false;
			var srv = client.getSingleplayerServer();
			if (srv == null) return;
			var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			String mode = System.getProperty("gl.captest");
			capTicks++;
			if (capTicks == 40) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var holder = dev.xkmc.gensokyolegacy.content.attachment.character.CharDataHolder
						.getUnbounded(sp, dev.xkmc.gensokyolegacy.init.registrate.GLEntities.CIRNO.get());
				if ("set".equals(mode)) {
					holder.data().reputation = 77;
					holder.sync();
					srv.saveEverything(true, true, true);
					log.info("captest set: reputation={} saved", holder.data().reputation);
				} else {
					log.info("captest check: reputation={} (expected 77)", holder.data().reputation);
				}
			});
			if (capTicks == 50) {
				var itemTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
						new net.minecraft.resources.ResourceLocation("c", "red_dyes"));
				var dye = net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(itemTag)
						.map(t -> t.size()).orElse(-1);
				var dmgTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
						new net.minecraft.resources.ResourceLocation("minecraft", "bypasses_armor"));
				var dmgReg = client.level.registryAccess()
						.registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
				var drowningKey = net.minecraft.resources.ResourceKey.create(
						net.minecraft.core.registries.Registries.DAMAGE_TYPE,
						new net.minecraft.resources.ResourceLocation("gensokyolegacy", "drowning"));
				boolean drowning = dmgReg.getHolder(drowningKey)
						.map(h -> dmgReg.getTag(dmgTag).map(t -> t.contains(h)).orElse(false))
						.orElse(false);
				log.info("datacheck: c:red_dyes={} bypasses_armor(drowning)={}", dye, drowning);
			}
			if (capTicks == 60) srv.execute(() -> {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var pos = sp.blockPosition().below();
				var level = sp.serverLevel();
				level.setBlockAndUpdate(pos, dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks.ALCHEMY_POT.get()
						.defaultBlockState());
				var be = level.getBlockEntity(pos);
				var cap = be == null ? null : net.minecraftforge.items.BlockEntityCaps.get(be);
				log.info("capcheck: alchemyPotBe={} itemHandler={}", be == null ? "null" : "present",
						cap == null ? "null" : cap.getClass().getSimpleName());
			});
			if ("set".equals(mode) && capTicks == 90) client.stop();
		});

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (clientSetupDone) return;
			clientSetupDone = true;
			FMLJavaModLoadingContext.get().getModEventBus().post(new FMLClientSetupEvent(null));
			// resources are loaded by the time the first tick runs; the entrypoint is too early
			BlockRenderTypeBridge.register();
			new Thread(() -> {
				try { Thread.sleep(8000); } catch (InterruptedException ignored) { return; }
				net.minecraft.client.Minecraft.getInstance().execute(() -> GLClient.dumpLayers());
			}, "layer-dump").start();
		});
	}


	private static net.minecraft.world.item.ItemDisplayContext node(String name) {
		return java.util.Arrays.stream(net.minecraft.world.item.ItemDisplayContext.values())
				.filter(c -> c.name().equals(name)).findFirst().orElseThrow();
	}


	/** Registry lookup instead of item fields: some of these are block items, not GLItems entries. */
	private static int voidTicks = 0;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::voidHarness);
	}

	/** Dev harness: -Dgl.voidtest=true puts a creative player in the gap dimension void and logs
	 *  whether the void (and /kill) can actually kill them. */
	private static void voidHarness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.voidtest") == null || client.player == null) return;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		voidTicks++;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		if (voidTicks == 30) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			var ow = srv.overworld();
			var spawn = ow.getSharedSpawnPos();
			int y = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, spawn.getX(), spawn.getZ());
			sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			sp.setHealth(20.0F);
			sp.teleportTo(ow, spawn.getX() + 0.5, y + 1, spawn.getZ() + 0.5, 0, 0);
			var gap = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen.GAP);
			sp.setPortalCooldown(0);
			sp.teleportTo(gap, 0.5, -100, 0.5, 0, 0);
			log.info("voidtest: start alive={} health={} y={} dim={}", sp.isAlive(), sp.getHealth(), sp.getY(),
					sp.level().dimension().location());
		});
		if (voidTicks == 80) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			log.info("voidtest: after 50 ticks alive={} health={} y={} dim={}", sp.isAlive(), sp.getHealth(), sp.getY(),
					sp.level().dimension().location());
		});
		if (voidTicks == 90) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			sp.setPortalCooldown(0);
			log.info("voidtest: before kill alive={} health={}", sp.isAlive(), sp.getHealth());
			sp.kill();
			log.info("voidtest: after kill alive={} health={}", sp.isAlive(), sp.getHealth());
		});
		if (voidTicks == 130) client.stop();
	}

	private static int weaponDamageTicks = 0;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::weaponDamageHarness);
	}

	/** Dev harness: -Dgl.weapondamage=true fires every directly usable danmaku weapon at a
	 *  no-AI zombie in turn and logs whether spawn + damage actually work. */
	private static void weaponDamageHarness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.weapondamage") == null || client.player == null) return;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		weaponDamageTicks++;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		int step = weaponDamageTicks - 30;
		if (step >= 0 && step % 40 == 0 && step <= 160) {
			int index = step / 40;
			srv.execute(() -> {
				try {
					var sp = srv.getPlayerList().getPlayers().get(0);
					var ow = srv.overworld();
					var spawn = ow.getSharedSpawnPos();
					int y = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, spawn.getX(), spawn.getZ()) + 1;
					sp.teleportTo(ow, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, 0, 0);
					for (var old : ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(24))) {
						log.info("weapondamage: previous target uuid={} health={} alive={}", old.getUUID(), old.getHealth(), old.isAlive());
						old.discard();
					}
					var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(ow);
					zombie.setPos(spawn.getX() + 4.5, y + 1, spawn.getZ() + 0.5);
					zombie.setNoAi(true);
					zombie.setPersistenceRequired();
					ow.addFreshEntity(zombie);
					sp.setYRot(-90F);
					sp.setXRot(0F);
					sp.setYHeadRot(-90F);
					log.info("weapondamage:   aim rot={}/{} eye={} target={}", sp.getYRot(), sp.getXRot(), sp.getEyePosition(), zombie.position());
					net.minecraft.world.item.ItemStack stack = switch (index) {
						case 0 -> new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.WATER_PISTOL.get());
						case 1 -> new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.STAR_WAND.get());
						case 2 -> new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.IRON_DAGGER.get());
						case 3 -> new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.get());
						default -> new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.NUE_TRIDENT.get());
					};
					if (index == 0) dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.setWater(stack, 1000);
					sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
					float before = zombie.getHealth();
					var res = stack.use(ow, sp, net.minecraft.world.InteractionHand.MAIN_HAND);
					if (index == 4) stack.releaseUsing(ow, sp, stack.getUseDuration() - 20);
					float afterUse = zombie.getHealth();
					log.info("weapondamage: index={} item={} use={} healthBefore={} afterUse={} bullets={}", index,
							stack.getItem(), res.getResult(), before, afterUse,
							ow.getEntitiesOfClass(dev.xkmc.danmakuapi.content.entity.ItemBulletEntity.class, sp.getBoundingBox().inflate(8)).size());
					for (var b : ow.getEntitiesOfClass(dev.xkmc.danmakuapi.content.entity.ItemBulletEntity.class, sp.getBoundingBox().inflate(8))) {
						log.info("weapondamage:   bullet damage={} stack={} pos={} motion={}", b.damage, b.getItem(), b.blockPosition(), b.getDeltaMovement());
					}
					log.info("weapondamage:   target uuid={} pos={} health={}", zombie.getUUID(), zombie.blockPosition(), zombie.getHealth());
				} catch (Throwable t) {
					log.error("weapondamage: index=" + index + " failed", t);
				}
			});
		}
		if (weaponDamageTicks == 40 * 5 + 30) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			var ow = srv.overworld();
			for (var z : ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(24))) {
				log.info("weapondamage: final target uuid={} pos={} health={} alive={}", z.getUUID(), z.blockPosition(), z.getHealth(), z.isAlive());
			}
		});
		if (weaponDamageTicks == 40 * 5 + 50) client.stop();
	}

	private static int waterDamageTicks = 0;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::waterDamageHarness);
	}

	/** Dev harness: -Dgl.waterdamage=true shoots a no-AI zombie with a filled water pistol and
	 *  logs the target health and live danmaku, so damage regressions are caught without manual play. */
	private static void waterDamageHarness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.waterdamage") == null || client.player == null) return;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		waterDamageTicks++;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		if (waterDamageTicks == 30) srv.execute(() -> {
			try {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var ow = srv.overworld();
				var spawn = ow.getSharedSpawnPos();
				int y = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, spawn.getX(), spawn.getZ()) + 1;
				sp.teleportTo(ow, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, 0, 0);
				var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(ow);
				zombie.setPos(spawn.getX() + 4.5, y, spawn.getZ() + 0.5);
				zombie.setNoAi(true);
				zombie.setPersistenceRequired();
				ow.addFreshEntity(zombie);
				var stack = new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.WATER_PISTOL.get());
				dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.setWater(stack, 1000);
				sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
				sp.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.position());
				log.info("waterdamage: before zombie={} health={} water={} rot={}/{}", zombie.getUUID(), zombie.getHealth(),
						dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.getWater(stack), sp.getYRot(), sp.getXRot());
				var res = stack.use(ow, sp, net.minecraft.world.InteractionHand.MAIN_HAND);
				log.info("waterdamage: use result={} tank={} bullets={}", res.getResult(),
						dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.getWater(stack),
						ow.getEntitiesOfClass(dev.xkmc.danmakuapi.content.entity.ItemBulletEntity.class, sp.getBoundingBox().inflate(8)).size());
			} catch (Throwable t) {
				log.error("waterdamage: setup/use failed", t);
			}
		});
		if (waterDamageTicks == 80) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			var ow = srv.overworld();
			var bullets = ow.getEntitiesOfClass(dev.xkmc.danmakuapi.content.entity.ItemBulletEntity.class, sp.getBoundingBox().inflate(16));
			var zombies = ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(16));
			log.info("waterdamage: after bullets={} zombies={}", bullets.size(), zombies.size());
			for (var z : zombies) log.info("waterdamage: zombie health={} alive={}", z.getHealth(), z.isAlive());
		});
		if (waterDamageTicks == 110) client.stop();
	}

	private static int portalTicks = 0;

	private static net.minecraft.core.BlockPos portalCross = null;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::portalHarness);
	}

	/** Dev harness: -Dgl.portal=true creates same-dimension and cross-dimension gap portal pairs
	 *  and logs whether walking into them changes the player's dimension/position. */
	private static void portalHarness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.portal") == null || client.player == null) return;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		portalTicks++;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		if (portalTicks == 30) srv.execute(() -> {
			try {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var ow = srv.overworld();
				var gap = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen.GAP);
				var base = sp.blockPosition();
				sp.teleportTo(ow, base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0, 0);
				sp.setPortalCooldown(0);
				// same-dimension pair in the overworld
				var a = base.offset(6, 0, 0);
				var b = base.offset(10, 0, 0);
				var id1 = java.util.UUID.randomUUID();
				dev.xkmc.gensokyolegacy.content.attachment.gap.GapMappingData.get(ow).set(id1,
						new dev.xkmc.gensokyolegacy.content.attachment.gap.GapMapping(
								a, ow.dimension().location(), b, ow.dimension().location()));
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						ow, a, id1, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.ENTRY);
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						ow, b, id1, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.EXIT);
				log.info("portaltest: a state={} be={} b state={} be={} cooldown={}",
						ow.getBlockState(a), ow.getBlockEntity(a), ow.getBlockState(b), ow.getBlockEntity(b), sp.getPortalCooldown());
				sp.setPortalCooldown(0);
				sp.teleportTo(ow, a.getX() + 0.5, a.getY() + 0.1, a.getZ() + 0.5, 0, 0);
				log.info("portaltest: same-dim placed, player={} dim={}", sp.blockPosition(), sp.level().dimension().location());
				// cross pair: overworld entry -> gap exit
				var c = base.offset(14, 0, 0);
				portalCross = c;
				var d = new net.minecraft.core.BlockPos(base.getX(), 100, base.getZ());
				gap.getChunk(d.getX() >> 4, d.getZ() >> 4);
				var id2 = java.util.UUID.randomUUID();
				dev.xkmc.gensokyolegacy.content.attachment.gap.GapMappingData.get(ow).set(id2,
						new dev.xkmc.gensokyolegacy.content.attachment.gap.GapMapping(
								c, ow.dimension().location(), d, gap.dimension().location()));
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						ow, c, id2, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.ENTRY);
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						gap, d, id2, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.EXIT);
				log.info("portaltest: cross pair placed at {} -> {}", c, d);
			} catch (Throwable t) {
				log.error("portaltest: setup failed", t);
			}
		});
		if (portalTicks == 45) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			var ow = srv.overworld();
			var c = portalCross == null ? sp.blockPosition() : portalCross;
			sp.setPortalCooldown(0);
			sp.teleportTo(ow, c.getX() + 0.5, c.getY() + 0.1, c.getZ() + 0.5, 0, 0);
			log.info("portaltest: entered cross portal at {} state={} be={} cooldown={} playerDim={}",
					c, ow.getBlockState(c), ow.getBlockEntity(c), sp.getPortalCooldown(),
					sp.level().dimension().location());
		});
		if (portalTicks == 40) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			log.info("portaltest: after 10 ticks same dim={} pos={} cooldown={}",
					sp.level().dimension().location(), sp.blockPosition(), sp.getPortalCooldown());
		});
		if (portalTicks == 55) srv.execute(() -> {
			try {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var gap = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen.GAP);
				var gen = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GensokyoDimension.GENSOKYO);
				if (gap == null || gen == null) {
					log.warn("portaltest: missing gap/gen level");
					return;
				}
				var e = new net.minecraft.core.BlockPos(-406, 100, -328);
				var f = new net.minecraft.core.BlockPos(-406, 100, -336);
				gen.getChunk(f.getX() >> 4, f.getZ() >> 4);
				var id = java.util.UUID.randomUUID();
				dev.xkmc.gensokyolegacy.content.attachment.gap.GapMappingData.get(gap).set(id,
						new dev.xkmc.gensokyolegacy.content.attachment.gap.GapMapping(
								e, gap.dimension().location(), f, gen.dimension().location()));
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						gap, e, id, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.ENTRY);
				dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalForcer.placePortal(
						gen, f, id, dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide.EXIT);
				sp.setPortalCooldown(0);
				sp.teleportTo(gap, e.getX() + 0.5, e.getY() + 0.1, e.getZ() + 0.5, 0, 0);
				log.info("portaltest: gap->gen pair placed, playerDim={} pos={}", sp.level().dimension().location(), sp.blockPosition());
			} catch (Throwable t) {
				log.error("portaltest: gap->gen setup failed", t);
			}
		});
		if (portalTicks == 80) {
			var sp = client.player;
			log.info("portaltest: after gap->gen dim={} pos={}", client.level == null ? "null" : client.level.dimension().location(),
					sp == null ? "null" : sp.blockPosition());
		}
		if (portalTicks == 90) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			var gap = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen.GAP);
			sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			sp.setHealth(20.0F);
			sp.setPortalCooldown(0);
			sp.teleportTo(gap, 0, -100, 0, 0, 0);
			log.info("portaltest: creative void test start alive={} health={} y={}", sp.isAlive(), sp.getHealth(), sp.getY());
		});
		if (portalTicks == 140) srv.execute(() -> {
			var sp = srv.getPlayerList().getPlayers().get(0);
			log.info("portaltest: creative after void alive={} health={} y={} dim={}", sp.isAlive(), sp.getHealth(), sp.getY(),
					sp.level().dimension().location());
		});
		if (portalTicks == 160) client.stop();
	}

	private static int struct183Ticks = 0;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::struct183Harness);
	}

	/** Dev harness: -Dgl.struct183=true locates myouren barrens in the Gensokyo dimension, teleports
	 *  the player there and places the new temple. */
	private static void struct183Harness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.struct183") == null || client.player == null) return;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		struct183Ticks++;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		if (struct183Ticks == 30) srv.execute(() -> {
			var gLevel = srv.getLevel(dev.xkmc.gensokyolegacy.content.dimension.GensokyoDimension.GENSOKYO);
			if (gLevel == null) {
				log.warn("struct183: no gensokyo level");
				return;
			}
			var biomeKey = net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.BIOME,
					new net.minecraft.resources.ResourceLocation("gensokyolegacy", "myouren_temple_barrens"));
			var base = new net.minecraft.core.BlockPos(0, 100, 0);
			var biome = gLevel.findClosestBiome3d(h -> h.is(biomeKey), base, 8192, 128, 8192);
			log.info("struct183: biome={} registered={}", biome,
					gLevel.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).containsKey(biomeKey));
			if (biome == null) return;
			var pos = biome.getFirst();
			var sp = srv.getPlayerList().getPlayers().get(0);
			// force the chunk first: an unloaded column reports the void height
			gLevel.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			int surface = gLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
					pos.getX(), pos.getZ());
			sp.teleportTo(gLevel, pos.getX() + 0.5, surface + 1, pos.getZ() + 0.5, 0, 0);
			var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
					new net.minecraft.resources.ResourceLocation("gensokyolegacy", "myouren_temple"));
			var found = gLevel.findNearestMapStructure(tag, pos, 512, false);
			log.info("struct183: locate={}", found);
			if (found != null) {
				gLevel.getChunk(found.getX() >> 4, found.getZ() >> 4);
				int fy = gLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
						found.getX(), found.getZ());
				sp.teleportTo(gLevel, found.getX() + 0.5, fy + 1, found.getZ() + 0.5, 0, 0);
				log.info("struct183: teleported to {} y={}", found, fy);
			} else {
				var out = srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack(),
						"place structure gensokyolegacy:myouren_temple " + pos.getX() + " " + (surface + 1) + " " + pos.getZ());
				log.info("struct183: at={} place={} result={}", pos, surface, out);
			}
		});
		if (struct183Ticks == 110) {
			net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
			});
			log.info("struct183: screenshot at player={} dim={}", client.player == null ? "null" : client.player.blockPosition(),
					client.level == null ? "null" : client.level.dimension().location());
		} else if (struct183Ticks == 140) {
			client.stop();
		}
	}

	private static int contentTicks = 0;

	private static net.minecraft.core.BlockPos contentBasket = null;

	static {
		ClientTickEvents.END_CLIENT_TICK.register(GLClientFabric::contentHarness);
	}

	/**
	 * Dev harness: -Dgl.content=true spawns every new 1.0.8.3 entity, gives the new items, places the
	 * new blocks, opens the treasure-basket menu, photographs the result and exits.
	 */
	private static void contentHarness(net.minecraft.client.Minecraft client) {
		if (System.getProperty("gl.content") == null || client.player == null) return;
		contentTicks++;
		var srv = client.getSingleplayerServer();
		if (srv == null) return;
		var log = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
		if (contentTicks == 30) srv.execute(() -> {
			try {
				var sp = srv.getPlayerList().getPlayers().get(0);
				var level = sp.serverLevel();
				var base = sp.blockPosition();
				int spawned = 0;
				for (var entry : java.util.List.of(
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.HIJIRI_BYAKUREN,
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.NAZRIN,
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.KAWASHIRO_NITORI,
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.HOUJUU_NUE,
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.TREASURE_TOWER,
						dev.xkmc.gensokyolegacy.init.registrate.GLEntities.MISSING_TOWER)) {
					var entity = entry.get().create(level);
					if (entity == null) continue;
					entity.moveTo(base.getX() + 2 + spawned, base.getY(), base.getZ() + 2, 0, 0);
					level.addFreshEntity(entity);
					spawned++;
				}
				log.info("contenttest: spawned {} new entities", spawned);
				int talked = 0;
				sp.getInventory().clearContent();
				sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
				for (var living : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
						new net.minecraft.world.phys.AABB(base).inflate(8))) {
					if (!(living instanceof dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity)) continue;
					var r = living.interact(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
					if (r != net.minecraft.world.InteractionResult.PASS) talked++;
					log.info("contenttest: interact {} -> {}", living.getType().getDescription().getString(), r);
				}
				log.info("contenttest: talked={}", talked);
				int given = 0;
				for (var item : java.util.List.of(
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.DEVILS_SCROLL,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.WATER_PISTOL,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.NITORI_WRENCH,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.GIFT_BOX,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.TREASURE_TOWER,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.MYSTICAL_THREAD,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.INTERIOR_WAND,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.STRUCTURE_MIRROR_STICK,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.BLUE_UFO,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.RED_UFO,
						dev.xkmc.gensokyolegacy.init.registrate.GLItems.GREEN_UFO)) {
					sp.getInventory().add(new net.minecraft.world.item.ItemStack(item.get()));
					given++;
				}
				log.info("contenttest: gave {} new items", given);
				try {
					var pistol = new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.WATER_PISTOL.get());
					dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.setWater(pistol, 500);
					log.info("watertest: roundtrip nbt={} water={}", pistol.getTag(),
							dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.getWater(pistol));
					var legacy = new net.minecraft.nbt.CompoundTag();
					legacy.putString("FluidName", "minecraft:water");
					legacy.putLong("Amount", 1000L);
					pistol.getOrCreateTag().put("water_pistol_tank", legacy);
					log.info("watertest: legacy nbt water={}",
							dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.getWater(pistol));
					pistol.getOrCreateTag().put("water_pistol_tank", new net.minecraft.nbt.CompoundTag());
					log.info("watertest: malformed nbt water={} tag={}",
							dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.getWater(pistol), pistol.getTag());
					dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolItem.setWater(pistol, 500);
					var lines = pistol.getTooltipLines(null, net.minecraft.world.item.TooltipFlag.Default.NORMAL);
					log.info("watertest: tooltip lines={}", lines.size());
				} catch (Throwable t) {
					log.error("watertest: failed", t);
				}
				var box = base.offset(-3, 0, -3);
				var basket = box.offset(1, 0, 0);
				contentBasket = basket;
				var boxItem = new net.minecraft.world.item.ItemStack(
						dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture.MYOUREN_DONATION_BOX.get().asItem());
				var boxHit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(box),
						net.minecraft.core.Direction.UP, box, false);
				var boxCtx = new net.minecraft.world.item.context.UseOnContext(sp,
						net.minecraft.world.InteractionHand.MAIN_HAND, boxHit);
				var boxRes = boxItem.useOn(boxCtx);
				log.info("contenttest: donation place result={} state={} be={}", boxRes,
						level.getBlockState(box), level.getBlockEntity(box));
				if (level.getBlockState(basket).is(dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks.TREASURE_BASKET.get()))
					level.setBlock(basket, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
				level.setBlock(basket, dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks.TREASURE_BASKET
						.get().defaultBlockState(), 3);
				var owner = dev.xkmc.gensokyolegacy.content.attachment.area.AreaEffectManager.getOwner(level, basket);
				log.info("contenttest: basket owner={} state={} be={}", owner, level.getBlockState(basket),
						level.getBlockEntity(basket));
				var state = level.getBlockState(basket);
				state.use(level, sp, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
						net.minecraft.world.phys.Vec3.atCenterOf(basket), net.minecraft.core.Direction.UP, basket, false));
				log.info("contenttest: placed donation box={} basket={} donationBE={}", box, basket,
						level.getBlockEntity(box));
				for (var probeId : new String[]{"block/star_flower", "block/ghost_fire_mushroom_1", "block/ghost_fire_mushroom_block", "block/broom_grass"}) {
					try {
						var mm = net.minecraft.client.Minecraft.getInstance().getModelManager();
						var loc = new net.minecraft.client.resources.model.ModelResourceLocation(
								new net.minecraft.resources.ResourceLocation("gensokyolegacy", probeId), "");
						var bm = mm.getModel(loc);
						var quads = bm.getQuads(null, null, net.minecraft.util.RandomSource.create(0));
						log.info("modelprobe: {} class={} quads={} particle={}", probeId,
								bm.getClass().getSimpleName(), quads.size(),
								quads.isEmpty() ? "-" : quads.get(0).getSprite().contents().name());
					} catch (Throwable t) {
						log.error("modelprobe: {} failed", probeId, t);
					}
				}
				log.info("towertest: server recipes={} client recipes={}",
						dev.xkmc.gensokyolegacy.content.item.treasure.TreasureTowerManager.get(srv).recipes().size(),
						dev.xkmc.gensokyolegacy.content.item.treasure.TreasureTowerClient.get().recipes().size());
				// exercise the 1.0.8.3 event bridges
				sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				sp.causeFallDamage(5.0F, 1.0F, sp.damageSources().fall());
				sp.knockback(1.0, 1.0, 1.0);
				sp.getVisibilityPercent(sp);
				var oldItem = new net.minecraft.world.entity.item.ItemEntity(level,
						basket.getX() + 0.5, basket.getY() + 1.0, basket.getZ() + 0.5,
						new net.minecraft.world.item.ItemStack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.MYSTICAL_THREAD.get()));
				oldItem.setNeverPickUp();
				oldItem.age = 5990;
				log.info("contenttest: item added={} at={} age={}", level.addFreshEntity(oldItem),
						oldItem.blockPosition(), oldItem.getAge());
				var place = System.getProperty("gl.place");
				if (place != null) {
					var placePos = base;
					var biomeKey = net.minecraft.resources.ResourceKey.create(
							net.minecraft.core.registries.Registries.BIOME,
							new net.minecraft.resources.ResourceLocation("gensokyolegacy", "myouren_temple_barrens"));
					var biomeReg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
					log.info("contenttest: biome registered={} size={}", biomeReg.containsKey(biomeKey), biomeReg.size());
					var biome = level.findClosestBiome3d(h -> h.is(biomeKey), base, 4096, 64, 4096);
					log.info("contenttest: biome search={}", biome);
					if (biome != null) {
						placePos = biome.getFirst();
						log.info("contenttest: nearest myouren barrens={} biome={}", placePos, biome.getSecond());
					}
					int surface = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
							placePos.getX(), placePos.getZ());
					var out = srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack(),
							"place structure gensokyolegacy:" + place + " " + placePos.getX() + " " + (surface + 1) + " " + placePos.getZ());
					log.info("contenttest: placed structure {} result={}", place, out);
				}
				log.info("contenttest: eventtest fall={} knockback={} visibility={} itemAge={}",
						dev.xkmc.gensokyolegacy.event.CommonEventBridges.firedFall,
						dev.xkmc.gensokyolegacy.event.CommonEventBridges.firedKnockback,
						dev.xkmc.gensokyolegacy.event.CommonEventBridges.firedVisibility,
						oldItem.getAge());
			} catch (Throwable t) {
				log.error("contenttest: setup failed", t);
			}
		});
		if (contentTicks == 55) {
			log.info("contenttest: screen={} player={}",
					client.screen == null ? "null" : client.screen.getClass().getSimpleName(),
					client.player == null ? "null" : client.player.getName().getString());
			net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
			});
		} else if (contentTicks == 60) srv.execute(() -> {
			if (contentBasket == null) return;
			var level = srv.overworld();
			var blog = org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy");
			var be = level.getBlockEntity(contentBasket);
			if (be instanceof dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketBlockEntity basket) {
				var handler = basket.getItemCap(null);
				var stacks = new java.util.ArrayList<String>();
				for (int i = 0; i < handler.getSlots(); i++) {
					var stack = handler.getStackInSlot(i);
					if (!stack.isEmpty()) stacks.add(i + "=" + stack.getCount() + "x" + stack.getItem());
				}
				for (var ie : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
						new net.minecraft.world.phys.AABB(contentBasket).inflate(16))) {
					blog.info("contenttest: item at={} age={} removed={} stack={}", ie.blockPosition(), ie.getAge(),
							ie.isRemoved(), ie.getItem());
				}
				var owner = dev.xkmc.gensokyolegacy.content.attachment.area.AreaEffectManager.getOwner(level, contentBasket);
				var affecting = dev.xkmc.gensokyolegacy.content.attachment.area.AreaEffectManager.getAffecting(level, contentBasket);
				blog.info("contenttest: basket owner={} affecting={}", owner, affecting.size());
				blog.info("contenttest: basket={} expired={} checks={} items={} slots={}", contentBasket,
						dev.xkmc.gensokyolegacy.event.CommonEventBridges.firedExpire,
						dev.xkmc.gensokyolegacy.event.CommonEventBridges.expireChecks,
						level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
								new net.minecraft.world.phys.AABB(contentBasket).inflate(16)).size(), stacks);
			}
		});
		if (contentTicks == 80) {
			client.stop();
		}
	}

	private static net.minecraft.world.item.ItemStack modelItem(String id) {
		return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
				new net.minecraft.resources.ResourceLocation("gensokyolegacy", id)));
	}


	/** Logs which screen the provider actually opened and photographs it. */
	private static void reportMenu(net.minecraft.client.Minecraft client,
								   org.apache.logging.log4j.Logger log, String expected) {
		var screen = client.screen;
		String actual = screen == null ? "null" : screen.getClass().getSimpleName();
		log.info("menu: expected={} actual={}", expected, actual);
		net.minecraft.client.Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c -> {
		});
	}

	private static net.minecraft.world.item.ItemStack menuItem(String id) {
		return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
				new net.minecraft.resources.ResourceLocation("gensokyolegacy", id)));
	}


	/** Calls the private MouseHandler#onScroll so the mixin hook (not the bridge) is exercised. */
	private static void injectScroll(net.minecraft.client.Minecraft client) {
		try {
			var method = net.minecraft.client.MouseHandler.class.getDeclaredMethod(
					"onScroll", long.class, double.class, double.class);
			method.setAccessible(true);
			method.invoke(client.mouseHandler, client.getWindow().getWindow(), 0.0, 1.0);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}


	/**
	 * Selects the first option that carries a quest, so the dialog render actually goes through
	 * {@code DialogScreen#renderQuestInfo} (the method that crashed with "Missing registry: quest").
	 */
	private static void forceQuestOption(net.minecraft.client.gui.screens.Screen screen,
										 org.apache.logging.log4j.Logger log) {
		try {
			var dataField = screen.getClass().getDeclaredField("data");
			dataField.setAccessible(true);
			var data = dataField.get(screen);
			var options = (java.util.List<?>) data.getClass().getMethod("options").invoke(data);
			int index = -1;
			for (int i = 0; i < options.size(); i++) {
				var quest = options.get(i).getClass().getMethod("quest").invoke(options.get(i));
				if (quest != null) {
					index = i;
					log.info("rpgtest: forcing quest option {} ({})", i, quest);
					break;
				}
			}
			if (index < 0) return;
			var selField = net.minecraft.client.gui.screens.Screen.class;
			var field = findField(screen.getClass(), "sel");
			if (field == null) {
				log.warn("rpgtest: no sel field on {}", screen.getClass().getName());
				return;
			}
			field.setAccessible(true);
			field.setInt(screen, index);
		} catch (ReflectiveOperationException e) {
			log.warn("rpgtest: could not force quest option: {}", e.toString());
		}
	}

	private static java.lang.reflect.Field findField(Class<?> type, String name) {
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			try {
				return c.getDeclaredField(name);
			} catch (NoSuchFieldException ignored) {
			}
		}
		return null;
	}

}
