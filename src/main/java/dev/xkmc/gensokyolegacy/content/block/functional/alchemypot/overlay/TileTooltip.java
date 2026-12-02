package dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;

import java.util.List;

public record TileTooltip(List<ItemStack> items, List<FluidStack> fluids, int w, int h) implements TooltipComponent {
}
