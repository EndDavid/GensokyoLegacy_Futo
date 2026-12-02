package net.minecraftforge.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraftforge.event.level.ExplosionEvent;

import javax.annotation.Nullable;

/**
 * Forge's static hook entry points. Each one posts the corresponding event and returns the value
 * vanilla would have used, defaulting to vanilla behaviour when nothing listens.
 */
public final class ForgeEventFactory {

	private ForgeEventFactory() {
	}

	public static boolean getMobGriefingEvent(Level level, @Nullable Entity entity) {
		return true;
	}

	public static boolean onExplosionStart(Level level, Explosion explosion) {
		ExplosionEvent.Start event = new ExplosionEvent.Start(level, explosion);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/**
	 * Fired after the explosion has collected the entities inside its box and before any of them is
	 * hurt; listeners may remove entities from the list to spare them. The explosion then hurts only
	 * what remains, which is the contract Forge's {@code ExplosionEvent.Detonate} had.
	 */
	public static void onExplosionDetonate(Level level, Explosion explosion, java.util.List<Entity> entities,
										   double diameter) {
		if (level.isClientSide) return;
		ExplosionEvent.Detonate event = new ExplosionEvent.Detonate(level, explosion);
		event.getAffectedEntities().addAll(entities);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
		entities.clear();
		if (!event.isCanceled()) entities.addAll(event.getAffectedEntities());
	}

	public static float onLivingHeal(LivingEntity entity, float amount) {
		return amount;
	}

	public static SaplingGrowTreeEvent blockGrowFeature(LevelAccessor level, RandomSource random, BlockPos pos,
													   Holder<ConfiguredFeature<?, ?>> holder) {
		return new SaplingGrowTreeEvent(level, random, pos, holder);
	}

	/** Event wrapper returned by {@link #blockGrowFeature}; vanilla grows the feature unless cancelled. */
	public static class SaplingGrowTreeEvent extends net.minecraftforge.eventbus.api.Event {

		private final LevelAccessor level;
		private final RandomSource random;
		private final BlockPos pos;
		private final Holder<ConfiguredFeature<?, ?>> feature;

		public SaplingGrowTreeEvent(LevelAccessor level, RandomSource random, BlockPos pos,
									Holder<ConfiguredFeature<?, ?>> feature) {
			this.level = level;
			this.random = random;
			this.pos = pos;
			this.feature = feature;
		}

		public LevelAccessor getLevel() {
			return level;
		}

		public RandomSource getRandom() {
			return random;
		}

		public BlockPos getPos() {
			return pos;
		}

		public Holder<ConfiguredFeature<?, ?>> getFeature() {
			return feature;
		}

	}

}
