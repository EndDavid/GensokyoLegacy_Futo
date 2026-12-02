package dev.xkmc.l2damagetracker.init.data;

import dev.xkmc.l2damagetracker.contents.damage.DamageWrapperTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public abstract class DamageTypeAndTagsGen {

	public record DamageTypeTagGroup(TagKey<DamageType>[] tags) {

		@SafeVarargs
		public static DamageTypeTagGroup of(TagKey<DamageType>... tags) {
			return new DamageTypeTagGroup(tags);
		}

	}

	public class DamageTypeHolder {

		private final ResourceKey<DamageType> key;
		private final DamageType value;
		private final Set<TagKey<DamageType>> tags = new HashSet<>();

		public DamageTypeHolder(ResourceKey<DamageType> key, DamageType value) {
			this.key = key;
			this.value = value;
			holders.add(this);
		}

		@SafeVarargs
		public final DamageTypeHolder add(TagKey<DamageType>... tags) {
			this.tags.addAll(Arrays.asList(tags));
			return this;
		}

		public final DamageTypeHolder add(DamageTypeTagGroup group) {
			add(group.tags());
			return this;
		}

	}

	private final PackOutput output;
	private final CompletableFuture<HolderLookup.Provider> pvd;
	private final ExistingFileHelper helper;
	private final String modid;
	private final List<DamageTypeHolder> holders = new ArrayList<>();

	public DamageTypeAndTagsGen(PackOutput output, CompletableFuture<HolderLookup.Provider> pvd, ExistingFileHelper helper, String modid) {
		this.output = output;
		this.pvd = pvd;
		this.helper = helper;
		this.modid = modid;
	}

	/**
	 * Datagen is not part of this port. Forge wired two providers here; the damage types and their
	 * tags ship as committed JSON under {@code src/main/resources/data}, so there is nothing to
	 * generate. {@code addDamageTypes} / {@code addDamageTypeTags} are kept because they document
	 * the shape of that JSON and are the single place to change if datagen returns.
	 */
	public void generate(boolean gen, DataGenerator generator) {
	}

	protected void addDamageTypes(BootstapContext<DamageType> ctx) {
		for (var e : holders) {
			ctx.register(e.key, e.value);
		}
	}

	protected void addDamageTypeTags(DamageWrapperTagProvider pvd, HolderLookup.Provider lookup) {
		for (var e : holders) {
			for (var t : e.tags) {
				pvd.tag(t).add(e.key);
			}
		}
	}

	/**
	 * Forge modelled datapack registries with {@code DatapackBuiltinEntriesProvider}, which vanilla
	 * 1.20.1 does not have. Datagen is not part of this port, so the generator is gone; the damage
	 * types themselves ship as JSON in {@code src/main/resources/data}.
	 */
	private class DamageTypeGen {

	}




}
