package net.minecraftforge.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What client registration events recorded. Bridges (HUD, key mappings, reload listeners) read
 * these maps instead of Forge's global registry objects.
 */
public final class ClientRegistration {

	public static final Map<ResourceLocation, IGuiOverlay> OVERLAYS = new LinkedHashMap<>();
	public static final Map<KeyMapping, Boolean> KEYS = new LinkedHashMap<>();
	public static final List<PreparableReloadListener> RELOAD_LISTENERS = new ArrayList<>();

	private ClientRegistration() {
	}

}
