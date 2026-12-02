package dev.xkmc.gensokyolegacy.compat.l2lib;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DataPackRegistryEvent;

import javax.annotation.Nullable;
import java.util.stream.Stream;

/**
 * A datapack registry registered through {@link DataPackRegistryEvent.NewRegistry}.
 */
public record DatapackReg<T>(ResourceKey<Registry<T>> key, Codec<T> codec) {

	/**
	 * Registered as a local (non-synced) datapack registry.
	 *
	 * <p>Upstream used the synced overload. On Fabric 1.20.1, syncing a custom datapack registry
	 * whose element codecs are self-referential (dialogs/quests/trades reference their own registry
	 * through holders) makes the vanilla login packet fail to decode on the client:
	 * "Failed to decode: Registry does not exist: gensokyolegacy:dialog", which drops the player
	 * before they ever reach the world. Both sides ship the same JSONs in the mod jar, so each side
	 * loads the data from its own resources instead; server-only datapacks that modify these
	 * registries are therefore not propagated to clients (documented limitation).
	 */
	public void onRegister(DataPackRegistryEvent.NewRegistry event) {
		event.dataPackRegistry(key, codec);
	}

	@Nullable
	public Holder<T> get(RegistryAccess access, ResourceLocation id) {
		var reg = access.registry(key);
		if (reg.isEmpty()) return null;
		return reg.get().getHolder(ResourceKey.create(key, id)).orElse(null);
	}

	public Stream<Holder<T>> getAll(RegistryAccess access) {
		var reg = access.registry(key);
		if (reg.isEmpty()) return Stream.empty();
		return reg.get().holders().map(e -> e);
	}

}
