package net.minecraftforge.client.gui.overlay;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * A HUD element drawn on top of the vanilla layers. Forge's {@code ForgeGui} is handed in so
 * overlays can query the GUI scale; the port passes the vanilla {@link net.minecraft.client.gui.Gui}
 * wrapper created by the HUD bridge.
 */
public interface IGuiOverlay {

	void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight);

	/** Convenience for overlays that only need a stable id. */
	default ResourceLocation id() {
		return null;
	}

}
