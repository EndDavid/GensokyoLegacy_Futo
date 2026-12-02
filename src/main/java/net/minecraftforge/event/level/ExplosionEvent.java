package net.minecraftforge.event.level;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Explosion events: firing one allows mods to veto or rewrite the affected blocks. */
public class ExplosionEvent extends Event {

	private final Level level;
	private final Explosion explosion;

	public ExplosionEvent(Level level, Explosion explosion) {
		this.level = level;
		this.explosion = explosion;
	}

	public Level getLevel() {
		return level;
	}

	public Explosion getExplosion() {
		return explosion;
	}

	/** Posted before the explosion does anything; cancelling it aborts the explosion. */
	@Cancelable
	public static class Start extends ExplosionEvent {

		public Start(Level level, Explosion explosion) {
			super(level, explosion);
		}

	}

	@Cancelable
	public static class Detonate extends ExplosionEvent {

		private final java.util.List<net.minecraft.world.entity.Entity> affected =
				new java.util.ArrayList<>();

		public Detonate(Level level, Explosion explosion) {
			super(level, explosion);
		}

		/** The entities the explosion would hit; callers may filter this list. */
		public java.util.List<net.minecraft.world.entity.Entity> getAffectedEntities() {
			return affected;
		}

	}

}
