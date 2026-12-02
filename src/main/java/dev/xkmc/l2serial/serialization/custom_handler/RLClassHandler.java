package dev.xkmc.l2serial.serialization.custom_handler;

import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;
import net.minecraft.core.Registry;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * Registry member serialized by its {@link ResourceLocation} in JSON/NBT and by its
 * numeric registry id on the wire.
 *
 * <p>Ported from Forge's {@code ForgeRegistry}: vanilla {@link Registry} exposes the same
 * {@code getKey / get / byId / getId} surface, so only the supplier's type changed.
 */
public class RLClassHandler<R extends Tag, T> extends ClassHandler<R, T> {

	public RLClassHandler(Class<T> cls, Supplier<Registry<T>> r) {
		super(cls, e -> e == null ? JsonNull.INSTANCE : new JsonPrimitive(r.get().getKey(e).toString()),
				e -> e.isJsonNull() ? null : r.get().get(new ResourceLocation(e.getAsString())),
				p -> {
					int index = p.readInt();
					if (index == -1)
						return null;
					return r.get().byId(index);
				},
				(p, t) -> p.writeInt(t == null ? -1 : r.get().getId(t)),
				s -> s.getAsString().length() == 0 ? null : r.get().get(new ResourceLocation(s.getAsString())),
				t -> t == null ? StringTag.valueOf("") : StringTag.valueOf(r.get().getKey(t).toString()));
	}

}
