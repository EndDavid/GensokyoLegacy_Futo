package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.compat.LootSerializers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds this mod's global loot modifier codec before Porting Lib freezes its registry.
 *
 * <p>{@code PortingLibLoot.onInitialize} flushes and freezes
 * {@code porting_lib:global_loot_modifier_serializers}; anything registered afterwards is rejected
 * with "Registry is already frozen", and every loot modifier JSON that uses the codec then fails to
 * decode (the loot simply never gets added).
 */
@Mixin(targets = "io.github.fabricators_of_create.porting_lib.loot.PortingLibLoot")
public class PortingLibLootMixin {

	@Inject(method = "onInitialize", at = @At("HEAD"))
	private void gensokyolegacy$registerLootSerializer(CallbackInfo ci) {
		LootSerializers.registerAll();
	}

}
