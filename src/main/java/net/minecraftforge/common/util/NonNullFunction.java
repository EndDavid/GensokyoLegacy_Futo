package net.minecraftforge.common.util;

import java.util.function.Function;

/**
 * Forge's null-annotated {@link Function} alias. Kept as its own type because Forge code declares
 * variables of this type and the annotations are part of the API contract.
 */
@FunctionalInterface
public interface NonNullFunction<T, R> extends Function<T, R> {
}
