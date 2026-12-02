package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Posts Forge's {@link ScreenEvent.Init.Post} and {@link ScreenEvent.BackgroundRendered}.
 *
 * <p>Forge patched {@code Screen} to fire these; the mod's tab system listens for them. Mouse events
 * are posted from {@link AbstractContainerScreenMixin}: vanilla 1.20.1 only defines the mouse
 * handlers on the container screen, not on {@code Screen} itself.
 */
@Mixin(Screen.class)
public class ScreenEventsMixin {

	@Shadow
	protected List<GuiEventListener> children;

	@Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
	private void gensokyolegacy$screenInit(CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		MinecraftForge.EVENT_BUS.post(new ScreenEvent.Init.Post(self, children::add));
	}

	@Inject(method = "renderBackground", at = @At("TAIL"))
	private void gensokyolegacy$backgroundRendered(GuiGraphics graphics, CallbackInfo ci) {
		MinecraftForge.EVENT_BUS.post(new ScreenEvent.BackgroundRendered((Screen) (Object) this, graphics));
	}

}
