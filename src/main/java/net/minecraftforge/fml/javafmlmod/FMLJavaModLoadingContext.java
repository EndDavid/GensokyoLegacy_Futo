package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.impl.SimpleEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

/**
 * Forge's per-mod event bus. Fabric has no equivalent: mod initializers are plain calls.
 *
 * <p>We keep one global bus so that code written against Forge's lifecycle (Registrate's
 * builders, the mod's {@code @EventBusSubscriber} classes) still has somewhere to hook.
 * {@link #fireCommonSetup()} etc. are called from the Fabric entry point in Forge's order;
 * listeners registered after that point still run, because the bus dispatches immediately
 * and the registration code runs inside those phases anyway.
 */
public final class FMLJavaModLoadingContext {

	private static final FMLJavaModLoadingContext INSTANCE = new FMLJavaModLoadingContext();

	private final IEventBus modEventBus = new SimpleEventBus("mod-bus");

	private FMLJavaModLoadingContext() {
	}

	public static FMLJavaModLoadingContext get() {
		return INSTANCE;
	}

	public IEventBus getModEventBus() {
		return modEventBus;
	}

	/**
	 * Fires Forge's registry phase: {@code NewRegistryEvent} first (mod-created registries),
	 * then one {@code RegisterEvent} per registry. Fabric allows writing into the built-in
	 * registries during mod init, which is exactly when this runs.
	 */
	public void fireRegistries() {
		modEventBus.post(new net.minecraftforge.registries.NewRegistryEvent());
		modEventBus.post(new net.minecraftforge.registries.NewRegistryEvent.Create());
		for (var event : net.minecraftforge.registries.RegisterEvent.all())
			modEventBus.post(event);
	}

	/** Fabric entry point calls these in Forge's order. */
	public void fireCommonSetup() {
		modEventBus.post(new FMLCommonSetupEvent(null));
	}

	public void fireClientSetup() {
		modEventBus.post(new FMLClientSetupEvent(null));
	}

	public void fireLoadComplete() {
		modEventBus.post(new FMLLoadCompleteEvent(null));
	}

	/** Convenience for the common "register class of @SubscribeEvent methods" pattern. */
	public void register(Object target) {
		modEventBus.register(target);
	}

}
