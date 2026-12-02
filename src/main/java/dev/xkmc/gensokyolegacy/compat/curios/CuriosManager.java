package dev.xkmc.gensokyolegacy.compat.curios;

import dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets;
import dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem;
import dev.xkmc.gensokyolegacy.content.item.character.WingItem;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanCurioItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The mod's "what is this entity wearing in its accessory slots" view.
 *
 * <p>The name is kept from upstream (where it wrapped Curios) so call sites stay identical; the
 * implementation now sits on Trinkets — see {@link GLTrinkets}. The methods are deliberately
 * "scan and filter" rather than "ask for slot X", because Trinkets' slot names are data-driven and
 * a mod pack may rename or add them.
 */
public class CuriosManager {

	/** True when the item is worn in any trinket slot. */
	public static boolean hasItem(LivingEntity le, Item item, boolean checkRender) {
		return GLTrinkets.hasItem(le, item);
	}

	/**
	 * The pair of wings a wearer has on, whichever slot it is in. Both wing items draw the same rig,
	 * so the draw asks for the stack rather than for a yes/no: which item it is picks the texture.
	 */
	public static Optional<ItemStack> getWings(LivingEntity le, boolean checkRender) {
		ItemStack chest = le.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof WingItem) return Optional.of(chest);
		return GLTrinkets.firstOf(le, stack -> stack.getItem() instanceof WingItem);
	}

	public static List<ItemStack> getCurioHats(LivingEntity le) {
		List<ItemStack> ans = new ArrayList<>();
		for (ItemStack stack : GLTrinkets.equipped(le))
			if (stack.getItem() instanceof TouhouHatItem) ans.add(stack);
		return ans;
	}

	public static List<ItemStack> getEquippedTalismans(LivingEntity le) {
		List<ItemStack> ans = new ArrayList<>();
		for (ItemStack stack : GLTrinkets.equipped(le))
			if (stack.getItem() instanceof TalismanCurioItem) ans.add(stack);
		return ans;
	}

}
