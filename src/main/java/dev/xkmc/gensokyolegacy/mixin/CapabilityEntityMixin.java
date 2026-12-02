package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.compat.ForgeDataHolder;
import dev.xkmc.l2library.capability.entity.GeneralCapabilityHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.CapabilityStore;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Capability persistence on entities.
 *
 * <p>Forge patched {@code Entity#saveWithoutId}/{@code load} to write a {@code ForgeCaps}
 * compound built from the attached {@link ICapabilitySerializable}s, and invalidated the
 * attachment cache when the entity was removed. This port does not patch vanilla classes, so
 * the same three hooks live here instead.
 *
 * <p>Field name {@code ForgeCaps} is kept so saves stay readable by the Forge build.
 */
@Mixin(Entity.class)
public class CapabilityEntityMixin implements ForgeDataHolder {

	/** Forge's per-entity free-form tag, saved beside {@code ForgeCaps}. */
	@org.spongepowered.asm.mixin.Unique
	private final CompoundTag gensokyolegacy$forgeData = new CompoundTag();

	@Override
	public CompoundTag gensokyolegacy$forgeData() {
		return gensokyolegacy$forgeData;
	}

	@Inject(method = "saveWithoutId", at = @At("RETURN"))
	private void gensokyolegacy$saveCaps(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
		Entity self = (Entity) (Object) this;
		Map<ResourceLocation, net.minecraftforge.common.capabilities.ICapabilityProvider> providers =
				CapabilityStore.providers(self);
		if (providers.isEmpty()) return;
		CompoundTag caps = new CompoundTag();
		for (Map.Entry<ResourceLocation, net.minecraftforge.common.capabilities.ICapabilityProvider> e : providers.entrySet()) {
			if (e.getValue() instanceof ICapabilitySerializable<?> serializable) {
				caps.put(e.getKey().toString(), serializable.serializeNBT());
			}
		}
		if (!caps.isEmpty()) tag.put("ForgeCaps", caps);
		if (!gensokyolegacy$forgeData.isEmpty()) tag.put("ForgeData", gensokyolegacy$forgeData);
	}

	@Inject(method = "load", at = @At("RETURN"))
	private void gensokyolegacy$loadCaps(CompoundTag tag, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (tag.contains("ForgeData")) {
			var data = tag.getCompound("ForgeData");
			gensokyolegacy$forgeData.getAllKeys().forEach(gensokyolegacy$forgeData::remove);
			gensokyolegacy$forgeData.merge(data);
		}
		if (!tag.contains("ForgeCaps")) return;
		CapabilityStore.ensureAttached(self);
		CompoundTag caps = tag.getCompound("ForgeCaps");
		for (Map.Entry<ResourceLocation, net.minecraftforge.common.capabilities.ICapabilityProvider> e :
				CapabilityStore.providers(self).entrySet()) {
			if (!(e.getValue() instanceof ICapabilitySerializable<?> serializable)) continue;
			CompoundTag data = caps.getCompound(e.getKey().toString());
			if (!data.isEmpty()) serializable.deserializeNBT(data);
		}
	}

	@Inject(method = "remove", at = @At("RETURN"))
	private void gensokyolegacy$dropCaps(Entity.RemovalReason reason, CallbackInfo ci) {
		CapabilityStore.invalidate(this);
	}

}
