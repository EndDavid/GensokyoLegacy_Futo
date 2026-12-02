package net.minecraftforge.fml.event.lifecycle;

import java.util.concurrent.Executor;

/**
 * Client-side counterpart of {@link FMLCommonSetupEvent}: renderers, colours, key mappings.
 */
public final class FMLClientSetupEvent extends ParallelDispatchEvent {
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


	public FMLClientSetupEvent(Runnable executor) {
		super(executorOf(executor));
	}

}
