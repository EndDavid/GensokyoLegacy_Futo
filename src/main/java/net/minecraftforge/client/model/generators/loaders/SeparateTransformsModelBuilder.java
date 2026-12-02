package net.minecraftforge.client.model.generators.loaders;

import com.google.gson.JsonObject;
import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;
import io.github.fabricators_of_create.porting_lib.models.generators.CustomLoaderBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ModelBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ModelFile;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge's {@code forge:separate_transforms} model loader: one base model for the "held/world"
 * perspectives and a separate model per display context (a flat icon in the GUI, a 3D rig in the
 * head slot, and so on).
 *
 * <p>Porting Lib's model generators have no equivalent loader, so this builder emits the same JSON
 * the Forge one did; the loader itself is understood by Fabric's model loader when the mod registers
 * it, and the committed JSONs already use it.
 */
public class SeparateTransformsModelBuilder<T extends ModelBuilder<T>> extends CustomLoaderBuilder<T> {

	public static final ResourceLocation LOADER_ID = new ResourceLocation("forge", "separate_transforms");

	private ModelFile base;
	private final Map<ItemDisplayContext, ModelFile> perspectives = new LinkedHashMap<>();

	protected SeparateTransformsModelBuilder(T parent, ExistingFileHelper existingFileHelper) {
		super(LOADER_ID, parent, existingFileHelper);
	}

	/** Entry point handed to {@code ModelBuilder#customLoader}. */
	public static <T extends ModelBuilder<T>> SeparateTransformsModelBuilder<T> begin(
			T parent, ExistingFileHelper existingFileHelper) {
		return new SeparateTransformsModelBuilder<>(parent, existingFileHelper);
	}

	public SeparateTransformsModelBuilder<T> base(ModelFile base) {
		this.base = base;
		return this;
	}

	public SeparateTransformsModelBuilder<T> perspective(ItemDisplayContext context, ModelFile model) {
		perspectives.put(context, model);
		return this;
	}

	@Override
	public JsonObject toJson(JsonObject json) {
		json = super.toJson(json);
		if (base != null) json.addProperty("base", base.getLocation().toString());
		JsonObject parts = new JsonObject();
		perspectives.forEach((context, model) -> parts.addProperty(context.getSerializedName(),
				model.getLocation().toString()));
		json.add("perspectives", parts);
		return json;
	}

}
