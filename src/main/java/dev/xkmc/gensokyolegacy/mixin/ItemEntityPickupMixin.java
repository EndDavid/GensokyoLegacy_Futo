package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts {@code EntityItemPickupEvent}; cancelling it leaves the item on the ground. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityPickupMixin {

	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$pickup(Player player, CallbackInfo ci) {
		if (player == null) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.pickup++;
		var event = new EntityItemPickupEvent(player, (ItemEntity) (Object) this);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) ci.cancel();
	}

}
