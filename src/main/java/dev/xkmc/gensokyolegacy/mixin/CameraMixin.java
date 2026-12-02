package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "setup", at = @At("TAIL"))
	private void gensokyolegacy$cameraAngles(BlockGetter level, Entity entity, boolean detached,
											 boolean thirdPerson, float partialTick, CallbackInfo ci) {
		var event = ClientEventBridges.postCameraAngles((Camera) (Object) this, partialTick);
		if (event.getYaw() != ((Camera) (Object) this).getYRot() || event.getPitch() != ((Camera) (Object) this).getXRot()) {
			setRotation(event.getYaw(), event.getPitch());
		}
	}

}
