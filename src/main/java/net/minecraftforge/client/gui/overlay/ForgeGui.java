package net.minecraftforge.client.gui.overlay;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's GUI wrapper handed to {@link IGuiOverlay}s.
 *
 * <p>Vanilla 1.20.1 has no overlay registry: the HUD is a fixed draw list. The port
 * keeps Forge's shape and replays registered overlays through Fabric's
 * {@code HudRenderCallback}; ordering relative to vanilla layers is approximated by
 * {@link #getLayerName()} (the crosshair is drawn last, so "above crosshair" means "after").
 */
public class ForgeGui {

	private final Gui gui;
	private final List<String> layers = new ArrayList<>();

	public ForgeGui(Gui gui) {
		this.gui = gui;
	}

	public Gui getGui() {
		return gui;
	}

	/** Forge's {@code Gui#getGuiTicks}; advanced by the HUD bridge on every client tick. */
	public int getGuiTicks() {
		return TICKS;
	}

	private static int TICKS;

	public static void tick() {
		TICKS++;
	}

	/**
	 * Forge set up the render state for overlays (blend on, depth off). Vanilla draws the HUD with
	 * those states already, so this is a no-op that keeps the call shape.
	 */
	public void setupOverlayRenderState(boolean blend, boolean depthTest) {
	}

	public int getGuiLeft() {
		return 0;
	}

	public int getGuiTop() {
		return 0;
	}

	public int getFontWidth(String text) {
		return gui.getFont().width(text);
	}

	/** Forge's render hook; the HUD bridge draws overlays directly instead. */
	public void render(GuiGraphics graphics, float partialTick) {
	}

	public List<String> getLayerName() {
		return layers;
	}

}
