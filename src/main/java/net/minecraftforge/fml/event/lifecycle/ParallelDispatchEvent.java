package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Base for Forge's parallel dispatch events: work handed to {@link #enqueueWork(Runnable)}
 * runs once the dispatch phase finishes.
 *
 * <p>Forge ran these on a work queue off-thread. Fabric's mod initializers already run
 * before the registries are frozen and before the server/client is up, so the work is
 * executed inline — same ordering guarantee, no executor.
 */
public abstract class ParallelDispatchEvent extends Event implements IModBusEvent {

	private final Executor executor;

	protected ParallelDispatchEvent(Executor executor) {
		this.executor = executor;
	}

	public CompletableFuture<Void> enqueueWork(Runnable work) {
		work.run();
		return CompletableFuture.completedFuture(null);
	}

	public <T> CompletableFuture<T> enqueueWork(java.util.function.Supplier<T> work) {
		return CompletableFuture.completedFuture(work.get());
	}

	public Executor getExecutor() {
		return executor;
	}

}
