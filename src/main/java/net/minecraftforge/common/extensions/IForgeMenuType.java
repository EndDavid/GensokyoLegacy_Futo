package net.minecraftforge.common.extensions;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;

import java.util.function.Supplier;

/**
 * Forge's menu-type factory that carries extra opening data. Fabric models that with
 * {@code ExtendedScreenHandlerFactory}; this type keeps Forge's call shape for registration.
 */
public interface IForgeMenuType<T extends AbstractContainerMenu> {

	static <T extends AbstractContainerMenu> MenuType<T> create(net.minecraft.world.inventory.MenuType.MenuSupplier<T> factory) {
		return new MenuType<>(factory, FeatureFlags.VANILLA_SET);
	}

}
