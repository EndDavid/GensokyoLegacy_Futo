package net.minecraftforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;

/** Fired when an entity is added to a level (loaded from disk or freshly spawned). */
public class EntityJoinLevelEvent extends Event {

	private final Entity entity;
	private final Level level;
	private final boolean loadedFromDisk;

	public EntityJoinLevelEvent(Entity entity, Level level, boolean loadedFromDisk) {
		this.entity = entity;
		this.level = level;
		this.loadedFromDisk = loadedFromDisk;
	}

	public Entity getEntity() {
		return entity;
	}

	public Level getLevel() {
		return level;
	}

	public boolean loadedFromDisk() {
		return loadedFromDisk;
	}

}
