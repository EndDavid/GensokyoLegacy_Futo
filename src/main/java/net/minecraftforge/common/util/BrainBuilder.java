package net.minecraftforge.common.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import dev.xkmc.gensokyolegacy.mixin.BrainAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Forge's mutable view over a {@link Brain}, used to rebuild a brain while keeping its schedule,
 * activity requirements and behaviour map.
 *
 * <p>The state is copied into this object instead of aliasing the brain: vanilla keeps those
 * collections final and private, so a rebuild has to assemble new ones and hand them back.
 * {@link BrainAccessor} is the mixin that lets this class read them and write them back.
 */
public class BrainBuilder<E extends LivingEntity> {

	protected final Collection<MemoryModuleType<?>> memoryTypes = new LinkedHashSet<>();
	protected final Collection<SensorType<? extends Sensor<? super E>>> sensorTypes = new LinkedHashSet<>();
	protected final Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority =
			new LinkedHashMap<>();
	protected final Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> activityRequirements =
			new LinkedHashMap<>();
	protected final Map<Activity, Set<MemoryModuleType<?>>> activityMemoriesToEraseWhenStopped =
			new LinkedHashMap<>();
	protected final Set<Activity> coreActivities = new LinkedHashSet<>();
	protected final Set<Activity> activeActivities = new LinkedHashSet<>();
	protected Schedule schedule;
	protected Activity defaultActivity;

	public BrainBuilder(Brain<E> brain) {
		copyFrom(brain);
	}

	/** Seeds every field from a live brain. */
	protected final void copyFrom(Brain<E> brain) {
		BrainAccessor<E> access = access(brain);
		memoryTypes.addAll(access.brainMemories().keySet());
		sensorTypes.addAll(access.brainSensors().keySet());
		availableBehaviorsByPriority.putAll(access.brainAvailableBehaviors());
		schedule = access.brainSchedule();
		activityRequirements.putAll(access.brainActivityRequirements());
		activityMemoriesToEraseWhenStopped.putAll(access.brainActivityMemoriesToEraseWhenStopped());
		coreActivities.addAll(access.brainCoreActivities());
		activeActivities.addAll(access.brainActiveActivities());
		defaultActivity = access.brainDefaultActivity();
	}

	public static <E extends LivingEntity> BrainBuilder<E> of(Brain<E> brain) {
		return new BrainBuilder<>(brain);
	}

	@SuppressWarnings("unchecked")
	private static <E extends LivingEntity> BrainAccessor<E> access(Brain<E> brain) {
		return (BrainAccessor<E>) brain;
	}

	public Collection<MemoryModuleType<?>> getMemoryTypes() {
		return memoryTypes;
	}

	public Collection<SensorType<? extends Sensor<? super E>>> getSensorTypes() {
		return sensorTypes;
	}

	public Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> getAvailableBehaviorsByPriority() {
		return availableBehaviorsByPriority;
	}

	public Schedule getSchedule() {
		return schedule;
	}

	public void setSchedule(Schedule schedule) {
		this.schedule = schedule;
	}

	public Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> getActivityRequirements() {
		return activityRequirements;
	}

	public Map<Activity, Set<MemoryModuleType<?>>> getActivityMemoriesToEraseWhenStopped() {
		return activityMemoriesToEraseWhenStopped;
	}

	public Set<Activity> getCoreActivities() {
		return coreActivities;
	}

	public Set<Activity> getActiveActivites() {
		return activeActivities;
	}

	public void setActiveActivites(Collection<Activity> activities) {
		activeActivities.clear();
		activeActivities.addAll(activities);
	}

	public void setCoreActivities(Collection<Activity> activities) {
		coreActivities.clear();
		coreActivities.addAll(activities);
	}

	public Activity getDefaultActivity() {
		return defaultActivity;
	}

	public void setDefaultActivity(Activity activity) {
		this.defaultActivity = activity;
	}

	/** Writes this state into a freshly created brain. Vanilla's collections are final, not frozen. */
	public void applyTo(Brain<E> brain) {
		BrainAccessor<E> access = access(brain);
		access.setBrainSchedule(schedule);
		access.brainActivityRequirements().putAll(activityRequirements);
		access.brainActivityMemoriesToEraseWhenStopped().putAll(activityMemoriesToEraseWhenStopped);
		access.brainCoreActivities().addAll(coreActivities);
		access.brainActiveActivities().addAll(activeActivities);
		access.setBrainDefaultActivity(defaultActivity);
		access.brainAvailableBehaviors().putAll(availableBehaviorsByPriority);
	}

	/** Rebuilds the brain; subclasses override to produce their own type. */
	public Brain<E> makeBrain(Dynamic<?> dynamic) {
		@SuppressWarnings("unchecked")
		Brain<E> brain = (Brain<E>) Brain.provider(memoryTypes, sensorTypes).makeBrain(dynamic);
		applyTo(brain);
		return brain;
	}

}
