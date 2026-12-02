package net.minecraftforge.client.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Fired before the first-person hand/item is rendered; cancelling hides it. */
@Cancelable
public class RenderHandEvent extends Event {

	private final InteractionHand hand;
	private final ItemStack itemStack;

	public RenderHandEvent(InteractionHand hand, ItemStack itemStack) {
		this.hand = hand;
		this.itemStack = itemStack;
	}

	public InteractionHand getHand() {
		return hand;
	}

	public ItemStack getItemStack() {
		return itemStack;
	}

}
