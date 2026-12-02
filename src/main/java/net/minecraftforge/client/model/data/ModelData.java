package net.minecraftforge.client.model.data;

import java.util.Collections;
import java.util.Map;

/**
 * Forge's immutable per-block model data bag. Vanilla 1.20.1 has no equivalent, so this is a
 * plain immutable map; model loaders that request data get {@link #EMPTY} until the renderer
 * bridge is wired.
 */
public final class ModelData {

	public static final ModelData EMPTY = new ModelData(Collections.emptyMap());

	private final Map<ModelProperty<?>, Object> properties;

	private ModelData(Map<ModelProperty<?>, Object> properties) {
		this.properties = properties;
	}

	@SuppressWarnings("unchecked")
	public <T> T get(ModelProperty<T> property) {
		return (T) properties.get(property);
	}

	public boolean has(ModelProperty<?> property) {
		return properties.containsKey(property);
	}

	public static class Builder {

		private final Map<ModelProperty<?>, Object> properties = new java.util.LinkedHashMap<>();

		public <T> Builder with(ModelProperty<T> property, T value) {
			properties.put(property, value);
			return this;
		}

		public ModelData build() {
			return new ModelData(Map.copyOf(properties));
		}

	}

}
