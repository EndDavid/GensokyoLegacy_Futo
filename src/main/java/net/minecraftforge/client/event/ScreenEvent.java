package net.minecraftforge.client.event;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.eventbus.api.Event;

/**
 * Screen lifecycle events. Fabric exposes {@code ScreenEvents.AFTER_INIT} / mouse callbacks;
 * the bridge posts these so UI code written for Forge keeps working. Only the members the mod
 * uses are present.
 */
public class ScreenEvent extends Event {

	protected final Screen screen;

	public ScreenEvent(Screen screen) {
		this.screen = screen;
	}

	public Screen getScreen() {
		return screen;
	}

	public static class Init extends ScreenEvent {

		public Init(Screen screen) {
			super(screen);
		}

		public static class Post extends Init {

			private final java.util.function.Consumer<net.minecraft.client.gui.components.events.GuiEventListener> adder;

			public Post(Screen screen,
						java.util.function.Consumer<net.minecraft.client.gui.components.events.GuiEventListener> adder) {
				super(screen);
				this.adder = adder;
			}

			/** Forge's hook for adding a widget created after the screen initialised. */
			public void addListener(net.minecraft.client.gui.components.events.GuiEventListener listener) {
				adder.accept(listener);
			}

		}

	}

	public static class MouseButtonPressed extends ScreenEvent {

		private final double mouseX;
		private final double mouseY;
		private final int button;

		public MouseButtonPressed(Screen screen, double mouseX, double mouseY, int button) {
			super(screen);
			this.mouseX = mouseX;
			this.mouseY = mouseY;
			this.button = button;
		}

		public double getMouseX() {
			return mouseX;
		}

		public double getMouseY() {
			return mouseY;
		}

		public int getButton() {
			return button;
		}

		/** Fired before the screen handles the click; cancelling keeps the screen from seeing it. */
		public static class Pre extends MouseButtonPressed {
			public Pre(Screen screen, double mouseX, double mouseY, int button) {
				super(screen, mouseX, mouseY, button);
			}
		}

	}


	public static class MouseButtonReleased extends ScreenEvent {

		private final double mouseX;
		private final double mouseY;
		private final int button;

		public MouseButtonReleased(Screen screen, double mouseX, double mouseY, int button) {
			super(screen);
			this.mouseX = mouseX;
			this.mouseY = mouseY;
			this.button = button;
		}

		public double getMouseX() {
			return mouseX;
		}

		public double getMouseY() {
			return mouseY;
		}

		public int getButton() {
			return button;
		}

	}

	public static class MouseScrolled extends ScreenEvent {

		private final double mouseX;
		private final double mouseY;
		private final double scrollDelta;

		public MouseScrolled(Screen screen, double mouseX, double mouseY, double scrollDelta) {
			super(screen);
			this.mouseX = mouseX;
			this.mouseY = mouseY;
			this.scrollDelta = scrollDelta;
		}

		public double getMouseX() {
			return mouseX;
		}

		public double getMouseY() {
			return mouseY;
		}

		public double getScrollDelta() {
			return scrollDelta;
		}

	}

	/** Fired after the screen's background is drawn, before widgets. */
	public static class BackgroundRendered extends ScreenEvent {

		private final net.minecraft.client.gui.GuiGraphics graphics;

		public BackgroundRendered(net.minecraft.client.gui.screens.Screen screen,
								  net.minecraft.client.gui.GuiGraphics graphics) {
			super(screen);
			this.graphics = graphics;
		}

		public net.minecraft.client.gui.GuiGraphics getGuiGraphics() {
			return graphics;
		}

	}

}
