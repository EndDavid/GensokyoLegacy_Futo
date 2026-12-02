package dev.xkmc.gensokyolegacy.client.dev;

import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.util.LavaSwimHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Locale;

/**
 * Dev harness for the lava-swim behaviour port (task B / {@code H-lava-swim}).
 *
 * <p>Run with {@code -Dgl.lavaswim=none|affinity|fireres} (plus the usual quickplay world). It
 * builds a deep lava pool around the player, drops the player in, applies the group effect and
 * records 100 ticks containing the four phases the behaviour spec asks about:
 *
 * <pre>
 * tick  20  server: pool + teleport + creative (no lava damage in any group)
 * tick  24  server: group effect (none = nothing, affinity = LAVA_AFFINITY, fireres = FIRE_RESISTANCE)
 * tick  30  recording starts (y0)
 * tonic 30..49 static (no input)             20 ticks
 * tick  50..69 jump held                      20 ticks
 * tick  70..84 sneak held                     15 ticks
 * tick  85..129 forward + sprint held         45 ticks
 * tick 130  single summary log line, recording ends
 * tick 110  screenshot (taken while swimming, lava overlay/vision)
 * tick 145  client.stop()
 * </pre>
 *
 * <p>Everything interesting ends up in one {@code lavaswim:} log line: y/min/max, per-phase y
 * deltas, {@code isSwimming}/{@code isVisuallySwimming} tick counts, pose and the phase-wise average
 * vertical velocity, so different groups can be diffed without guessing. The class is only wired by
 * the client entrypoint ({@code LavaSwimHarness.register()}), it does nothing unless the property is
 * set, and it never runs on a dedicated server.
 */
public final class LavaSwimHarness {

	private static final Logger LOG = LogManager.getLogger("gensokyolegacy");
	private static final String PROP = "gl.lavaswim";

	private static final int T_SETUP = 20;
	private static final int T_EFFECT = 24;
	private static final int T_KEYS_CLEAR = 28;
	private static final int T_START = 30;
	private static final int T_JUMP = 50;
	private static final int T_SNEAK = 70;
	private static final int T_SWIM = 85;
	private static final int T_SHOT = 110;
	private static final int T_END = T_START + Samples.COUNT; // 130
	private static final int T_STOP = 145;

	private LavaSwimHarness() {
	}

	/**
	 * Client entrypoint hook: one line for {@code GLClientFabric.onInitializeClient}.
	 * Does nothing unless {@code -Dgl.lavaswim=none|affinity|fireres} is present.
	 */
	public static void register() {
		String group = System.getProperty(PROP);
		if (group == null || group.isBlank()) return;
		if (!group.equals("none") && !group.equals("affinity") && !group.equals("fireres")) {
			LOG.warn("lavaswim: unknown group '{}' (expected none|affinity|fireres), harness disabled", group);
			return;
		}
		new Runner(group).register();
	}

	private static final class Samples {
		static final int COUNT = 100;
		/** Phase boundaries, as sample indices (see the class javadoc). */
		static final int STATIC = 0, JUMP = 20, SNEAK = 40, SWIM = 55;

		final double[] y = new double[COUNT];
		final double[] dy = new double[COUNT];
		final boolean[] swimming = new boolean[COUNT];
		final boolean[] visuallySwimming = new boolean[COUNT];
		final boolean[] inLava = new boolean[COUNT];
		int n = 0;

		void add(double y, double dy, boolean swimming, boolean visuallySwimming, boolean inLava) {
			if (n >= COUNT) return;
			this.y[n] = y;
			this.dy[n] = dy;
			this.swimming[n] = swimming;
			this.visuallySwimming[n] = visuallySwimming;
			this.inLava[n] = inLava;
			n++;
		}
	}

	private static final class Runner {
		private final String group;
		private final Samples samples = new Samples();
		/** Ticks since the player first existed (world fully entered); drives the schedule. */
		private int ticks = 0;
		private int playerTicks = 0;
		private boolean failed = false;

		Runner(String group) {
			this.group = group;
		}

		void register() {
			ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
			LOG.info("lavaswim: harness armed, group={}", group);
		}

