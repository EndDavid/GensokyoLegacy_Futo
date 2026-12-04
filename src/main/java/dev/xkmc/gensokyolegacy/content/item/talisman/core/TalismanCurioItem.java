package dev.xkmc.gensokyolegacy.content.item.talisman.core;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public abstract class TalismanCurioItem extends Item implements dev.emi.trinkets.api.Trinket {

	public TalismanCurioItem(Properties p) {
		super(p);
	}

	/**
	 * Every talisman stack this entity carries: the Curios charm slots plus whatever it keeps outside
	 * Curios ({@link TalismanHolder}) — one list to an effect, so every hook ignores the slot.
	 */
	public static List<ItemStack> equippedTalismans(LivingEntity entity) {
		List<ItemStack> ans = new ArrayList<>();
		// Dolls keep talismans outside any accessory slot; players wear them in Trinkets.
		if (entity instanceof TalismanHolder holder) ans.addAll(holder.talismanStacks());
		for (ItemStack stack : dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets.equipped(entity)) {
			if (stack.getItem() instanceof TalismanCurioItem) ans.add(stack);
		}
		return ans;
	}

	/**
	 * Every talisman context currently armed on this entity, cooldowns already filtered out. One
	 * place to build them, so the tick and the two damage hooks cannot drift apart.
	 */
	public static List<TalismanContext> activeTalismans(LivingEntity entity) {
		List<TalismanContext> ans = new ArrayList<>();
		for (ItemStack curio : equippedTalismans(entity)) {
			if (!(curio.getItem() instanceof TalismanCurioItem cont)) continue;
			for (var ctx : cont.getActiveTalismans(entity, curio)) {
				if (!ctx.isOnCooldown()) ans.add(ctx);
			}
		}
		return ans;
	}

	public static void iterate(LivingEntity entity, Consumer<TalismanContext> cons) {
		for (var ctx : activeTalismans(entity)) cons.accept(ctx);
	}

	public static boolean testAny(LivingEntity entity, Predicate<TalismanContext> cons) {
		for (var ctx : activeTalismans(entity)) {
			if (cons.test(ctx)) return true;
		}
		return false;
	}

	/**
	 * Announce that a damage hook just spent a use, so a {@link TalismanHolder} can refresh what mirrors
	 * its talismans — the hooks cannot know whether they spent anything, and syncing costs nothing.
	 */
	public static void syncSpentTalismans(LivingEntity entity) {
		if (entity instanceof TalismanHolder holder) holder.onTalismansSpent();
	}

	public abstract List<TalismanContext> getActiveTalismans(LivingEntity entity, ItemStack stack);

	/** Ticks one carried talisman. Curios drove this from its slot tick; the holder path calls it. */
	public void tickCarried(LivingEntity le, ItemStack curio) {
		for (TalismanContext ctx : getActiveTalismans(le, curio)) {
			if (!ctx.isOnCooldown()) {
				ctx.paper().tickTalisman(ctx);
			}
		}
	}

	/**
	 * The tick path for a {@link TalismanHolder}, which Curios does not drive. Deliberately narrow —
	 * only the talismans outside {@link #equippedTalismans} — Curios already runs {@link #curioTick}.
	 */
	public static void tickExtraTalismans(LivingEntity entity) {
		if (!(entity instanceof TalismanHolder holder)) return;
		for (ItemStack curio : holder.talismanStacks()) {
			if (!(curio.getItem() instanceof TalismanCurioItem cont)) continue;
			for (var ctx : cont.getActiveTalismans(entity, curio)) {
				if (!ctx.isOnCooldown()) {
					ctx.paper().tickTalisman(ctx);
				}
			}
		}
	}


	// --- Trinkets: worn on a ring slot; the tick path is the one the holder path already uses.
	@Override
	public boolean canEquip(ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
							net.minecraft.world.entity.LivingEntity entity) {
		return dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets.RING
				.equals(slot.inventory().getSlotType().getName());
	}

	@Override
	public void tick(ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
					 net.minecraft.world.entity.LivingEntity entity) {
		tickCarried(entity, stack);
	}


}
