package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * Fired while the tooltip of an item is built, so mods can append lines.
 * Forge dispatched it from {@code Item#appendHoverText}; the port bridges it there.
 */
public class ItemTooltipEvent extends PlayerEvent {

	private final ItemStack itemStack;
	private final List<net.minecraft.network.chat.Component> toolTip;
	private final boolean advanced;

	public ItemTooltipEvent(ItemStack itemStack, Player player,
							List<net.minecraft.network.chat.Component> toolTip, boolean advanced) {
		super(player);
		this.itemStack = itemStack;
		this.toolTip = toolTip;
		this.advanced = advanced;
	}

	public ItemStack getItemStack() {
		return itemStack;
	}

	public List<net.minecraft.network.chat.Component> getToolTip() {
		return toolTip;
	}

	public boolean getFlags() {
		return advanced;
	}

	/** No player is available when the tooltip is built outside a player context. */
	public static ItemTooltipEvent of(ItemStack stack, List<net.minecraft.network.chat.Component> lines) {
		return new ItemTooltipEvent(stack, null, lines, false);
	}

}
