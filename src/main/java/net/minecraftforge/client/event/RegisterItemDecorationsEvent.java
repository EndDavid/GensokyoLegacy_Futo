package net.minecraftforge.client.event;

import net.minecraft.world.item.Item;
import net.minecraftforge.client.IItemDecorator;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Fired during client setup so mods can decorate item icons. Registrations are recorded here and
 * replayed by the client render bridge (Porting Lib's {@code ItemDecorationsCallback}).
 */
public class RegisterItemDecorationsEvent extends Event implements IModBusEvent {

	public record Entry(Item item, IItemDecorator decorator) {
	}

	public static final List<Entry> ENTRIES = new ArrayList<>();

	public void register(Item item, IItemDecorator decorator) {
		ENTRIES.add(new Entry(item, decorator));
	}

}
