package dev.xkmc.gensokyolegacy.compat.rei;

import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.AlchemyRecipe;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.EntityInteractions;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.item.treasure.TreasureTowerClient;
import dev.xkmc.gensokyolegacy.content.rpg.network.QuestLootToClient;
import dev.xkmc.gensokyolegacy.content.rpg.reward.LootDrop;
import dev.xkmc.gensokyolegacy.content.rpg.reward.QuestLoot;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * REI counterpart of the upstream JEI plugin: the same six pages, built from the same data.
 *
 * <p>Displays are rebuilt on every REI reload (level load, {@code /reload}), which is when the
 * datapack registries and the datamaps are complete.
 */
public class GLReiPlugin implements REIClientPlugin {

	private static EntryIngredient stack(ItemStack stack) {
		return EntryIngredient.of(EntryStacks.of(stack));
	}

	private static EntryIngredient stack(Item item) {
		return EntryIngredient.of(EntryStacks.of(item));
	}

	private static List<EntryIngredient> items(Ingredient ingredient) {
		List<EntryIngredient> out = new ArrayList<>();
		var builder = EntryIngredient.builder();
		for (ItemStack stack : ingredient.getItems()) builder.add(EntryStacks.of(stack));
		var built = builder.build();
		if (!built.isEmpty()) out.add(built);
		return out;
	}

	/** A character has no item form, so her page is keyed by her spawn egg. */
	private static ItemStack egg(EntityType<?> type) {
		var egg = SpawnEggItem.byId(type);
		return egg == null ? new ItemStack(net.minecraft.world.item.Items.PLAYER_HEAD) : new ItemStack(egg);
	}

