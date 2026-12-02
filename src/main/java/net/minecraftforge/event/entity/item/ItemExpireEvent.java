package net.minecraftforge.event.entity.item;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.eventbus.api.Event;

/** Fired when an item entity would despawn; {@code extraLife} can extend its lifespan. */
public class ItemExpireEvent extends Event {

	private final ItemEntity entity;
	private int extraLife;

	public ItemExpireEvent(ItemEntity entity, int extraLife) {
		this.entity = entity;
		this.extraLife = extraLife;
	}

	public ItemEntity getEntity() {
		return entity;
	}

	public int getExtraLife() {
		return extraLife;
	}

	public void setExtraLife(int extraLife) {
		this.extraLife = extraLife;
	}

}
