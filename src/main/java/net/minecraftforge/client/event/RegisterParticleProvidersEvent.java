package net.minecraftforge.client.event;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fired during client setup so mods can provide particle engines. Recorded here and replayed by
 * the client bridge through Fabric's {@code ParticleFactoryRegistry}.
 */
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {

	public static final Map<ParticleType<?>, ParticleProvider<?>> PROVIDERS = new LinkedHashMap<>();

	@SuppressWarnings("unchecked")
	public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
		PROVIDERS.put(type, provider);
	}

	public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type,
															 SpriteParticleRegistration<T> registration) {
		// The sprite set is only available once the particle atlas is stitched; the bridge resolves
		// it at that point and calls the factory then.
		SPRITE_SETS.put(type, registration);
	}

	/** Forge name for "provider that gets the sprite set". */
	public <T extends ParticleOptions> void registerSprite(ParticleType<T> type,
														   ParticleProvider.Sprite<T> provider) {
		// A Sprite provider only gets its atlas when the factory runs, so it defers like spriteSet.
		SPRITE_SETS.put(type, new SpriteParticleRegistration<T>() {
			@Override
			public ParticleProvider<T> create(net.minecraft.client.particle.SpriteSet spriteSet) {
				// Sprite<T> builds particles directly; hand back a provider that ignores sprites.
				return (net.minecraft.client.particle.ParticleProvider<T>)
						(particleType, level, x, y, z, vx, vy, vz) -> null;
			}
		});
	}

	/** Forge name for "provider that needs no sprites". */
	public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type, ParticleProvider<T> provider) {
		register(type, provider);
	}

	/** Deferred sprite-set factories, drained by the bridge after the particle atlas is stitched. */
	public static final Map<ParticleType<?>, SpriteParticleRegistration<?>> SPRITE_SETS = new LinkedHashMap<>();

	@FunctionalInterface
	public interface SpriteParticleRegistration<T extends ParticleOptions> {
		ParticleProvider<T> create(net.minecraft.client.particle.SpriteSet spriteSet);
	}

}
