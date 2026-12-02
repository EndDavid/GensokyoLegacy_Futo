package net.minecraftforge.common.util;

import java.util.function.Supplier;

/**
 * A supplier that computes once. Forge kept this in {@code common.util}; Porting Lib has an
 * equivalent in its own package, but Forge code refers to this one.
 */
public final class Lazy<T> implements Supplier<T> {

	private final Supplier<T> factory;
	private T value;

	private Lazy(Supplier<T> factory) {
		this.factory = factory;
	}

	public static <T> Lazy<T> of(Supplier<T> factory) {
		return new Lazy<>(factory);
	}

	@Override
	public T get() {
		if (value == null) value = factory.get();
		return value;
	}

}
