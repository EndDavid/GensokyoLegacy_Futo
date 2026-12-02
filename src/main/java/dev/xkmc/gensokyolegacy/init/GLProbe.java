package dev.xkmc.gensokyolegacy.init;

import io.github.fabricators_of_create.porting_lib.common.util.Lazy;
import io.github.fabricators_of_create.porting_lib.entity.PartEntity;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import io.github.fabricators_of_create.porting_lib.registries.RegistryEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluids;

/**
 * P0.5 assembly probe: the four Porting Lib subsystems the migration leans on.
 * Runs once at startup and logs a line per check, so a broken dependency shows up
 * in the log instead of surfacing later as a missing class in gameplay code.
 */
public final class GLProbe {

	private GLProbe() {
	}

	public static void run() {
		// 1. Lazy + FluidStack (fluids module, replaces net.minecraftforge.fluids.FluidStack).
		Lazy<FluidStack> lazy = Lazy.of(() -> new FluidStack(Fluids.WATER, 1000));
		GensokyoLegacy.LOGGER.info("[probe] FluidStack via Lazy: {} mB of {}", lazy.get().getAmount(),
				lazy.get().getFluid());

		// 2. Plain vanilla registration still works next to the compat layer.
		ResourceLocation id = new ResourceLocation(GensokyoLegacy.MODID, "probe_block");
		Block block = Registry.register(BuiltInRegistries.BLOCK, id,
				new Block(BlockBehaviour.Properties.of()));
		Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()));
		GensokyoLegacy.LOGGER.info("[probe] registered block {}", BuiltInRegistries.BLOCK.getKey(block));

		// 3. Datapack registries (the 147 dialog/quest/trade JSONs hang off this).
		RegistryEvents.NEW_DATAPACK_REGISTRY.register(registry ->
				GensokyoLegacy.LOGGER.info("[probe] datapack registry hook fired"));
		GensokyoLegacy.LOGGER.info("[probe] datapack registry listener attached");

		// 4. Multipart entity base class resolves (Forge PartEntity replacement).
		GensokyoLegacy.LOGGER.info("[probe] PartEntity present: {}", PartEntity.class.getName());
	}

}
