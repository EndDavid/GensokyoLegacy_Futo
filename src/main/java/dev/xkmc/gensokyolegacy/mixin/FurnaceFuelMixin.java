package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public class FurnaceFuelMixin {

	@Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
	private void gensokyolegacy$fuel(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		int vanilla = cir.getReturnValueI();
		int result = CommonEventBridges.postFuel(stack, vanilla);
		if (result != vanilla) cir.setReturnValue(result);
	}

}
