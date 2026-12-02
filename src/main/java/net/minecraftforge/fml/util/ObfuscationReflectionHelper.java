package net.minecraftforge.fml.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Forge's reflection helper exists because production members are SRG-named. Fabric runs on
 * intermediary/named classes where the member keeps its source name, so the "obfuscated"
 * name and the real name are the same — the helper is a plain reflective lookup.
 */
public final class ObfuscationReflectionHelper {

	private ObfuscationReflectionHelper() {
	}

	public static Field findField(Class<?> clazz, String name) {
		try {
			Field field = clazz.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Cannot find field " + name + " on " + clazz.getName(), e);
		}
	}

	public static Method findMethod(Class<?> clazz, String name, Class<?>... parameterTypes) {
		try {
			Method method = clazz.getDeclaredMethod(name, parameterTypes);
			method.setAccessible(true);
			return method;
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Cannot find method " + name + " on " + clazz.getName(), e);
		}
	}

	@SuppressWarnings("unchecked")
	public static <T, E> T getPrivateValue(Class<? super E> clazz, E instance, String name) {
		try {
			return (T) findField(clazz, name).get(instance);
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}

	public static <T, E> void setPrivateValue(Class<? super T> clazz, T instance, String name, E value) {
		try {
			findField(clazz, name).set(instance, value);
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}

}
