package dev.xkmc.gensokyolegacy.content.rpg.dialog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.datafixers.util.Either;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record Dialog(
		String text,
		List<DialogOption<?>> options,
		List<String> animations
) {

	public static final Codec<Dialog> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("text").forGetter(Dialog::text),
			CodecRegistry.OPTION.codec().listOf().fieldOf("options").forGetter(Dialog::options),
			Codec.STRING.listOf().optionalFieldOf("animations", List.of()).forGetter(Dialog::animations)
	).apply(i, Dialog::new));

	/**
	 * A dialog written where it is used, or named by a registry key: inline dialogs are written as
	 * objects, registry references as ids.
	 *
	 * <p>Deliberately not {@code RegistryFileCodec}: that codec needs the dialog registry to exist at
	 * decode time, and dialog JSON is self-referential (options point at other dialogs), so the
	 * synced datapack registry could not be decoded in the vanilla login packet. See
	 * {@link LazyDialogHolder} — ids decode without a registry and resolve on first use.
	 */
	public static final Codec<Holder<Dialog>> HOLDER = Codec.either(CODEC, ResourceLocation.CODEC)
			.xmap(either -> either.map(LazyDialogHolder::of, LazyDialogHolder::of),
					holder -> holder.unwrapKey()
							.<Either<Dialog, ResourceLocation>>map(key -> Either.right(key.location()))
							.orElseGet(() -> Either.left(holder.value())));

}
