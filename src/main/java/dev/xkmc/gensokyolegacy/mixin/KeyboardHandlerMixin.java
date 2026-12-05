package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts Forge's raw {@code InputEvent.Key}. The selector wheel's arrow-key navigation and
 * numeric-key selection were Forge-only otherwise, which made the side wheels unreachable.
 */
@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

	@Inject(at = @At("HEAD"), method = "keyPress")
	private void gensokyolegacy$keyPress(long window, int key, int scancode, int action,
										 int modifiers, CallbackInfo ci) {
		if (window != Minecraft.getInstance().getWindow().getWindow()) return;
		ClientEventBridges.postKey(key, scancode, action, modifiers);
	}

}
