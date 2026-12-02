package net.minecraftforge.fml.event;

/**
 * Marker for events fired on the mod loading bus rather than the game bus. Kept so
 * {@code OneTimeEventReceiver.addModListener} can constrain its type parameters.
 */
public interface IModBusEvent {
}
