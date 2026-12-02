package net.minecraftforge.client.extensions.common;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Forge's per-item client extensions: custom BEWLR renderer, font overrides, and use-time
 * behaviour. The port keeps the hook points; the client renderer bridge queries them.
 */
@OnlyIn(Dist.CLIENT)
public interface IClientItemExtensions {

	Map<net.minecraft.world.item.Item, IClientItemExtensions> REGISTRY = new ConcurrentHashMap<>();

	static void register(net.minecraft.world.item.Item item, IClientItemExtensions extensions) {
		if (item != null && extensions != null) REGISTRY.put(item, extensions);
	}

	static IClientItemExtensions of(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return DEFAULT;
		return REGISTRY.getOrDefault(stack.getItem(), DEFAULT);
	}

	IClientItemExtensions DEFAULT = new IClientItemExtensions() {
	};

	/** Forge let an item supply its own armor model; null means vanilla's. */
	@javax.annotation.Nullable
	default net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
			net.minecraft.world.entity.LivingEntity entity, ItemStack stack,
			net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<?> original) {
		return null;
	}

	/** Null means "use the vanilla item renderer". */
	default BlockEntityWithoutLevelRenderer getCustomRenderer() {
		return null;
	}

	default Font getFont(ItemStack stack, Font fallback) {
		return fallback;
	}

	/** Lazy supplier form, used when the renderer must be created on the client only. */
	default Supplier<BlockEntityWithoutLevelRenderer> getCustomRendererSupplier() {
		return this::getCustomRenderer;
	}

}
