package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import dev.xkmc.gensokyolegacy.event.TreasureBasketEventHandlers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 has no post-entity-tick event, so the basket ageing runs at the tail of {@link ItemEntity#tick()}.
 * Vanilla removes an item at age 6000 inside tick, so the expire event is posted at the same tail with
 * the still-valid item reference: the basket handler can collect it even though the entity is removed.
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {

	@Unique
	private boolean gensokyolegacy$expirePosted;

	@Inject(method = "tick", at = @At("TAIL"))
	private void gensokyolegacy$basketAge(CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		TreasureBasketEventHandlers.onItemTick(self);
		if (!self.level().isClientSide && !gensokyolegacy$expirePosted && self.getAge() >= 6000) {
			gensokyolegacy$expirePosted = true;
			MinecraftForge.EVENT_BUS.post(new ItemExpireEvent(self, 0));
			CommonEventBridges.firedExpire++;
		}
	}

}