		private void onTick(Minecraft client) {
			if (failed) return;
			// Only start counting once the world is actually in game: while the quickplay world is
			// loading END_CLIENT_TICK already fires with no player, and counting those ticks would
			// push every scheduled tick out of reach.
			if (client.player == null || client.level == null) return;
			playerTicks++;
			client.options.pauseOnLostFocus = false;
			MinecraftServer server = client.getSingleplayerServer();
			if (server == null) {
				if (playerTicks > 40) fail("no singleplayer server (the harness needs -Pquickplay)");
				return;
			}
			ticks++;
			if (ticks < T_SETUP) return;

			switch (ticks) {
				case T_SETUP -> server.execute(() -> setup(server));
				case T_EFFECT -> server.execute(() -> applyEffect(server));
				case T_KEYS_CLEAR -> keys(client, false, false, false, false);
				case T_JUMP -> keys(client, true, false, false, false);
				case T_SNEAK -> keys(client, false, true, false, false);
				case T_SWIM -> keys(client, false, false, true, true);
				case T_SHOT -> shot(client);
				case T_END -> {
					keys(client, false, false, false, false);
					report(client);
				}
				case T_STOP -> {
					keys(client, false, false, false, false);
					client.stop();
				}
				default -> {
				}
			}

			if (ticks >= T_START && ticks < T_END && samples.n < Samples.COUNT) {
				samples.add(client.player.getY(), client.player.getDeltaMovement().y,
						client.player.isSwimming(), client.player.isVisuallySwimming(),
						client.player.isInLava());
			}
			if (ticks >= T_STOP) failed = true; // stop() is asynchronous; do not keep logging
		}

		private void fail(String why) {
			if (failed) return;
			failed = true;
			LOG.error("lavaswim: harness aborted: {}", why);
			Minecraft.getInstance().stop();
		}

		// ---- server side ----

