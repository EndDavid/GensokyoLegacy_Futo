package net.minecraftforge.common.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge's "value that may not exist yet" wrapper: capabilities are resolved lazily and the
 * holder can be invalidated (chunk unload, entity death).
 *
 * <p>1.20 code uses both the old surface ({@code isPresent}/{@code orElse}) and the newer
 * {@code resolve()} returning an {@link Optional}.
 */
public final class LazyOptional<T> {

	private final Supplier<T> supplier;
	private T value;
	private boolean resolved;
	private boolean invalidated;
	private final List<Consumer<T>> listeners = new ArrayList<>();

	private LazyOptional(Supplier<T> supplier) {
		this.supplier = supplier;
	}

	public static <T> LazyOptional<T> of(Supplier<T> supplier) {
		return new LazyOptional<>(supplier);
	}

	public static <T> LazyOptional<T> of(T value) {
		LazyOptional<T> ret = new LazyOptional<>(() -> value);
		ret.resolved = true;
		ret.value = value;
		return ret;
	}

	@SuppressWarnings("unchecked")
	public static <T> LazyOptional<T> empty() {
		return (LazyOptional<T>) EMPTY;
	}

	private static final LazyOptional<?> EMPTY = new LazyOptional<>(() -> null);

	@SuppressWarnings("unchecked")
	public <X> LazyOptional<X> cast() {
		return (LazyOptional<X>) this;
	}

	public T orElse(T other) {
		T value = resolve().orElse(null);
		return value == null ? other : value;
	}

	public T orElseGet(Supplier<? extends T> other) {
		T value = resolve().orElse(null);
		return value == null ? other.get() : value;
	}

	public boolean isPresent() {
		return resolve().isPresent();
	}

	public void ifPresent(Consumer<? super T> consumer) {
		resolve().ifPresent(consumer);
	}

	public Optional<T> resolve() {
		if (invalidated) return Optional.empty();
		T present = getValue();
		return Optional.ofNullable(present);
	}

	private T getValue() {
		if (!resolved) {
			value = supplier.get();
			resolved = true;
			if (value != null) {
				for (Consumer<T> listener : listeners) listener.accept(value);
				listeners.clear();
			}
		}
		return value;
	}

	public <U> LazyOptional<U> map(Function<? super T, ? extends U> mapper) {
		return of(() -> {
			T value = getValue();
			return value == null ? null : mapper.apply(value);
		});
	}

	public <U> LazyOptional<U> flatMap(Function<? super T, LazyOptional<U>> mapper) {
		return of(() -> {
			T value = getValue();
			return value == null ? null : mapper.apply(value).orElse(null);
		});
	}

	public void addListener(Consumer<T> listener) {
		if (resolved && value != null) {
			listener.accept(value);
		} else if (!invalidated) {
			listeners.add(listener);
		}
	}

	public void invalidate() {
		invalidated = true;
		value = null;
		listeners.clear();
	}

}
