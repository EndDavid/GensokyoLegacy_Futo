package net.minecraftforge.client.model.data;

/**
 * Key for a piece of {@link ModelData}. Forge's version is an identity token; here it is the same
 * idea, with an optional default so lookups never return null for untouched properties.
 */
public final class ModelProperty<T> {

	private final T defaultValue;

	public ModelProperty() {
		this(null);
	}

	public ModelProperty(T defaultValue) {
		this.defaultValue = defaultValue;
	}

	public T getDefaultValue() {
		return defaultValue;
	}

}
