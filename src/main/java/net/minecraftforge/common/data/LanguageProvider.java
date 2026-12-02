package net.minecraftforge.common.data;

import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Forge's language-file generator base. Datagen never runs in this port, so the class
 * only accumulates entries (upstream subclasses call {@code add} from their constructors,
 * which does run at class-init time) and produces no files.
 */
public abstract class LanguageProvider implements DataProvider {

	private final Map<String, String> data = new LinkedHashMap<>();
	protected final PackOutput output;
	private final String modid;
	private final String locale;

	protected LanguageProvider(PackOutput output, String modid, String locale) {
		this.output = output;
		this.modid = modid;
		this.locale = locale;
	}

	protected void add(String key, String value) {
		data.put(key, value);
	}

	protected void addBlock(Block key, String name) {
		add(key.getDescriptionId(), name);
	}

	protected void addItem(Item key, String name) {
		add(key.getDescriptionId(), name);
	}

	protected void addEntityType(EntityType<?> key, String name) {
		add(key.getDescriptionId(), name);
	}

	// Forge also accepted suppliers, so a data generator could pass a built entry directly.
	protected void addBlock(java.util.function.Supplier<? extends Block> key, String name) {
		addBlock(key.get(), name);
	}

	protected void addItem(java.util.function.Supplier<? extends Item> key, String name) {
		addItem(key.get(), name);
	}

	protected void addEntityType(java.util.function.Supplier<? extends EntityType<?>> key, String name) {
		addEntityType(key.get(), name);
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		// No-op: generated lang files are committed under assets/<modid>/lang/.
		return CompletableFuture.completedFuture(null);
	}

	@Override
	public String getName() {
		return "Languages: " + locale + " (" + modid + ")";
	}

	public Map<String, String> getData() {
		return data;
	}

	protected Path getPath() {
		return output.getOutputFolder().resolve("assets/" + modid + "/lang/" + locale + ".json");
	}

	protected JsonObject toJson() {
		JsonObject json = new JsonObject();
		data.forEach(json::addProperty);
		return json;
	}

}
