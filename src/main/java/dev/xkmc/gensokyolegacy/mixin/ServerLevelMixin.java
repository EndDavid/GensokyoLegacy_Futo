package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code EntityJoinLevelEvent} from the one funnel every server-side entity add goes through.
 *
 * <p>Forge fired it from {@code ServerLevel#addEntity}; {@code addFreshEntity}, {@code addWithUUID},
 * {@code addDuringTeleport} and the passenger adds all end up here. Cancelling the event makes the
 * add fail, which is what Forge did.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

	@Inject(at = @At("HEAD"), method = "addEntity", cancellable = true)
	private void gensokyolegacy$entityJoin(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (CommonEventBridges.postEntityJoin(entity, (ServerLevel) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

}
