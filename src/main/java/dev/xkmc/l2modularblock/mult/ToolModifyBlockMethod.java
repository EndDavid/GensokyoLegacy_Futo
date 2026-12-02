package dev.xkmc.l2modularblock.mult;

import dev.xkmc.l2modularblock.type.MultipleBlockMethod;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import io.github.fabricators_of_create.porting_lib.tool.ToolAction;
import org.jetbrains.annotations.Nullable;

public interface ToolModifyBlockMethod extends MultipleBlockMethod {

	@Nullable
	BlockState getToolModifiedState(Block block, @Nullable BlockState current, BlockState old, UseOnContext ctx, ToolAction ability, boolean simulate);

}
