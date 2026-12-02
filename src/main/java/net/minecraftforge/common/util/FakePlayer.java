package net.minecraftforge.common.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * A player-shaped entity used by machines for actions that need one (placing blocks, using items).
 * Never saved, never ticked by the client.
 */
public class FakePlayer extends Player {

	public FakePlayer(ServerLevel level, GameProfile profile) {
		super(level, level.getSharedSpawnPos(), 0.0F, profile);
	}

	public static FakePlayer of(ServerLevel level, String name) {
		return new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
	}

	@Override
	public boolean isSpectator() {
		return false;
	}

	@Override
	public boolean isCreative() {
		return false;
	}

}
