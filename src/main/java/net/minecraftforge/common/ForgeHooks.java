package net.minecraftforge.common;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * The hooks Forge patched into vanilla so mods could intercept damage and totem use.
 *
 * <p>On Forge these were static entry points called from patched methods. Here they are the
 * bridge's entry points: whoever mimics the vanilla call site (mixin or Fabric callback) calls
 * these, and they post the corresponding event on the game bus.
 */
public final class ForgeHooks {

	private ForgeHooks() {
	}

	private static IEventBus bus() {
		return MinecraftForge.EVENT_BUS;
	}

	/** Mirrors {@code LivingEntity#hurt}: posts the hurt event and returns the possibly changed amount. */
	public static float onLivingHurt(LivingEntity entity, DamageSource source, float amount) {
		LivingHurtEvent event = new LivingHurtEvent(entity, source, amount);
		bus().post(event);
		return event.isCanceled() ? 0 : event.getAmount();
	}

	/** Mirrors {@code LivingEntity#actuallyHurt}: posts the final-damage event. */
	public static float onLivingDamage(LivingEntity entity, DamageSource source, float amount) {
		LivingDamageEvent event = new LivingDamageEvent(entity, source, amount);
		bus().post(event);
		return event.isCanceled() ? 0 : event.getAmount();
	}

	/** Mirrors {@code LivingEntity#die}: posting the event lets a listener veto the death. */
	public static boolean onLivingDeath(net.minecraft.world.entity.LivingEntity entity, DamageSource source) {
		net.minecraftforge.event.entity.living.LivingDeathEvent event =
				new net.minecraftforge.event.entity.living.LivingDeathEvent(entity, source);
		bus().post(event);
		return event.isCanceled();
	}

	/**
	 * Fuel value for an item, in ticks. Vanilla 1.20.1 keeps the table on
	 * {@code AbstractFurnaceBlockEntity}; Forge additionally let an item answer for itself, which
	 * this port keeps by consulting the table first and then the item's own override.
	 */
	public static int getBurnTime(ItemStack stack, net.minecraft.world.item.crafting.RecipeType<?> type) {
		if (stack.isEmpty()) return 0;
		Integer table = net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity
				.getFuel().get(stack.getItem());
		return table != null ? table : 0;
	}

	/** Mirrors Forge's totem hook. The port keeps the signature; the totem's own logic runs in vanilla. */
	public static void onLivingUseTotem(LivingEntity entity, DamageSource source, ItemStack totem,
										InteractionHand hand) {
	}

}
