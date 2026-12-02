package net.minecraftforge.common.capabilities;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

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

	private ForgeCapabilities() {
	}

}
