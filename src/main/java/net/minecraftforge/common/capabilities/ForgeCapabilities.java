package net.minecraftforge.common.capabilities;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/**
 * Forge's well-known capability tokens. Block-entity lookups go through
 * {@link net.minecraftforge.items.BlockEntityCaps} instead of a generic capability query.
 */
public final class ForgeCapabilities {

	public static final Capability<IItemHandler> ITEM_HANDLER =
			CapabilityManager.get(new CapabilityToken<IItemHandler>() {
			});

	public static final Capability<IFluidHandler> FLUID_HANDLER =
			CapabilityManager.get(new CapabilityToken<IFluidHandler>() {
			});

	public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM =
			CapabilityManager.get(new CapabilityToken<IFluidHandlerItem>() {
			});

	private ForgeCapabilities() {
	}

}
