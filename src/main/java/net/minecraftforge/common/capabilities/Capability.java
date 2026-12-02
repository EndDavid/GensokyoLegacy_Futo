package net.minecraftforge.common.capabilities;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.LazyOptional;

import java.util.Objects;

/**
 * A typed slot on an object. Forge used an ASM-generated singleton per {@link CapabilityToken};
 * here a capability is a named key, and {@link CapabilityManager} guarantees one instance per
 * name so identity comparison ({@code cap == HOLDER.capability}) keeps working.
 */
public final class Capability<T> {

	private final ResourceLocation name;

	Capability(ResourceLocation name) {
		this.name = name;
	}

	public ResourceLocation getName() {
		return name;
	}

	@Override
	public String toString() {
		return "Capability[" + name + "]";
	}

	@Override
	public boolean equals(Object obj) {
		return this == obj || (obj instanceof Capability<?> other && name.equals(other.name));
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(name);
	}

	/** Forge's helper: return the handler when this capability matches, otherwise empty. */
	@SuppressWarnings("unchecked")
	public <X> LazyOptional<X> orEmpty(Capability<X> capability, LazyOptional<X> handler) {
		return (Object) this == capability ? handler : LazyOptional.empty();
	}
}
