package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/** "This recipe only exists when mod X is loaded." */
public final class ModLoadedCondition implements ICondition {

	public static final ResourceLocation ID = new ResourceLocation("forge", "mod_loaded");

	private final String modid;

	public ModLoadedCondition(String modid) {
		this.modid = modid;
	}

	public String getModId() {
		return modid;
	}

	@Override
	public ResourceLocation getID() {
		return ID;
	}

	@Override
	public IConditionSerializer<?> getSerializer() {
		return Serializer.INSTANCE;
	}

	@Override
	public boolean test(IContext context) {
		return FabricLoader.getInstance().isModLoaded(modid);
	}

	@Override
	public JsonObject toJson() {
		JsonObject json = ICondition.super.toJson();
		json.addProperty("modid", modid);
		return json;
	}

	public static final class Serializer implements IConditionSerializer<ModLoadedCondition> {

		public static final Serializer INSTANCE = new Serializer();

		@Override
		public void write(JsonObject json, ModLoadedCondition value) {
			json.addProperty("modid", value.modid);
		}

		@Override
		public ModLoadedCondition read(JsonObject json) {
			return new ModLoadedCondition(GsonHelper.getAsString(json, "modid"));
		}

		@Override
		public ResourceLocation getID() {
			return ID;
		}

	}

}
