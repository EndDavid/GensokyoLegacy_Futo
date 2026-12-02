package net.minecraftforge.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;

/**
 * Ids of the vanilla HUD layers, used as anchors when registering an overlay.
 * Values match Forge so {@code registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), ...)} reads the same.
 */
public enum VanillaGuiOverlay {

	CROSSHAIR("crosshair"),
	HOTBAR("hotbar"),
	EXPERIENCE_BAR("experience_bar"),
	PLAYER_HEALTH("player_health"),
	FOOD_LEVEL("food_level"),
	ARMOR_LEVEL("armor_level"),
	AIR_LEVEL("air_level"),
	BOSS_EVENT("boss_event"),
	CHAT("chat"),
	DEBUG("debug"),
	SUBTITLES("subtitles");

	private final ResourceLocation id;

	VanillaGuiOverlay(String path) {
		this.id = new ResourceLocation("minecraft", path);
	}

	public ResourceLocation id() {
		return id;
	}

}
