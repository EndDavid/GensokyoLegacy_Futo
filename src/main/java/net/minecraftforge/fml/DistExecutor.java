package net.minecraftforge.fml;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.function.Supplier;

/**
 * Forge's side-guarded code execution.
 *
 * <p>The {@code Supplier<Supplier<Runnable>>} shape exists so the inner lambda's class is
 * only touched on the matching side — that matters on Forge because client-only classes
 * are absent on a server. Fabric ships both sides in one jar, so the guard is simply the
 * environment check; the nesting is kept for source compatibility.
 */
public final class DistExecutor {

	private DistExecutor() {
	}

	public static void runWhenOn(Dist dist, Supplier<Supplier<Runnable>> toRun) {
		if (FMLEnvironment.dist == dist) toRun.get().get().run();
	}

	public static void safeRunWhenOn(Dist dist, Supplier<Supplier<Runnable>> toRun) {
		runWhenOn(dist, toRun);
	}

	public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
		if (FMLEnvironment.dist == dist) toRun.get().run();
	}

	/** Forge's "run on each side, returning that side's value" form. */
	public static <T> T unsafeRunForDist(Supplier<Supplier<T>> client, Supplier<Supplier<T>> server) {
		return (FMLEnvironment.dist == Dist.CLIENT ? client : server).get().get();
	}

	public static <T> T callWhenOn(Dist dist, Supplier<Supplier<T>> toCall) {
		return FMLEnvironment.dist == dist ? toCall.get().get() : null;
	}

	public static <T> T safeCallWhenOn(Dist dist, Supplier<Supplier<T>> toCall) {
		return callWhenOn(dist, toCall);
	}

}
