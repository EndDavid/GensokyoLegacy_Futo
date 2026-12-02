package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts {@code AnvilUpdateEvent} before vanilla rebuilds the result.
 *
 * <p>A handler that sets an output replaces the result outright: doll repair and umbrella unlocks
 * live in item data that vanilla's repair maths cannot see, so the output has to be installed here.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

	@Shadow
	@Final
	private DataSlot cost;

	@Shadow
	private String itemName;


	@Inject(method = "createResult", at = @At("HEAD"), require = 0)
	private void gensokyolegacy$update(CallbackInfo ci) {
		var self = (AnvilMenu) (Object) this;
		ItemStack left = self.getSlot(0).getItem();
		ItemStack right = self.getSlot(1).getItem();
		dev.xkmc.gensokyolegacy.init.P2Counters.anvil++;
		var event = new AnvilUpdateEvent(left, right, itemName == null ? "" : itemName, cost.get(),
				((dev.xkmc.gensokyolegacy.mixin.ItemCombinerMenuAccessor) self).gensokyolegacy$getPlayer());
		MinecraftForge.EVENT_BUS.post(event);
		ItemStack out = event.getOutput();
		if (out == null || out.isEmpty()) return;
		self.getSlot(2).set(out);
		cost.set(event.getCost());
	}

}
