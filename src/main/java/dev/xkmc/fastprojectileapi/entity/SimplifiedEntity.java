package dev.xkmc.fastprojectileapi.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import io.github.fabricators_of_create.porting_lib.util.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class SimplifiedEntity extends Entity {

	public SimplifiedEntity(EntityType<?> pEntityType, Level pLevel) {
		super(pEntityType, pLevel);
	}

	public void tick() {
		baseTick();
	}

	@Override
	public void baseTick() {
		this.walkDistO = this.walkDist;
		this.xRotO = this.getXRot();
		this.yRotO = this.getYRot();
		this.checkBelowWorld();
		this.firstTick = false;
	}

	protected boolean updateInWaterStateAndDoFluidPushing() {
		return false;
	}

	protected void doWaterSplashEffect() {
	}

	@Override
	public boolean canSpawnSprintParticle() {
		return false;
	}

	@Override
	protected void tryCheckInsideBlocks() {
	}

	@Override
	protected void checkInsideBlocks() {
	}

	@Override
	public void setSecondsOnFire(int pSeconds) {
	}

	@Override
	public int getRemainingFireTicks() {
		return 0;
	}

	@Override
	public void setRemainingFireTicks(int pRemainingFireTicks) {
	}

	@Override
	public boolean ignoreExplosion() {
		return true;
	}

	@Override
	public void clearFire() {
	}

	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE;
	}

	public final Packet<ClientGamePacketListener> getAddEntityPacket() {
		// Delegating to the superclass matters: Porting Lib mixes into Entity#getAddEntityPacket to
		// append IEntityAdditionalSpawnData, so building the packet here would drop the bullet's
		// mover/lifetime and leave the client copy dead on its first tick.
		return super.getAddEntityPacket();
	}

	public boolean mayInteract(Level pLevel, BlockPos pPos) {
		return false;
	}

	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		return LazyOptional.empty();
	}

	private int typeId = -1;

	public int getTypeId() {
		if (typeId < 0) {
			typeId = BuiltInRegistries.ENTITY_TYPE.getId(getType());
		}
		return typeId;
	}

	@Override
	public boolean isInvulnerableTo(DamageSource pSource) {
		return isRemoved();
	}

}
