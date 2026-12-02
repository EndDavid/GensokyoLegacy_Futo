package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.UUID;

/**
 * Posts the Forge events that Fabric has no callback for, on the common side.
 *
 * <p>Every method here is called from a mixin; nothing is registered, so the class stays loadable
 * on a dedicated server and no init/bridge wiring is needed. The mixin is only the observation
 * point — the event construction lives here so the injection stays one line.
 *
 * <p>Each method reproduces the vanilla/Forge site it replaces:
 * <ul>
 * <li>{@code LivingEntity#startUsingItem} / {@code #updateUsingItem} → the two use-item events,</li>
 * <li>{@code LivingEntity#jumpFromGround} → {@code LivingJumpEvent},</li>
 * <li>{@code LivingEntity#tick} → {@code LivingTickEvent} and the floating-gravity attribute,</li>
 * <li>{@code ServerLevel#addEntity} → {@code EntityJoinLevelEvent},</li>
 * <li>{@code ServerPlayerGameMode#destroyBlock} → {@code BlockEvent.BreakEvent},</li>
 * <li>{@code BlockItem#place} → {@code BlockEvent.EntityPlaceEvent},</li>
 * <li>{@code Entity#changeDimension} → {@code EntityTravelToDimensionEvent}.</li>
 * </ul>
 */
public final class CommonEventBridges {

	/** Dev counters for the 1.0.8.3 event bridges. */
	public static int firedFall, firedKnockback, firedVisibility, firedFuel, firedTags, firedServerStopped, firedExpire, expireChecks;

	/**
	 * Forge's {@code ENTITY_GRAVITY} base value. The attribute is Porting Lib's (see
	 * {@link ForgeMod#ENTITY_GRAVITY}); its {@code travel} patch substitutes it for vanilla's
	 * hardcoded 0.08, so an ADDITION modifier is enough to change an entity's gravity.
	 */
	private static final double BASE_GRAVITY = 0.08;

	/** Fixed id: the floating modifier is one slot that is updated or removed, never accumulated. */
	private static final UUID FLOATING_GRAVITY_ID = UUID.fromString("2b7e1c4a-6d3f-4a58-9c0b-7e8d5f1a2b3c");

	private CommonEventBridges() {
	}

	/**
	 * {@code LivingEntityUseItemEvent.Start}. Forge fired it from the patched
	 * {@code startUsingItem}; the vanilla guard is mirrored here so the event only fires when vanilla
	 * would actually start using the item.
	 *
	 * <p>Known limitation: a listener changing {@code getDuration()} cannot change the charge time
	 * this way (vanilla reads {@code ItemStack#getUseDuration} directly); no current listener does.
	 */
	public static boolean postUseItemStart(LivingEntity entity, InteractionHand hand) {
		ItemStack stack = entity.getItemInHand(hand);
		if (stack.isEmpty() || entity.isUsingItem()) return false;
		LivingEntityUseItemEvent.Start event =
				new LivingEntityUseItemEvent.Start(entity, stack, hand, stack.getUseDuration());
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/**
	 * {@code LivingEntityUseItemEvent.Tick}. Returns the remaining duration after listeners ran, or
	 * {@code -1} when the event was cancelled (Forge stopped using the item then).
	 *
	 * <p>The mod's FOODIE handler lowers the duration by one, which with vanilla's own
	 * {@code --useItemRemaining} makes the item tick twice per tick.
	 */
	public static int postUseItemTick(LivingEntity entity, ItemStack stack, InteractionHand hand, int remaining) {
		LivingEntityUseItemEvent.Tick event =
				new LivingEntityUseItemEvent.Tick(entity, stack, hand, remaining);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled() ? -1 : event.getDuration();
	}

	/**
	 * {@code LivingEvent.LivingJumpEvent}. Posted after vanilla has written the jump impulse, because
	 * the mod's stun handler cancels a jump by zeroing the delta movement it reads back from the
	 * event's entity.
	 */
	public static void postJump(LivingEntity entity) {
		MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(entity));
	}

