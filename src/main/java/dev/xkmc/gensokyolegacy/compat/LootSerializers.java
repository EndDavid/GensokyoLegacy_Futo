package dev.xkmc.gensokyolegacy.compat;

import com.mojang.serialization.Codec;
import dev.xkmc.gensokyolegacy.compat.l2lib.AddItemModifier;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import io.github.fabricators_of_create.porting_lib.loot.PortingLibLoot;
import net.minecraft.core.Registry;

/**
 * Registers this mod's global loot modifier codecs with Porting Lib.
 *
 * <p>Kept in its own class with no other dependencies: it runs from a mixin at the head of Porting
 * Lib's initialiser, and pulling in {@code GLMisc} there initialised half the mod (config, menus,
 * biome registration) before the game was ready — which crashed in production when an unrelated
 * dependency was missing.
 */
public final class LootSerializers {

	private LootSerializers() {
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void registerAll() {
		var registry = PortingLibLoot.GLOBAL_LOOT_MODIFIER_SERIALIZERS.get();
		register(registry, "add_item", AddItemModifier.CODEC);
	}

	private static <T> void register(Registry<Codec<? extends T>> registry, String path,
									 Codec<? extends T> codec) {
		var id = GensokyoLegacy.loc(path);
		if (registry.containsKey(id)) return;
		Registry.register(registry, id, codec);
	}

}
