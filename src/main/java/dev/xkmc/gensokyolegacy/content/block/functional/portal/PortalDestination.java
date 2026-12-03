package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.21's {@code DimensionTransition} plus its post-transition effects, which 1.20.1 splits between
 * {@link PortalInfo} and the teleporter API.
 *
 * <p>On Fabric the Porting Lib {@code ITeleporter} route was not reliable for same-dimension links
 * and for placing the player exactly on the generated platform. Vanilla {@code changeDimension}
 * plus a direct teleport does the same job for both players and other entities, and is used here.
 */
public record PortalDestination(ServerLevel level, Vec3 pos, Vec3 speed, float yRot, float xRot) {

	public static PortalDestination of(ServerLevel level, Entity entity, Vec3 pos) {
		return new PortalDestination(level, pos, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot());
	}

	public PortalInfo info() {
		return new PortalInfo(pos, speed, yRot, xRot);
	}

	public @Nullable Entity teleport(Entity entity) {
		if (entity instanceof ServerPlayer player) {
			player.teleportTo(level, pos.x, pos.y, pos.z, yRot, xRot);
			player.setDeltaMovement(Vec3.ZERO);
			return player;
		}
		if (entity.level() == level) {
			entity.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
			entity.setDeltaMovement(Vec3.ZERO);
			return entity;
		}
		Entity result = entity.changeDimension(level);
		if (result == null) return null;
		result.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
		result.setDeltaMovement(Vec3.ZERO);
		return result;
	}

}
