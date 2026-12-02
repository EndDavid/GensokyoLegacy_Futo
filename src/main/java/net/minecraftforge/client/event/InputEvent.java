package net.minecraftforge.client.event;

import net.minecraft.world.InteractionHand;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Raw input events. Fabric has {@code ClientTickEvents} + key binding callbacks and no generic
 * input event, so the bridge posts these from a mixin on the input handlers.
 */
public class InputEvent extends Event {

	public static class Key extends InputEvent {

		private final int key;
		private final int scancode;
		private final int action;
		private final int modifiers;

		public Key(int key, int scancode, int action, int modifiers) {
			this.key = key;
			this.scancode = scancode;
			this.action = action;
			this.modifiers = modifiers;
		}

		public int getKey() {
			return key;
		}

		public int getScanCode() {
			return scancode;
		}

		public int getAction() {
			return action;
		}

		public int getModifiers() {
			return modifiers;
		}

	}

	public static class MouseButton extends InputEvent {

		private final int button;
		private final int action;
		private final int modifiers;

		public MouseButton(int button, int action, int modifiers) {
			this.button = button;
			this.action = action;
			this.modifiers = modifiers;
		}

		public int getButton() {
			return button;
		}

		public int getAction() {
			return action;
		}

		public int getModifiers() {
			return modifiers;
		}

		public static class Pre extends MouseButton {
			public Pre(int button, int action, int modifiers) {
				super(button, action, modifiers);
			}
		}

	}

	public static class MouseScrollingEvent extends InputEvent {

		private final double scrollDelta;

		public MouseScrollingEvent(double scrollDelta) {
			this.scrollDelta = scrollDelta;
		}

		public double getScrollDelta() {
			return scrollDelta;
		}

	}


	/** Fired when an attack/use key press becomes an interaction; cancelling swallows it. */
	@Cancelable
	public static class InteractionKeyMappingTriggered extends Event {

	private boolean swingHand = true;

	public boolean shouldSwingHand() {
		return swingHand;
	}

	public void setSwingHand(boolean swingHand) {
		this.swingHand = swingHand;
	}


	private final boolean attack;
	private final InteractionHand hand;

	public InteractionKeyMappingTriggered(boolean attack, InteractionHand hand) {
		this.attack = attack;
		this.hand = hand;
	}

	public boolean isAttack() {
		return attack;
	}

	public boolean isUseItem() {
		return !attack;
	}

	public InteractionHand getHand() {
		return hand;
	}

	}

}
