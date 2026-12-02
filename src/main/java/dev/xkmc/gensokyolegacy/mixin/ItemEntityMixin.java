package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.TreasureBasketEventHandlers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 has no post-entity-tick event, so the basket ageing runs at the tail of {@link ItemEntity#tick()}.
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {

	/** Forge's ItemEntity.lifespan; vanilla despawns at 6000 ticks and an expire listener may extend it. */
	private int gensokyolegacy$lifespan = 6000;

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V"))
	private void gensokyolegacy$expire(ItemEntity self) {
		if (self.getAge() >= gensokyolegacy$lifespan) {
			ItemExpireEvent event = new ItemExpireEvent(self, 0);
			MinecraftForge.EVENT_BUS.post(event);
			if (event.isCanceled() || event.getExtraLife() > 0) {
				gensokyolegacy$lifespan = Math.min(Short.MAX_VALUE - 1,
						self.getAge() + Math.max(1, event.getExtraLife()));
				return;
			}
		}
		self.discard();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void gensokyolegacy$basketAge(CallbackInfo ci) {
		TreasureBasketEventHandlers.onItemTick((ItemEntity) (Object) this);
	}

}
