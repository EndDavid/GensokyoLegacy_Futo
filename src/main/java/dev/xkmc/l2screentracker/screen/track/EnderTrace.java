package dev.xkmc.l2screentracker.screen.track;

import dev.xkmc.l2screentracker.screen.base.LayerPopType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import io.github.fabricators_of_create.porting_lib.util.NetworkHooks;

import javax.annotation.Nullable;

public class EnderTrace extends TrackedEntryType<NoData> {

	@Override
	public LayerPopType restoreMenuNotifyClient(ServerPlayer player, NoData data, @Nullable Component comp) {
		if (comp == null) comp = Component.translatable("container.enderchest");
		NetworkHooks.openScreen(player, new SimpleMenuProvider((wid, inv, pl) ->
				ChestMenu.threeRows(wid, inv, pl.getEnderChestInventory()), comp));
		return LayerPopType.REMAIN;
	}

}
