package net.minecraftforge.common.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.stream.Stream;

/**
 * An ingredient that also matches the stack's NBT. Forge's version is data-driven; this one keeps
 * the exact stack it was built from and compares components on top of the item.
 */
public class NBTIngredient extends AbstractIngredient {

	private final ItemStack stack;

	protected NBTIngredient(ItemStack stack) {
		super(Stream.of(new Ingredient.ItemValue(stack)));
		this.stack = stack;
	}

	public static NBTIngredient of(ItemStack stack) {
		return new NBTIngredient(stack);
	}

	@Override
	public boolean test(ItemStack candidate) {
		return !candidate.isEmpty() && ItemStack.isSameItemSameTags(candidate, stack);
	}

	@Override
	public boolean isSimple() {
		return false;
	}

	@Override
	public IIngredientSerializer<? extends Ingredient> getSerializer() {
		return SERIALIZER;
	}

	private static final IIngredientSerializer<NBTIngredient> SERIALIZER = new IIngredientSerializer<>() {

		@Override
		public NBTIngredient parse(net.minecraft.network.FriendlyByteBuf buffer) {
			return new NBTIngredient(buffer.readItem());
		}

		@Override
		public NBTIngredient parse(com.google.gson.JsonObject json) {
			try {
				return new NBTIngredient(ItemStack.of(
						net.minecraft.nbt.TagParser.parseTag(json.get("stack").getAsString())));
			} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
				throw new com.google.gson.JsonSyntaxException("Invalid stack NBT", e);
			}
		}

		@Override
		public void write(net.minecraft.network.FriendlyByteBuf buffer, NBTIngredient ingredient) {
			buffer.writeItem(ingredient.stack);
		}

	};

}
