package dev.xkmc.gensokyolegacy.compat.rei;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;

/** The mod's REI category ids, one per page kind. */
public final class GensokyoLegacyIds {

	public static final CategoryIdentifier<ReiDisplay> ALCHEMY =
			CategoryIdentifier.of(GensokyoLegacy.loc("alchemy"));
	public static final CategoryIdentifier<ReiDisplay> TRADE =
			CategoryIdentifier.of(GensokyoLegacy.loc("trade"));
	public static final CategoryIdentifier<ReiDisplay> QUEST =
			CategoryIdentifier.of(GensokyoLegacy.loc("quest"));
	public static final CategoryIdentifier<ReiDisplay> GIFT =
			CategoryIdentifier.of(GensokyoLegacy.loc("gift"));
	public static final CategoryIdentifier<ReiDisplay> INTERACTION =
			CategoryIdentifier.of(GensokyoLegacy.loc("interaction"));
	public static final CategoryIdentifier<ReiDisplay> SHELF_OFFER =
			CategoryIdentifier.of(GensokyoLegacy.loc("shelf_offer"));
	public static final CategoryIdentifier<ReiDisplay> QUEST_REWARD =
			CategoryIdentifier.of(GensokyoLegacy.loc("quest_reward"));
	public static final CategoryIdentifier<ReiDisplay> TREASURE_TOWER =
			CategoryIdentifier.of(GensokyoLegacy.loc("treasure_tower"));

	private GensokyoLegacyIds() {
	}

}
