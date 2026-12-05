package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts {@code InputEvent.MouseScrollingEvent} from {@code MouseHandler#onScroll}. The delta is
 * scaled the same way vanilla does it before the rest of the handler runs, matching the value
 * Forge put on the event; a cancelled event consumes the scroll so the hotbar/selector does not
 * also act on it.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

	@Inject(at = @At("HEAD"), method = "onPress", cancellable = true)
	private void gensokyolegacy$mousePress(long window, int button, int action, int modifiers, CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		if (window != minecraft.getWindow().getWindow()) return;
		if (ClientEventBridges.postMouseButton(button, action, modifiers)) ci.cancel();
	}

	@Inject(at = @At("HEAD"), method = "onScroll", cancellable = true)
	private void gensokyolegacy$mouseScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		if (window != minecraft.getWindow().getWindow()) return;
		double delta = (minecraft.options.discreteMouseScroll().get() ? Math.signum(yOffset) : yOffset)
				* minecraft.options.mouseWheelSensitivity().get();
		if (ClientEventBridges.postScroll(delta)) ci.cancel();
	}

}
