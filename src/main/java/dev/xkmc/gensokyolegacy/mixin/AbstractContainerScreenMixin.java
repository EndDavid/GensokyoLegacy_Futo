package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.GLClientEventHandlers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {

	@Inject(method = "renderSlot", at = @At("TAIL"))
	public void gensokyolegacy$renderSlotContent(GuiGraphics g, Slot slot, CallbackInfo ci) {
		GLClientEventHandlers.onSlotRender(g, slot.getItem(), slot);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$mousePressed(double mouseX, double mouseY, int button,
											 CallbackInfoReturnable<Boolean> cir) {
		var event = new net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre(
				(net.minecraft.client.gui.screens.Screen) (Object) this, mouseX, mouseY, button);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) cir.setReturnValue(true);
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"))
	private void gensokyolegacy$mouseReleased(double mouseX, double mouseY, int button,
											  CallbackInfoReturnable<Boolean> cir) {
		MinecraftForge.EVENT_BUS.post(new net.minecraftforge.client.event.ScreenEvent.MouseButtonReleased(
				(net.minecraft.client.gui.screens.Screen) (Object) this, mouseX, mouseY, button));
	}

	// MouseScrolled is not posted: vanilla declares it as a default method on GuiEventListener
	// and no screen overrides it, so there is no method to inject into (see docs/04-compat-registry.md).


}
