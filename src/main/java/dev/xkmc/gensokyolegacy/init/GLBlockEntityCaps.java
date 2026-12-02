package dev.xkmc.gensokyolegacy.init;

import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyPotBlockEntity;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import net.minecraftforge.items.BlockEntityCaps;

/**
 * Wires the block entities that expose an item handler but are not vanilla {@code Container}s.
 *
 * <p>Forge resolved this through the capability system; the port keeps an explicit table. Without
 * this the alchemy pot answered {@code null} to every automation lookup (hoppers, the home chest
 * search, Marisa's container tasks), even though {@link AlchemyPotBlockEntity#getItemCap} existed.
 */
public final class GLBlockEntityCaps {

	private GLBlockEntityCaps() {
	}

	public static void register() {
		BlockEntityCaps.register(GLBlocks.ALCHEMY_POT_BE.get(), be -> be.getItemCap(null));
	}

}
