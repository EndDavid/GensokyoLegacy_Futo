package dev.xkmc.gensokyolegacy.content.item.character;

import net.minecraft.world.level.Level;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Strange glasses: worn in the head armor slot (right-click to equip).
 * While worn, sealing-pot borders render and every entity glows white (client side only).
 */
public class StrangeGlassesItem extends Item implements net.minecraft.world.item.Equipable,
		dev.emi.trinkets.api.Trinket {

	public StrangeGlassesItem(Properties properties) {
		super(properties.stacksTo(1));
	}





	public @Nullable EquipmentSlot getEquipmentSlot(ItemStack stack) {
		return EquipmentSlot.HEAD;
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.HEAD;
	}



	/**
	 * Worn on the face: Trinkets has a {@code head/face} slot, which is where glasses belong. The
	 * head armour slot still works too (see {@link #isWearing}), so either way of wearing them is
	 * accepted.
	 */
	@Override
	public boolean canEquip(ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
							LivingEntity entity) {
		return dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets.FACE
				.equals(slot.inventory().getSlotType().getName());
	}

	public static boolean isWearing(LivingEntity le) {
		if (le.getItemBySlot(EquipmentSlot.HEAD).is(GLItems.STRANGE_GLASSES.get()))
			return true;
		// the face trinket slot is the other way to wear them
		return dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets
				.hasItem(le, GLItems.STRANGE_GLASSES.get());
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.STRANGE_GLASSES_LORE.get());
	}

}
