package dev.xkmc.l2itemselector.init.data;

import com.tterrag.registrate.providers.RegistrateItemTagsProvider;
import dev.xkmc.l2itemselector.init.L2ItemSelector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class L2ISTagGen {

	public static final TagKey<Item> SELECTABLE = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation(L2ItemSelector.MODID, "selectable"));

	public static void genItemTags(RegistrateItemTagsProvider pvd) {
		pvd.addTag(SELECTABLE).add(Items.COMMAND_BLOCK, Items.CHAIN_COMMAND_BLOCK, Items.REPEATING_COMMAND_BLOCK, Items.STRUCTURE_BLOCK, Items.JIGSAW);
	}

}