	@Override
	public void registerCategories(CategoryRegistry registry) {
		registry.add(ReiCategories.alchemy());
		registry.add(ReiCategories.trade());
		registry.add(ReiCategories.quest());
		registry.add(ReiCategories.gift());
		registry.add(ReiCategories.interaction());
		registry.add(ReiCategories.shelfOffer());
		registry.add(ReiCategories.questReward());
		registry.add(ReiCategories.treasureTower());

		registry.addWorkstations(GensokyoLegacyIds.ALCHEMY,
				stack(dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks.ALCHEMY_POT.asStack()));
		registry.addWorkstations(GensokyoLegacyIds.TRADE,
				stack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.COIN.asStack()));
		registry.addWorkstations(GensokyoLegacyIds.QUEST, stack(net.minecraft.world.item.Items.BOOK));
		registry.addWorkstations(GensokyoLegacyIds.GIFT,
				stack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.INVITATION_LETTER.asStack()));
		registry.addWorkstations(GensokyoLegacyIds.INTERACTION, stack(net.minecraft.world.item.Items.COOKIE));
		registry.addWorkstations(GensokyoLegacyIds.SHELF_OFFER,
				stack(dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture.SHELF.asStack()));
		registry.addWorkstations(GensokyoLegacyIds.QUEST_REWARD,
				stack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.MAGIC_BOOK.asStack()));
		registry.addWorkstations(GensokyoLegacyIds.TREASURE_TOWER,
				stack(dev.xkmc.gensokyolegacy.init.registrate.GLItems.TREASURE_TOWER.asStack()));
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
				"reitest: registered categories total={}", registry.size());
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		int before = registry.displaySize();
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		var access = level.registryAccess();

		// alchemy: the items that go in, the item that comes out, and the numbers a slot cannot show
		for (AlchemyRecipe<?> recipe : level.getRecipeManager().getAllRecipesFor(GLRecipes.ALCHEMY_RT.get())) {
			List<EntryIngredient> in = new ArrayList<>();
			for (Ingredient ingredient : recipe.getInputItems()) in.addAll(items(ingredient));
			List<EntryIngredient> out = new ArrayList<>();
			if (!recipe.resultItem.isEmpty()) out.add(stack(recipe.resultItem));
			List<Component> lines = new ArrayList<>();
			lines.add(Component.literal("Time: " + recipe.time + " ticks"));
			if (!recipe.resultFluid.isEmpty())
				lines.add(Component.literal("Fluid: " + recipe.resultFluid.getAmount() + " mB "
						+ recipe.resultFluid.getFluid().getBucket().getDescription().getString()));
			registry.add(new ReiDisplay(GensokyoLegacyIds.ALCHEMY, in, out, lines));
		}

		// trade: what the character takes, what she hands back, who she is
		for (Holder<TradeOffer> holder : CodecRegistry.TRADE.getAll(access).toList()) {
			TradeOffer offer = holder.value();
			List<EntryIngredient> in = new ArrayList<>();
			for (var entry : offer.ingredients()) {
				var ingredient = items(entry.ingredient());
				if (!ingredient.isEmpty()) in.add(ingredient.get(0));
			}
			List<Component> lines = List.of(
					Component.literal("From: " + offer.character().getDescription().getString()),
					Component.literal("Stock: " + offer.recurrence().maxStock()
							+ " / " + offer.recurrence().restockTime() + "t"));
			registry.add(new ReiDisplay(GensokyoLegacyIds.TRADE, in, List.of(stack(offer.result())), lines));
		}

		// quest: title, description and how many rewards; the page is keyed by the quest giver
		for (Holder<Quest> holder : CodecRegistry.QUEST.getAll(access).toList()) {
			Quest quest = holder.value();
			List<Component> lines = List.of(
					Component.literal(quest.title()),
					Component.literal(quest.description()),
					Component.literal("Rewards: " + quest.rewards().size()
							+ " / Requirements: " + quest.requirements().size()));
			registry.add(new ReiDisplay(GensokyoLegacyIds.QUEST,
					List.of(stack(egg(quest.character()))), List.of(), lines, quest.character()));
		}

		// party gift: who can be invited, her taste, and the items she prefers
		for (var pair : GLMeta.PARTY_TASTE.getAll(access).toList()) {
			EntityType<?> type = pair.getFirst().value();
			var taste = pair.getSecond();
			List<EntryIngredient> out = new ArrayList<>();
			var pref = GLMeta.GIFT_PREFERENCE.get(access, BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type));
			if (pref != null) {
				for (Item item : pref.override().keySet()) out.add(stack(item));
			}
			List<Component> lines = List.of(
					Component.literal("Weight: " + taste.weight()),
					Component.literal("Reputation: " + taste.minReputation() + ".." + taste.maxReputation()));
			registry.add(new ReiDisplay(GensokyoLegacyIds.GIFT, List.of(stack(egg(type))), out, lines, type));
		}

		// interaction: what each character answers to, and what she may hand over
		for (EntityType<?> type : EntityInteractions.characters()) {
			List<EntryIngredient> in = List.of(stack(egg(type)));
			List<EntryIngredient> out = new ArrayList<>();
			List<Component> lines = new ArrayList<>();
			for (var interaction : EntityInteractions.pageOf(type)) {
				lines.add(interaction.kind());
				for (var line : interaction.lines()) {
					for (ItemStack given : line.given()) {
						if (out.size() >= 3) break;
						out.add(stack(given));
					}
				}
			}
			registry.add(new ReiDisplay(GensokyoLegacyIds.INTERACTION, in, out, lines, type));
		}

		// shelf offer: the whole pool Morichika's shelf stocks from, with its price range
		var tag = BuiltInRegistries.ITEM.getTag(GLTagGen.MORICHIKA_OFFERS);
		if (tag.isPresent()) {
			for (var holder : tag.get()) {
				Item item = holder.value();
				var offer = GLMeta.MORICHIKA_OFFER.get(access, BuiltInRegistries.ITEM.wrapAsHolder(item));
				List<Component> lines = offer == null
						? List.of(Component.literal("Default price and stock"))
						: List.of(Component.literal("Price: " + offer.minPrice() + ".." + offer.maxPrice()),
						Component.literal("Stock: " + offer.minStock() + ".." + offer.maxStock()));
				registry.add(new ReiDisplay(GensokyoLegacyIds.SHELF_OFFER,
						List.of(stack(item)), List.of(), lines));
			}
		}

		// quest reward: one page per quest, with the sampled loot-table drops
		for (Holder<Quest> holder : CodecRegistry.QUEST.getAll(access).toList()) {
			var id = holder.unwrapKey().orElseThrow().location();
			QuestLoot loot = QuestLootToClient.ClientHandler.get(id);
			if (loot.drops().isEmpty()) continue;
			List<EntryIngredient> out = new ArrayList<>();
			for (LootDrop drop : loot.drops()) out.add(stack(drop.slotStack()));
			List<Component> lines = List.of(
					Component.translatable(holder.value().title()),
					Component.translatable(holder.value().description()),
					Component.literal("Rewards: " + loot.rule().name() + " / " + loot.drops().size()));
			registry.add(new ReiDisplay(GensokyoLegacyIds.QUEST_REWARD,
					List.of(stack(egg(holder.value().character()))), out, lines, holder.value().character()));
		}

		// treasure tower: gem + stone -> ore, one page per derived recipe (synced by TreasureTowerToClient)
		for (var recipe : TreasureTowerClient.get().recipes()) {
			List<EntryIngredient> in = List.of(stack(recipe.gem()));
			List<EntryIngredient> out = List.of(stack(recipe.ore().asItem()));
			List<Component> lines = List.of(Component.literal("Stones: " + recipe.stones().size()
					+ " / tags: " + recipe.tags().size()));
			registry.add(new ReiDisplay(GensokyoLegacyIds.TREASURE_TOWER, in, out, lines));
		}

		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
				"reitest: registered {} displays (was {})", registry.displaySize() - before, before);
	}

}
