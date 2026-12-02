package dev.xkmc.gensokyolegacy.compat.rei;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * One page in one of the mod's REI categories.
 *
 * <p>REI only needs the entries and the category id to render a display; the extra lines are the
 * numbers a slot cannot show (fluid amounts, prices, quest text), drawn under the slots.
 */
public class ReiDisplay extends BasicDisplay {

	private final CategoryIdentifier<ReiDisplay> category;
	private final List<Component> lines;
	private final net.minecraft.world.entity.EntityType<?> portrait;

	public ReiDisplay(CategoryIdentifier<ReiDisplay> category, List<EntryIngredient> inputs,
					  List<EntryIngredient> outputs, List<Component> lines) {
		this(category, inputs, outputs, lines, null);
	}

	public ReiDisplay(CategoryIdentifier<ReiDisplay> category, List<EntryIngredient> inputs,
					  List<EntryIngredient> outputs, List<Component> lines,
					  @org.jetbrains.annotations.Nullable net.minecraft.world.entity.EntityType<?> portrait) {
		super(inputs, outputs);
		this.category = category;
		this.lines = List.copyOf(lines);
		this.portrait = portrait;
	}

	/** The character this page is about, drawn beside the slots; null for item-only pages. */
	@org.jetbrains.annotations.Nullable
	public net.minecraft.world.entity.EntityType<?> portrait() {
		return portrait;
	}

	public List<Component> lines() {
		return lines;
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return category;
	}

}
