package net.minecraftforge.client.event;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Fired when a block overlay (fire, water, portal) would be drawn over the screen. */
@Cancelable
public class RenderBlockScreenEffectEvent extends Event {

	public enum OverlayType {
		FIRE,
		BLOCK,
		WATER
	}

	private final OverlayType overlayType;
	private final BlockState blockState;

	public RenderBlockScreenEffectEvent(OverlayType overlayType, BlockState blockState) {
		this.overlayType = overlayType;
		this.blockState = blockState;
	}

	/** The player the overlay is drawn for (Forge exposed it on the event). */
	public net.minecraft.world.entity.player.Player getPlayer() {
		return net.minecraft.client.Minecraft.getInstance().player;
	}

	public OverlayType getOverlayType() {
		return overlayType;
	}

	public BlockState getBlockState() {
		return blockState;
	}

}
