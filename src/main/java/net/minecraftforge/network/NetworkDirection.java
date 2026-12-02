package net.minecraftforge.network;

/**
 * Forge's packet direction. Kept because {@code l2serial} and the mod's packet
 * registry are written against it; Fabric has no equivalent enum (direction is
 * implied by which receiver you register), so this is a plain marker.
 */
public enum NetworkDirection {

	PLAY_TO_CLIENT,
	PLAY_TO_SERVER;

	public NetworkDirection reply() {
		return this == PLAY_TO_CLIENT ? PLAY_TO_SERVER : PLAY_TO_CLIENT;
	}

}
