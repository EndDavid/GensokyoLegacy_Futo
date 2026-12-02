package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the player a combiner menu belongs to.
 *
 * <p>The field lives on {@code ItemCombinerMenu} and is protected, so an {@code @Shadow} from the
 * {@code AnvilMenu} mixin cannot see it; an accessor mixin works and is remapped like any other
 * member access.
 */
@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerMenuAccessor {

	@Accessor("player")
	Player gensokyolegacy$getPlayer();

}
