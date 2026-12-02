package net.minecraftforge.client.event;

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fired during client setup so mods can tint blocks/items. Recorded here; the client bridge
 * replays them through Fabric's {@code ColorProviderRegistry}.
 */
public class RegisterColorHandlersEvent extends Event implements IModBusEvent {

	public static final Map<net.minecraft.world.level.block.Block, BlockColor> BLOCK_COLORS = new LinkedHashMap<>();
	public static final Map<net.minecraft.world.item.Item, ItemColor> ITEM_COLORS = new LinkedHashMap<>();

	public static class Block extends RegisterColorHandlersEvent {

		public void register(BlockColor color, net.minecraft.world.level.block.Block... blocks) {
			for (net.minecraft.world.level.block.Block block : blocks) BLOCK_COLORS.put(block, color);
		}

	}

	public static class Item extends RegisterColorHandlersEvent {

		public void register(ItemColor color, net.minecraft.world.item.Item... items) {
			for (net.minecraft.world.item.Item item : items) ITEM_COLORS.put(item, color);
		}

	}

}