		private void setup(MinecraftServer server) {
			if (server.getPlayerList().getPlayers().isEmpty()) return;
			ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
			ServerLevel level = sp.serverLevel();
			BlockPos base = sp.blockPosition();
			// 13x13 basin: stone floor at baseY-2, lava baseY-1 .. baseY+5 (7 deep), air above,
			// stone wall around the border so the forward-swimming phase cannot leave the pool.
			for (int dx = -6; dx <= 6; dx++) {
				for (int dz = -6; dz <= 6; dz++) {
					boolean wall = Math.abs(dx) == 6 || Math.abs(dz) == 6;
					level.setBlockAndUpdate(base.offset(dx, -2, dz), Blocks.STONE.defaultBlockState());
					for (int dy = -1; dy <= 5; dy++) {
						level.setBlockAndUpdate(base.offset(dx, dy, dz),
								wall ? Blocks.STONE.defaultBlockState() : Blocks.LAVA.defaultBlockState());
					}
					for (int dy = 6; dy <= 8; dy++) {
						level.setBlockAndUpdate(base.offset(dx, dy, dz),
								wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
				}
			}
			sp.setGameMode(GameType.CREATIVE);
			sp.getAbilities().flying = false;
			sp.onUpdateAbilities();
			sp.removeAllEffects();
			sp.setHealth(sp.getMaxHealth());
			sp.setRemainingFireTicks(0);
			sp.setDeltaMovement(Vec3.ZERO);
			sp.setYRot(0.0F);
			sp.setXRot(0.0F);
			sp.teleportTo(level, base.getX() + 0.5, base.getY() + 2.5, base.getZ() + 0.5, 0.0F, 0.0F);
			LOG.info("lavaswim: player placed at {} in a lava basin (group={})", sp.blockPosition(), group);
		}

		private void applyEffect(MinecraftServer server) {
			if (server.getPlayerList().getPlayers().isEmpty()) return;
			ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
			sp.removeAllEffects();
			switch (group) {
				case "affinity" -> sp.addEffect(new MobEffectInstance(
						GLEffects.LAVA_AFFINITY.get(), 20 * 60, 0, false, false, true));
				case "fireres" -> sp.addEffect(new MobEffectInstance(
						MobEffects.FIRE_RESISTANCE, 20 * 60, 0, false, false, true));
				default -> {
				}
			}
			LOG.info("lavaswim: effect applied for group={}", group);
		}

		// ---- client side ----

		/** Drives the vanilla key mappings; KeyboardInput#tick copies them into LocalPlayer#input. */
		private void keys(Minecraft client, boolean jump, boolean shift, boolean forward, boolean sprint) {
			client.options.keyJump.setDown(jump);
			client.options.keyShift.setDown(shift);
			client.options.keyUp.setDown(forward);
			client.options.keySprint.setDown(sprint);
		}

		private void shot(Minecraft client) {
			Screenshot.grab(client.gameDirectory, client.getMainRenderTarget(), c ->
					LOG.info("lavaswim: screenshot captured for group={}", group));
		}

		private void report(Minecraft client) {
			Samples s = samples;
			if (s.n < Samples.COUNT) {
				LOG.warn("lavaswim: only {} of {} ticks recorded", s.n, Samples.COUNT);
			}
			StringBuilder ys = new StringBuilder();
			for (int i = 0; i < s.n; i++) {
				if (i > 0) ys.append(',');
				ys.append(fmt("%.2f", s.y[i]));
			}
			double y0 = s.y[0], yEnd = s.y[Math.max(0, s.n - 1)];
			double yMin = Double.MAX_VALUE, yMax = -Double.MAX_VALUE;
			for (int i = 0; i < s.n; i++) {
				yMin = Math.min(yMin, s.y[i]);
				yMax = Math.max(yMax, s.y[i]);
			}
			int swimTicks = count(s.swimming, 0, s.n);
			int visTicks = count(s.visuallySwimming, 0, s.n);
			int lavaTicks = count(s.inLava, 0, s.n);
			int firstSwim = first(s.swimming, 0, s.n);

			LOG.info("lavaswim: group={} recorded={} phaseLen=20/20/15/45 inLava={}"
							+ " y0={} yEnd={} yMin={} yMax={}"
							+ " static(yEnd-y0={}, dyAvg={})"
							+ " jump(yEnd-y0={}, dyAvg={})"
							+ " sneak(yEnd-y0={}, dyAvg={})"
							+ " swim(yEnd-y0={}, dyAvg={})"
							+ " isSwimming={} isVisuallySwimming={} firstSwimTick={} pose={} hasAffinity={} hasFireRes={} helperSwims={}"
							+ " y=[{}]",
					group, s.n, lavaTicks,
					fmt("%.3f", y0), fmt("%.3f", yEnd), fmt("%.3f", yMin), fmt("%.3f", yMax),
					fmt("%.3f", s.y[19] - s.y[0]), fmt("%.4f", avg(s.dy, 0, 20)),
					fmt("%.3f", s.y[39] - s.y[20]), fmt("%.4f", avg(s.dy, 20, 40)),
					fmt("%.3f", s.y[54] - s.y[40]), fmt("%.4f", avg(s.dy, 40, 55)),
					fmt("%.3f", s.y[99] - s.y[55]), fmt("%.4f", avg(s.dy, 55, 100)),
					swimTicks, visTicks, firstSwim,
					client.player == null ? "?" : client.player.getPose().name(),
					client.player != null && client.player.hasEffect(GLEffects.LAVA_AFFINITY.get()),
					client.player != null && client.player.hasEffect(MobEffects.FIRE_RESISTANCE),
					client.player != null && LavaSwimHelper.swimsInLava(client.player),
					ys);
		}

		private static String fmt(String pattern, double v) {
			return String.format(Locale.ROOT, pattern, v);
		}

		private static double avg(double[] arr, int from, int to) {
			to = Math.min(to, arr.length);
			if (to <= from) return 0;
			double sum = 0;
			for (int i = from; i < to; i++) sum += arr[i];
			return sum / (to - from);
		}

		private static int count(boolean[] arr, int from, int to) {
			int c = 0;
			for (int i = from; i < Math.min(to, arr.length); i++) if (arr[i]) c++;
			return c;
		}

		private static int first(boolean[] arr, int from, int to) {
			for (int i = from; i < Math.min(to, arr.length); i++) if (arr[i]) return i;
			return -1;
		}
	}

}
