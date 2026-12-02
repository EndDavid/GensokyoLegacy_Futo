package net.minecraftforge.fml.event.lifecycle;

import java.util.concurrent.Executor;

/**
 * Fired once the mod's own registration work is done, before the game reads the
 * registries. Mirrors Forge's ordering; the work runs inline (see
 * {@link ParallelDispatchEvent}).
 */
public final class FMLCommonSetupEvent extends ParallelDispatchEvent {
	private static final Executor DIRECT = Runnable::run;

	private static Executor executorOf(Runnable work) {
		if (work == null) return DIRECT;
		return new Executor() {
			@Override
			public void execute(Runnable command) {
				work.run();
			}
		};
	}


	public FMLCommonSetupEvent(Runnable executor) {
		super(executorOf(executor));
	}

}
