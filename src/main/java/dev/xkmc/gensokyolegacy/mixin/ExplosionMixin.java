package dev.xkmc.gensokyolegacy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Posts {@code ExplosionEvent.Detonate} for every explosion, vanilla ones included.
 *
 * <p>Forge fired it right after the explosion collected the entities in its box and before any of
 * them was hurt; listeners filter that list. The port only had the {@code BaseExplosion} path, and
 * its affected list was never filled, so the filter in {@code GeneralEventHandler} was a no-op.
 * Wrapping the {@code Level#getEntities} call here reproduces Forge's site without touching the
 * explosion's own state.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {

	@WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
	private List<Entity> gensokyolegacy$detonate(Level level, Entity source, AABB box,
												 Operation<List<Entity>> original) {
		List<Entity> entities = original.call(level, source, box);
		net.minecraftforge.event.ForgeEventFactory.onExplosionDetonate(level, (Explosion) (Object) this, entities, 0);
		return entities;
	}

}
