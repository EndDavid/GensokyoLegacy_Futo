package net.minecraftforge.event.entity.living;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Events around {@code LivingEntity#startUsingItem} / {@code completeUsingItem}.
 * Forge fired these from the patched use-item loop; the bridge posts them there.
 */
public abstract class LivingEntityUseItemEvent extends LivingEvent {

	private final ItemStack item;
	private final InteractionHand hand;
	private int duration;

	protected LivingEntityUseItemEvent(LivingEntity entity, ItemStack item, InteractionHand hand, int duration) {
		super(entity);
		this.item = item;
		this.hand = hand;
		this.duration = duration;
	}

	public ItemStack getItem() {
		return item;
	}

	public InteractionHand getHand() {
		return hand;
	}

	public int getDuration() {
		return duration;
	}

	public void setDuration(int duration) {
		this.duration = duration;
	}

	@Cancelable
	public static class Start extends LivingEntityUseItemEvent {

		public Start(LivingEntity entity, ItemStack item, InteractionHand hand, int duration) {
			super(entity, item, hand, duration);
		}

	}

	public static class Tick extends LivingEntityUseItemEvent {

		public Tick(LivingEntity entity, ItemStack item, InteractionHand hand, int duration) {
			super(entity, item, hand, duration);
		}

	}

	@Cancelable
	public static class Stop extends LivingEntityUseItemEvent {

		public Stop(LivingEntity entity, ItemStack item, InteractionHand hand, int duration) {
			super(entity, item, hand, duration);
		}

	}

	public static class Finish extends LivingEntityUseItemEvent {

		private ItemStack result;

		public Finish(LivingEntity entity, ItemStack item, InteractionHand hand, int duration) {
			super(entity, item, hand, duration);
			this.result = item;
		}

		public ItemStack getResultStack() {
			return result;
		}

		public void setResult(ItemStack result) {
			this.result = result;
		}

	}

}
