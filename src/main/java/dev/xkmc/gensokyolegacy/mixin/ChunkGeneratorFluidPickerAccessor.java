package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.Supplier;

/**
 * The custom generator replaces the fluid picker the parent built (Forge did this through an
 * access transformer that also dropped {@code final}). An accessor mixin is the remap-safe way to
 * write that field here.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public interface ChunkGeneratorFluidPickerAccessor {

	@Mutable
	@Accessor("globalFluidPicker")
	void gensokyolegacy$setGlobalFluidPicker(Supplier<Aquifer.FluidPicker> picker);

	@Accessor("globalFluidPicker")
	Supplier<Aquifer.FluidPicker> gensokyolegacy$getGlobalFluidPicker();

}
