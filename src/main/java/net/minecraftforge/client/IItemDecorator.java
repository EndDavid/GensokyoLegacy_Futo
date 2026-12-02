package net.minecraftforge.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's item-decoration hook: draw something on top of an item's slot icon.
 * The client bridge calls every registered decorator after the vanilla item is drawn.
 */
public interface IItemDecorator {

	boolean render(GuiGraphics graphics, Font font, ItemStack stack, int xOffset, int yOffset);

}
