package dev.xkmc.gensokyolegacy.content.rpg.dialog;

import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.util.RpgRegistryAccess;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.mojang.datafixers.util.Either;

/**
 * A {@link Holder} for a dialog reference that decodes from a plain id without needing a registry at
 * decode time, and only resolves against the running registry when its value is actually used.
 *
 * <p>This exists because of a Fabric 1.20.1 limitation: registering the {@code gensokyolegacy:dialog}
 * datapack registry as <em>synced</em> made the vanilla login packet fail to decode on the client
 * ({@code RegistryFileCodec}: "Registry does not exist: gensokyolegacy:dialog"). Dialog JSON is
 * self-referential — a dialog's options can point at another dialog — so the vanilla network codec
 * tries to resolve a registry while it is still being built. Forge's sync path tolerated that; the
 * Fabric/vanilla one does not.
 *
 * <p>Decoding as an id keeps the synced registries working: the client receives dialog/quest/trade
 * data again (which {@code DialogScreen#renderQuestInfo} and the quest overlay need), and the id is
 * resolved lazily on first use, when the owning side's registry access is available.
 */
public final class LazyDialogHolder implements Holder<Dialog> {

	private final @Nullable Dialog inline;
	private final @Nullable ResourceLocation id;
	private @Nullable Holder<Dialog> resolved;
	private @Nullable Holder<Dialog> inlineHolder;

	public LazyDialogHolder(@Nullable Dialog inline, @Nullable ResourceLocation id) {
		this.inline = inline;
		this.id = id;
		if (inline == null && id == null)
			throw new IllegalArgumentException("dialog holder needs either an inline dialog or an id");
	}

	public static LazyDialogHolder of(Dialog dialog) {
		return new LazyDialogHolder(dialog, null);
	}

	public static LazyDialogHolder of(ResourceLocation id) {
		return new LazyDialogHolder(null, id);
	}

	/** Resolves the registry-backed side; inline dialogs never touch a registry. */
	private Holder<Dialog> delegate() {
		if (id == null) {
			if (inlineHolder == null) inlineHolder = Holder.direct(inline);
			return inlineHolder;
		}
		Holder<Dialog> holder = resolved;
		if (holder != null) return holder;
		var access = RpgRegistryAccess.get();
		Registry<Dialog> registry = access == null ? null
				: access.registry(CodecRegistry.Keys.DIALOG).orElse(null);
		if (registry == null)
			throw new IllegalStateException("Dialog registry is not available yet, cannot resolve " + id);
		holder = registry.getHolderOrThrow(ResourceKey.create(CodecRegistry.Keys.DIALOG, id));
		resolved = holder;
		return holder;
	}

	@Override
	public Dialog value() {
		return delegate().value();
	}

	@Override
	public boolean isBound() {
		return inline != null || resolved != null && resolved.isBound();
	}

	@Override
	public boolean is(ResourceLocation location) {
		return id != null ? id.equals(location) : delegate().is(location);
	}

	@Override
	public boolean is(ResourceKey<Dialog> key) {
		return id != null ? id.equals(key.location()) : delegate().is(key);
	}

	@Override
	public boolean is(Predicate<ResourceKey<Dialog>> predicate) {
		return delegate().is(predicate);
	}

	@Override
	public boolean is(TagKey<Dialog> tag) {
		return delegate().is(tag);
	}

	@Override
	public Stream<TagKey<Dialog>> tags() {
		return delegate().tags();
	}

	@Override
	public Either<ResourceKey<Dialog>, Dialog> unwrap() {
		if (id != null) return Either.left(ResourceKey.create(CodecRegistry.Keys.DIALOG, id));
		return Either.right(inline);
	}

	@Override
	public Optional<ResourceKey<Dialog>> unwrapKey() {
		return id == null ? Optional.empty()
				: Optional.of(ResourceKey.create(CodecRegistry.Keys.DIALOG, id));
	}

	@Override
	public Kind kind() {
		return id == null ? Kind.DIRECT : Kind.REFERENCE;
	}

	@Override
	public boolean canSerializeIn(HolderOwner<Dialog> owner) {
		return true;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (!(obj instanceof LazyDialogHolder other)) return false;
		return Objects.equals(inline, other.inline) && Objects.equals(id, other.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(inline, id);
	}

	@Override
	public String toString() {
		return id != null ? "LazyDialogHolder[" + id + "]" : "LazyDialogHolder[inline]";
	}

}
