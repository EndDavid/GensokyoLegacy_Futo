package net.minecraftforge.client.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/** Fired while the field-of-view modifier is computed (sprinting, aiming, flying). */
public class ComputeFovModifierEvent extends Event {

	private final Player player;
	private float fovModifier;

	public ComputeFovModifierEvent(Player player, float fovModifier) {
		this.player = player;
		this.fovModifier = fovModifier;
	}

	public Player getPlayer() {
		return player;
	}

	public float getFovModifier() {
		return fovModifier;
	}

	public void setNewFovModifier(float fovModifier) {
		this.fovModifier = fovModifier;
	}

}
