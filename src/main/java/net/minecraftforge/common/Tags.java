package net.minecraftforge.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Forge's common tag constants, mapped to the Fabric/common ({@code c:}) tags this port uses.
 * Only the constants the mod references are declared.
 */
public final class Tags {

	private Tags() {
	}

	public static final class Items {

		public static final TagKey<Item> INGOTS = tag("ingots");
		public static final TagKey<Item> GEMS = tag("gems");

		private Items() {
		}

		private static TagKey<Item> tag(String path) {
			return TagKey.create(Registries.ITEM, new ResourceLocation("c", path));
		}

	}

	public static final class Blocks {

		public static final TagKey<Block> ORES = tag("ores");

		private Blocks() {
		}

		private static TagKey<Block> tag(String path) {
			return TagKey.create(Registries.BLOCK, new ResourceLocation("c", path));
		}

	}

}
