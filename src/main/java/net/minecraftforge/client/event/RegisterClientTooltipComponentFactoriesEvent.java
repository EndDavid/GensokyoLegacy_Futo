package net.minecraftforge.client.event;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Fired so mods can turn their {@link TooltipComponent} into a client-side renderer. Recorded here
 * and replayed through Fabric's {@code TooltipComponentCallback}.
 */
public class RegisterClientTooltipComponentFactoriesEvent extends Event implements IModBusEvent {

	public static final Map<Class<? extends TooltipComponent>,
			Function<? extends TooltipComponent, ClientTooltipComponent>> FACTORIES = new LinkedHashMap<>();

	@SuppressWarnings("unchecked")
	public <T extends TooltipComponent> void register(Class<T> type,
													  Function<? super T, ? extends ClientTooltipComponent> factory) {
		FACTORIES.put(type, (Function<TooltipComponent, ClientTooltipComponent>) factory);
	}

}
