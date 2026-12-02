package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;

import javax.annotation.Nullable;

/** Fired when a mob's death would drop experience; the amount and the killer are exposed. */
@Cancelable
public class LivingExperienceDropEvent extends LivingEvent {

	@Nullable
	private final Player attackingPlayer;
	private final int originalExperiencePoints;
	private int droppedExperiencePoints;

	public LivingExperienceDropEvent(LivingEntity entity, @Nullable Player attackingPlayer,
									 int originalExperiencePoints, int droppedExperiencePoints) {
		super(entity);
		this.attackingPlayer = attackingPlayer;
		this.originalExperiencePoints = originalExperiencePoints;
		this.droppedExperiencePoints = droppedExperiencePoints;
	}

	@Nullable
	public Player getAttackingPlayer() {
		return attackingPlayer;
	}

	public int getOriginalExperiencePoints() {
		return originalExperiencePoints;
	}

	public int getDroppedExperience() {
		return droppedExperiencePoints;
	}

	public void setDroppedExperience(int droppedExperiencePoints) {
		this.droppedExperiencePoints = droppedExperiencePoints;
	}

}
