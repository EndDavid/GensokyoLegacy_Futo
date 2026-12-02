package dev.xkmc.gensokyolegacy.event;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Posts Forge's {@code PlayerInteractEvent} family from Fabric's interaction callbacks.
 *
 * <p>The whole stun lock, the anchor's left-click throw and the dolls' click handling hang on these
 * events. Nothing fired them, so those features were inert while the click itself still worked.
 *
 * <p>{@link PlayerInteractEvent.LeftClickEmpty} has no Fabric callback and is posted by the client
 * entrypoint on the attack-key rising edge with no target.
 */
public final class InteractBridge {

	/** Dev counters, read by the -Dgl.p0test harness. */
	public static int rightBlock, rightItem, leftBlock, entityInteract, leftEmpty;

	private InteractBridge() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			// Forge's IForgeItem#onItemUseFirst hook; Fabric has no counterpart, so the one item
			// that needs it is called here before any block interaction.
			var stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof dev.xkmc.gensokyolegacy.content.item.tool.NitoriWrenchItem wrench) {
				var first = wrench.onItemUseFirst(stack, new UseOnContext(player, hand, hit));
				if (first != InteractionResult.PASS) return first;
			}
			var event = new PlayerInteractEvent.RightClickBlock(player, hand, hit.getBlockPos(),
					hit.getDirection(), hit.getLocation());
			rightBlock++;
			MinecraftForge.EVENT_BUS.post(event);
			return map(event, event.getUseBlock());
		});

		UseItemCallback.EVENT.register((player, level, hand) -> {
			var event = new PlayerInteractEvent.RightClickItem(player, hand);
			rightItem++;
			MinecraftForge.EVENT_BUS.post(event);
			// this callback reports a holder, so the stack travels with the result
			return new net.minecraft.world.InteractionResultHolder<>(
					map(event, event.getUseItem()), player.getItemInHand(hand));
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			Vec3 local = hit == null ? entity.position()
					: hit.getLocation().subtract(entity.position());
			entityInteract++;
			var specific = new PlayerInteractEvent.EntityInteractSpecific(player, hand, entity, local);
			MinecraftForge.EVENT_BUS.post(specific);
			if (specific.isCanceled()) return specific.getCancellationResult();
			var plain = new PlayerInteractEvent.EntityInteract(player, hand, entity);
			MinecraftForge.EVENT_BUS.post(plain);
			return map(plain, plain.getUseItem());
		});

		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			leftBlock++;
			var event = new PlayerInteractEvent.LeftClickBlock(player, pos, direction,
					level.getBlockState(pos));
			MinecraftForge.EVENT_BUS.post(event);
			if (!event.isCanceled()) return InteractionResult.PASS;
			var result = event.getCancellationResult();
			// FAIL is what actually stops the break; PASS would let vanilla continue.
			return result == InteractionResult.PASS ? InteractionResult.FAIL : result;
		});
	}

	private static InteractionResult map(PlayerInteractEvent event, PlayerInteractEvent.Result result) {
		if (event.isCanceled()) return event.getCancellationResult();
		return switch (result) {
			case DENY -> InteractionResult.FAIL;
			case SUCCESS -> InteractionResult.SUCCESS;
			// DEFAULT and PASS both mean "let vanilla decide"
			default -> InteractionResult.PASS;
		};
	}

}
