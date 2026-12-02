package dev.xkmc.gensokyolegacy.init.registrate;

import com.tterrag.registrate.util.entry.MenuEntry;
import dev.xkmc.gensokyolegacy.compat.l2lib.*;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.AppealConsumedCondition;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketScreen;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutMenu;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutScreen;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroMenu;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroScreen;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketMenu;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketScreen;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeMenu;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeScreen;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import io.github.fabricators_of_create.porting_lib.loot.IGlobalLootModifier;
import net.minecraftforge.registries.ForgeRegistries;

public class GLMisc {

	private static final SR<LootItemConditionType> LIC = SR.of(GensokyoLegacy.REG, Registries.LOOT_CONDITION_TYPE);
	/**
	 * {@code gensokyolegacy:appeal_consumed}, the gate every gift table tiers on.
	 */
	public static final Val<LootItemConditionType> APPEAL_CONSUMED =
			LIC.reg("appeal_consumed", () -> new LootItemConditionType(AppealConsumedCondition.SERIALIZER));

	public static final MenuEntry<TradeMenu> TRADE = GensokyoLegacy.REGISTRATE.menu("trade",
			TradeMenu::fromNetwork, () -> TradeScreen::new).register();

	// Opened with plain ServerPlayer#openMenu (no extra data), so this must stay a vanilla
	// MenuType: PortingLib's extended opening packet only understands ExtendedScreenHandlerType.
	public static final MenuEntry<TalismanPocketMenu> TALISMAN_POCKET = GensokyoLegacy.REGISTRATE.menu("talisman_pocket",
			(type, wid, inv) -> TalismanPocketMenu.fromNetwork(type, wid, inv, null),
			() -> TalismanPocketScreen::new).register();

	public static final MenuEntry<DollLoadoutMenu> DOLL_LOADOUT = GensokyoLegacy.REGISTRATE.menu("doll_loadout",
			DollLoadoutMenu::fromNetwork, () -> DollLoadoutScreen::new).register();

	/** Opened with plain {@code ServerPlayer#openMenu}; vanilla menu type on purpose (see above). */
	public static final MenuEntry<HakkeroMenu> MINI_HAKKERO = GensokyoLegacy.REGISTRATE.menu("mini_hakkero",
			(type, wid, inv) -> HakkeroMenu.fromNetwork(type, wid, inv, null),
			() -> HakkeroScreen::new).register();

	public static final MenuEntry<TreasureBasketMenu> TREASURE_BASKET = GensokyoLegacy.REGISTRATE.menu("treasure_basket",
			TreasureBasketMenu::fromNetwork, () -> TreasureBasketScreen::new).register();
	public static void register() {

	}

}
