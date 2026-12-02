package dev.xkmc.gensokyolegacy.content.attachment.party.food;

import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyFoodHandler;
import net.minecraftforge.fml.ModList;

/**
 * Registers one handler per kind of block food, in priority order. Most name a block class
 * belonging to another mod, so each is only <b>constructed</b> when that mod is present.
 *
 * @see "doc/design/party/food_mods.md"
 */
public final class BlockFoods {

	private static final String FD = "farmersdelight";
	private static final String YSF = "youkaisfeasts";
	private static final String KC = "kaleidoscope_cookery";
	private static final String DD = "displaydelight";
	private static final String SAR = "some_assembly_required";

	/**
	 * Register every known kind of block food. Call once, after the blocks exist. {@link BlockItemFood} must stay last.
	 */
	public static void register() {
		PartyFoodHandler.register(new CakeFood());
		// our own plate, so it needs no mod guard; it holds one food in a block entity
		PartyFoodHandler.register(new GensokyoPlateFood());

		// Farmer's Delight and Kaleidoscope Cookery both have working Fabric 1.20.1 builds, so their
		// block kinds are registered when those mods are present. The remaining kinds
		// (Youkais' Homecoming saucer/pot/board/steamer, Display Delight plates, Sandwich mod) still
		// have no Fabric build and stay in port/held-back/optional-compat (docs/04-compat-registry.md).
		if (loaded(FD)) {
			PartyFoodHandler.register(new FeastFood());
			PartyFoodHandler.register(new PieFood());
		}

		if (loaded(KC)) {
			PartyFoodHandler.register(new BiteFood());
			// plates only exist in newer Cookery builds; the class decides for itself
			if (PlateFood.available()) PartyFoodHandler.register(new PlateFood());
		}
		PartyFoodHandler.register(new BlockItemFood());
	}

	private static boolean loaded(String mod) {
		return ModList.get() == null || ModList.get().isLoaded(mod);
	}

	private BlockFoods() {
	}
}