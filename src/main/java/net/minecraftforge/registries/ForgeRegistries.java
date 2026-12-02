package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.particles.ParticleType;

/**
 * Forge's registry constants, mapped onto {@link BuiltInRegistries}.
 *
 * <p>{@link Keys} keeps Forge's shape so datagen and registration code compile unchanged.
 * The two Forge-only registries ({@code biome_modifiers}, {@code global_loot_modifier_serializers})
 * have no vanilla home: they are declared here so code compiles, and are wired to the
 * Porting Lib equivalents when those subsystems are ported (P7).
 */
public final class ForgeRegistries {

	public static final IForgeRegistry<Item> ITEMS = of(BuiltInRegistries.ITEM);
	public static final IForgeRegistry<Block> BLOCKS = of(BuiltInRegistries.BLOCK);
	public static final IForgeRegistry<Fluid> FLUIDS = of(BuiltInRegistries.FLUID);
	public static final IForgeRegistry<Enchantment> ENCHANTMENTS = of(BuiltInRegistries.ENCHANTMENT);
	public static final IForgeRegistry<MobEffect> MOB_EFFECTS = of(BuiltInRegistries.MOB_EFFECT);
	public static final IForgeRegistry<EntityType<?>> ENTITY_TYPES = of(BuiltInRegistries.ENTITY_TYPE);
	public static final IForgeRegistry<Potion> POTIONS = of(BuiltInRegistries.POTION);
	public static final IForgeRegistry<Attribute> ATTRIBUTES = of(BuiltInRegistries.ATTRIBUTE);
	public static final IForgeRegistry<SoundEvent> SOUND_EVENTS = of(BuiltInRegistries.SOUND_EVENT);
	public static final IForgeRegistry<ParticleType<?>> PARTICLE_TYPES = of(BuiltInRegistries.PARTICLE_TYPE);
	public static final IForgeRegistry<MenuType<?>> MENU_TYPES = of(BuiltInRegistries.MENU);
	public static final IForgeRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = of(BuiltInRegistries.BLOCK_ENTITY_TYPE);
	public static final IForgeRegistry<RecipeSerializer<?>> RECIPE_SERIALIZERS = of(BuiltInRegistries.RECIPE_SERIALIZER);
	public static final IForgeRegistry<RecipeType<?>> RECIPE_TYPES = of(BuiltInRegistries.RECIPE_TYPE);

	private ForgeRegistries() {
	}

	private static <T> IForgeRegistry<T> of(Registry<T> registry) {
		return new SimpleForgeRegistry<>(registry);
	}

	/** Forge's {@code ResourceKey} constants for the registries it owns or extends. */
	public static final class Keys {

		public static final ResourceKey<Registry<Item>> ITEMS = Registries.ITEM;
		public static final ResourceKey<Registry<Block>> BLOCKS = Registries.BLOCK;
		public static final ResourceKey<Registry<Fluid>> FLUIDS = Registries.FLUID;

		/** Fluid types are a Porting Lib registry, keyed like every other one. */
		public static final ResourceKey<Registry<io.github.fabricators_of_create.porting_lib.fluids.FluidType>>
				FLUID_TYPES = ResourceKey.createRegistryKey(
						new net.minecraft.resources.ResourceLocation("forge", "fluid_type"));
		public static final ResourceKey<Registry<EntityType<?>>> ENTITY_TYPES = Registries.ENTITY_TYPE;
		public static final ResourceKey<Registry<MobEffect>> MOB_EFFECTS = Registries.MOB_EFFECT;
		public static final ResourceKey<Registry<Enchantment>> ENCHANTMENTS = Registries.ENCHANTMENT;
		public static final ResourceKey<Registry<Potion>> POTIONS = Registries.POTION;
		public static final ResourceKey<Registry<Attribute>> ATTRIBUTES = Registries.ATTRIBUTE;
		public static final ResourceKey<Registry<SoundEvent>> SOUND_EVENTS = Registries.SOUND_EVENT;
		public static final ResourceKey<Registry<ParticleType<?>>> PARTICLE_TYPES = Registries.PARTICLE_TYPE;
		public static final ResourceKey<Registry<MenuType<?>>> MENU_TYPES = Registries.MENU;
		public static final ResourceKey<Registry<BlockEntityType<?>>> BLOCK_ENTITY_TYPES = Registries.BLOCK_ENTITY_TYPE;
		public static final ResourceKey<Registry<RecipeSerializer<?>>> RECIPE_SERIALIZERS = Registries.RECIPE_SERIALIZER;
		public static final ResourceKey<Registry<RecipeType<?>>> RECIPE_TYPES = Registries.RECIPE_TYPE;

		/** Forge-only registries. See the class note: wired up in P7. */
		public static final ResourceKey<Registry<Object>> BIOME_MODIFIERS =
				ResourceKey.createRegistryKey(new ResourceLocation("forge", "biome_modifier"));
		/**
		 * Global loot modifier serializers. Forge had its own registry; the port uses Porting Lib's
		 * (id {@code porting_lib:global_loot_modifier_serializers}), and that is the one its loader
		 * decodes against — registering anywhere else makes every modifier fail to decode.
		 */
		@SuppressWarnings({"unchecked", "rawtypes"})
		public static final ResourceKey<Registry<Object>> GLOBAL_LOOT_MODIFIER_SERIALIZERS =
				(ResourceKey) io.github.fabricators_of_create.porting_lib.loot.PortingLibLoot
						.GLOBAL_LOOT_MODIFIER_SERIALIZERS_KEY;

		private Keys() {
		}

	}

}
