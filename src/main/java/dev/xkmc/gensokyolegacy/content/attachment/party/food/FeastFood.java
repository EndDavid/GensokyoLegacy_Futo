package dev.xkmc.gensokyolegacy.content.attachment.party.food;

import com.nhoryzon.mc.farmersdelight.block.FeastBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Farmer's Delight feast: servings counted <em>down</em>, food on a serving item rather than on
 * the block. Every feast is the same {@code FeastBlock} class but hands out a different item, so
 * the serving is asked of the block.
 *
 * <p>The Fabric build keeps the serving item in a public field instead of exposing a
 * {@code getServingItem(state)} accessor, so it is read from there.
 *
 * @see "doc/design/party/food_mods.md"
 */
public class FeastFood extends AbstractCountdownFood {

	@Override
	public boolean handles(Block block) {
		return block instanceof FeastBlock;
	}

	/**
	 * The slice a feast hands over, which is both the item and the food; a fresh stack because the
	 * result is shared.
	 */
	@Override
	public ItemStack serving(BlockState state) {
		if (!(state.getBlock() instanceof FeastBlock feast)) return ItemStack.EMPTY;
		if (feast.servingItem == null) return ItemStack.EMPTY;
		return new ItemStack(feast.servingItem);
	}

}
