package dev.xkmc.gensokyolegacy.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives every mapping that shares a key the state change.
 *
 * <p>Vanilla routes {@code set} through a single-entry map, so when two mappings use the same key
 * only one of them ever becomes "down". This mod binds its item-selector keys — including
 * {@code L2Keys.SHIFT} on left shift — so vanilla's sneak mapping stopped receiving the key and
 * sneak appeared broken until it was rebound. Forge patched this the same way.
 */
@Mixin(KeyMapping.class)
public class KeyMappingMixin {

	@Inject(method = "set", at = @At("HEAD"), cancellable = true)
	private static void gensokyolegacy$setAll(InputConstants.Key key, boolean pressed, CallbackInfo ci) {
		for (KeyMapping mapping : KeyMapping.ALL.values())
			if (mapping.key.equals(key)) mapping.setDown(pressed);
		ci.cancel();
	}

}
