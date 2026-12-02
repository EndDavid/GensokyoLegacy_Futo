package dev.xkmc.gensokyolegacy.compat.rei;

import me.shedaniel.math.Point;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The six categories, all sharing one layout: inputs, arrow, outputs, then a few text lines.
 *
 * <p>Keeping the layout in one class means a category only has to name itself and pick an icon;
 * the game-specific rendering (an entity portrait, a custom bar) is deliberately traded for slots
 * plus text, which REI shows identically on every screen it is embedded in.
 */
public final class ReiCategories {

	private static final int SLOT = 18;
	private static final int GAP = 6;
	private static final int PAD = 4;
	private static final int COLS = 3;
	private static final int LINE = 10;
	private static final int PORTRAIT = 44;

	private ReiCategories() {
	}

	public static DisplayCategory<ReiDisplay> alchemy() {
		return new Simple(GensokyoLegacyIds.ALCHEMY, Component.translatable("jei.gensokyolegacy.alchemy"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks.ALCHEMY_POT.asStack()));
	}

	public static DisplayCategory<ReiDisplay> trade() {
		return new Simple(GensokyoLegacyIds.TRADE, Component.translatable("jei.gensokyolegacy.trade"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.asStack()));
	}

	public static DisplayCategory<ReiDisplay> quest() {
		return new Simple(GensokyoLegacyIds.QUEST, Component.translatable("jei.gensokyolegacy.quest"),
				EntryStacks.of(net.minecraft.world.item.Items.BOOK));
	}

	public static DisplayCategory<ReiDisplay> gift() {
		return new Simple(GensokyoLegacyIds.GIFT, Component.translatable("jei.gensokyolegacy.gift"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.GLItems.INVITATION_LETTER.asStack()));
	}

	public static DisplayCategory<ReiDisplay> interaction() {
		return new Simple(GensokyoLegacyIds.INTERACTION, Component.translatable("jei.gensokyolegacy.interaction"),
				EntryStacks.of(net.minecraft.world.item.Items.COOKIE));
	}

	public static DisplayCategory<ReiDisplay> shelfOffer() {
		return new Simple(GensokyoLegacyIds.SHELF_OFFER, Component.translatable("jei.gensokyolegacy.shelf_offer"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture.SHELF.asStack()));
	}

	public static DisplayCategory<ReiDisplay> questReward() {
		return new Simple(GensokyoLegacyIds.QUEST_REWARD, Component.translatable("jei.gensokyolegacy.quest_reward"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.GLItems.MAGIC_BOOK.asStack()));
	}

	public static DisplayCategory<ReiDisplay> treasureTower() {
		return new Simple(GensokyoLegacyIds.TREASURE_TOWER, Component.translatable("jei.gensokyolegacy.treasure_tower"),
				EntryStacks.of(dev.xkmc.gensokyolegacy.init.registrate.GLItems.TREASURE_TOWER.asStack()));
	}

	private static final class Simple implements DisplayCategory<ReiDisplay> {

		private final CategoryIdentifier<ReiDisplay> id;
		private final Component title;
		private final Renderer icon;

		private Simple(CategoryIdentifier<ReiDisplay> id, Component title, Renderer icon) {
			this.id = id;
			this.title = title;
			this.icon = icon;
		}

		@Override
		public CategoryIdentifier<? extends ReiDisplay> getCategoryIdentifier() {
			return id;
		}

		@Override
		public Component getTitle() {
			return title;
		}

		@Override
		public Renderer getIcon() {
			return icon;
		}

		@Override
		public int getDisplayWidth(ReiDisplay display) {
			int slots = Math.max(display.getInputEntries().size(), display.getOutputEntries().size());
			int cols = Math.min(Math.max(slots, 1), COLS);
			int width = PAD * 2 + cols * SLOT + GAP + 12 + GAP + SLOT;
			return display.portrait() == null ? width : width + PORTRAIT;
		}

		@Override
		public int getDisplayHeight() {
			// slot row + the three text lines the layout reserves + padding on both sides
			return PAD * 2 + SLOT + GAP + LINE * 3;
		}

		@Override
		public List<Widget> setupDisplay(ReiDisplay display, me.shedaniel.math.Rectangle bounds) {
			List<Widget> widgets = new ArrayList<>();
			int x = bounds.x + PAD;
			int y = bounds.y + PAD;
			int index = 0;
			for (EntryIngredient in : display.getInputEntries()) {
				if (index >= COLS) break;
				widgets.add(Widgets.createSlot(new Point(x + index * SLOT, y))
						.entries(in).markInput());
				index++;
			}
			int arrowX = x + Math.min(Math.max(display.getInputEntries().size(), 1), COLS) * SLOT + GAP;
			widgets.add(Widgets.createArrow(new Point(arrowX, y)));
			int outX = arrowX + 12 + GAP;
			index = 0;
			for (EntryIngredient out : display.getOutputEntries()) {
				if (index >= COLS) break;
				widgets.add(Widgets.createSlot(new Point(outX + index * SLOT, y))
						.entries(out).markOutput());
				index++;
			}
			if (display.portrait() != null) {
				int px = bounds.x + bounds.width - PORTRAIT;
				widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
					var level = net.minecraft.client.Minecraft.getInstance().level;
					if (level == null) return;
					var entity = display.portrait().create(level);
					if (!(entity instanceof net.minecraft.world.entity.LivingEntity living)) return;
					// (graphics, x, y, scale, yOffset, mouseX, entity)
					net.minecraft.client.gui.screens.inventory.InventoryScreen
							.renderEntityInInventoryFollowsMouse(graphics, px + PORTRAIT / 2,
									bounds.y + 40, 22, 0.0F, 0.0F, living);
				}));
			}
			int lineY = y + SLOT + GAP + 2;
			int shown = 0;
			for (Component line : display.lines()) {
				if (shown++ >= 3) break;
				widgets.add(Widgets.createLabel(new Point(x, lineY + (shown - 1) * LINE), line));
			}
			return widgets;
		}

	}

}
