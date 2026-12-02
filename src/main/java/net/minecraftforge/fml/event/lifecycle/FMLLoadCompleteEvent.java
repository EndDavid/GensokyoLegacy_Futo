package net.minecraftforge.fml.event.lifecycle;

import java.util.concurrent.Executor;

/**
 * Fired after everything else finished loading; used for late cross-mod wiring.
 */
public final class FMLLoadCompleteEvent extends ParallelDispatchEvent {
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


	public FMLLoadCompleteEvent(Runnable executor) {
		super(executorOf(executor));
	}

}