	/** {@code LivingEvent.LivingTickEvent}. Forge fired it at the head of {@code LivingEntity#tick}. */
	public static void postLivingTick(LivingEntity entity) {
		MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingTickEvent(entity));
	}

	/**
	 * Keeps the floating effect's effective gravity on the entity's {@code ENTITY_GRAVITY} attribute.
	 *
	 * <p>{@link MixinHookHandlers#getGravity} already answers "vanilla 0.08 or the floating value";
	 * the difference is written as one transient ADDITION modifier, so Porting Lib's
	 * {@code travel} patch reads it exactly where Forge's {@code getGravity} hook used to intervene.
	 * The modifier is removed when the effect is gone, the entity is on the ground or sneaking, so
	 * it never outlives its effect and never stacks.
	 */
	public static void updateFloatingGravity(LivingEntity entity) {
		AttributeInstance instance = entity.getAttribute(ForgeMod.ENTITY_GRAVITY.value());
		if (instance == null) return;
		AttributeModifier current = instance.getModifier(FLOATING_GRAVITY_ID);
		if (entity.getEffect(GLEffects.FLOATING.get()) == null) {
			if (current != null) instance.removeModifier(FLOATING_GRAVITY_ID);
			return;
		}
		// getGravity returns the vanilla value (power 0) when grounded or sneaking.
		double amount = MixinHookHandlers.getGravity(entity, BASE_GRAVITY) - BASE_GRAVITY;
		if (Math.abs(amount) < 1.0E-7) {
			if (current != null) instance.removeModifier(FLOATING_GRAVITY_ID);
			return;
		}
		if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-7) return;
		if (current != null) instance.removeModifier(FLOATING_GRAVITY_ID);
		instance.addTransientModifier(new AttributeModifier(FLOATING_GRAVITY_ID,
				"gensokyolegacy:floating_gravity", amount, AttributeModifier.Operation.ADDITION));
	}

	/**
	 * {@code EntityJoinLevelEvent}. Forge fired it from {@code ServerLevel#addEntity}, which is the
	 * one funnel every server-side add goes through ({@code addFreshEntity}, {@code addWithUUID},
	 * {@code addDuringTeleport}, passenger adds).
	 *
	 * <p>Known limitation: {@code loadedFromDisk} is always {@code false} — the chunk-restore path
	 * is not wrapped, and no current listener needs it (dolls are never persisted; arrows always
	 * spawn fresh). Client-side joins are not posted either; the listeners are server-only.
	 */
	public static boolean postEntityJoin(Entity entity, Level level) {
		EntityJoinLevelEvent event = new EntityJoinLevelEvent(entity, level, false);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/**
	 * {@code EntityTravelToDimensionEvent}. Posted where Forge posted it, before a non-player entity
	 * is recreated in the target level; cancelling blocks the travel. Players go through their own
	 * {@code ServerPlayer#changeDimension} override, which Forge also left outside this event.
	 */
	public static boolean postTravelToDimension(Entity entity, ResourceKey<Level> dimension) {
		EntityTravelToDimensionEvent event = new EntityTravelToDimensionEvent(entity, dimension);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/**
	 * {@code BlockEvent.BreakEvent}. Forge fired it from the patched
	 * {@code ServerPlayerGameMode#destroyBlock}, i.e. on completion of a player break; the stun
	 * handler cancels it so the block is never removed on the server.
	 *
	 * <p>Known limitation: {@code getExpToDrop}/{@code setExpToDrop} are not fed back into vanilla's
	 * drop maths; no current listener changes them.
	 */
	public static boolean postBreak(Level level, BlockPos pos, BlockState state, Player player) {
		BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player, 0);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/**
	 * {@code BlockEvent.EntityPlaceEvent}. Posted before {@code BlockItem#place} runs, so a
	 * cancelled event prevents the placement itself.
	 *
	 * <p>Known limitation: the event carries the clicked position and the state that is replaced
	 * (pre-placement), not the placement state Forge reported after placement; the only listener
	 * (stun) reads the entity, so this is only a field-fidelity gap. Placement by non-player
	 * contexts (dispensers) is not posted — Forge had no entity there either.
	 */
	public static boolean postPlace(Level level, BlockPos pos, BlockState state, Player player) {
		BlockEvent.EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(state, level, pos, player);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}
	/** {@code LivingFallEvent}: fired when a living entity is about to take fall damage. */
	public static boolean postFall(LivingEntity entity, float distance) {
		LivingFallEvent event = new LivingFallEvent(entity, distance);
		MinecraftForge.EVENT_BUS.post(event);
		firedFall++;
		return event.isCanceled();
	}

	/** {@code LivingKnockBackEvent}: fired before knockback is applied. */
	public static boolean postKnockback(LivingEntity entity, double strength, double ratioX, double ratioZ) {
		LivingKnockBackEvent event = new LivingKnockBackEvent(entity, ratioX, ratioZ, strength);
		MinecraftForge.EVENT_BUS.post(event);
		firedKnockback++;
		return event.isCanceled();
	}

	/** {@code LivingVisibilityEvent}: returns the multiplier listeners applied to visibility. */
	public static double postVisibility(LivingEntity entity, Entity lookingEntity, double visibility) {
		LivingEvent.LivingVisibilityEvent event = new LivingEvent.LivingVisibilityEvent(
				entity, lookingEntity instanceof LivingEntity le ? le : null, visibility);
		MinecraftForge.EVENT_BUS.post(event);
		firedVisibility++;
		return event.getVisibilityModifier();
	}

	/** {@code FurnaceFuelBurnTimeEvent}: returns the burn time after listeners. */
	public static int postFuel(ItemStack stack, int burnTime) {
		FurnaceFuelBurnTimeEvent event = new FurnaceFuelBurnTimeEvent(stack, burnTime);
		MinecraftForge.EVENT_BUS.post(event);
		firedFuel++;
		return event.getBurnTime();
	}

	/** {@code TagsUpdatedEvent} for the server data load / reload. */
	public static void postTagsUpdated(net.minecraft.core.RegistryAccess access) {
		MinecraftForge.EVENT_BUS.post(new TagsUpdatedEvent(access, false));
		firedTags++;
	}

	/** {@code ServerStoppedEvent}, fired once the server has stopped. */
	public static void postServerStopped(net.minecraft.server.MinecraftServer server) {
		MinecraftForge.EVENT_BUS.post(new ServerStoppedEvent(server));
		firedServerStopped++;
	}

}
