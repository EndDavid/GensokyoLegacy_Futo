package net.minecraftforge.client.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Fired during client setup so mods can add HUD layers. Anchors name a vanilla layer
 * ({@link net.minecraftforge.client.gui.overlay.VanillaGuiOverlay}); the port replays the
 * recorded overlays after vanilla drawing, since 1.20.1 has no overlay ordering API.
 */
public class RegisterGuiOverlaysEvent extends Event implements IModBusEvent {

	public void registerAbove(ResourceLocation anchor, String id, IGuiOverlay overlay) {
		ClientRegistration.OVERLAYS.put(new ResourceLocation(anchor.getNamespace(), anchor.getPath() + "/" + id), overlay);
	}

	public void registerBelow(ResourceLocation anchor, String id, IGuiOverlay overlay) {
		registerAbove(anchor, id, overlay);
	}

	public void registerAboveAll(String id, IGuiOverlay overlay) {
		ClientRegistration.OVERLAYS.put(new ResourceLocation("minecraft", "above_all/" + id), overlay);
	}

}
