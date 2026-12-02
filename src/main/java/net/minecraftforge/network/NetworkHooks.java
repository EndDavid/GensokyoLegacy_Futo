package net.minecraftforge.network;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/**
 * Forge's network helpers. The ones the mod uses are re-exports of Porting Lib's (see the imports
 * in call sites); this class keeps the ones Forge added that Fabric models differently.
 */
public final class NetworkHooks {

	private NetworkHooks() {
	}

	/**
	 * Forge asked a modded entity for the extra data its spawn packet carries. Fabric sends that
	 * payload through {@code IEntityAdditionalSpawnData} at write time instead, so there is no
	 * separate packet to build here; {@code null} means "vanilla spawn packet".
	 */
	@Nullable
	public static Packet<ClientGamePacketListener> getEntitySpawningPacket(Entity entity) {
		// Forge returned a packet carrying the entity's extra spawn data; on Fabric the base packet
		// is enough and returning null would leave the entity invisible to clients.
		return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(entity);
	}

}
