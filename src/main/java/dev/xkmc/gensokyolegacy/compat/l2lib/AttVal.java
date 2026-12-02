package dev.xkmc.gensokyolegacy.compat.l2lib;

import dev.xkmc.l2library.capability.entity.GeneralCapabilityHolder;
import dev.xkmc.l2library.capability.entity.GeneralCapabilityTemplate;
import dev.xkmc.l2library.capability.player.PlayerCapabilityTemplate;
import net.minecraft.world.entity.player.Player;

public interface AttVal<H, T extends GeneralCapabilityTemplate<H, T>> {

	AttType<H, T> type();

	interface CapVal<E, T extends GeneralCapabilityTemplate<E, T>>
			extends AttVal<E, T> {

	}

	interface PlayerVal<T extends PlayerCapabilityTemplate<T>> extends AttVal<Player, T> {

	}

}
