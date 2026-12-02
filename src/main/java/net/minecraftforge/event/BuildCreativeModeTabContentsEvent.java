package net.minecraftforge.event;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Fired when a creative tab's contents are built, so mods can insert entries.
 * Fabric rebuilds tabs through its own item-group API; the bridge replays recorded insertions.
 */
public class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent {

	private final CreativeModeTab tab;

	public BuildCreativeModeTabContentsEvent(CreativeModeTab tab) {
		this.tab = tab;
	}

	public CreativeModeTab getTab() {
		return tab;
	}

	/** Forge exposed the tab's registry key; the mod dispatches modifiers by key. */
	public net.minecraft.resources.ResourceKey<CreativeModeTab> getTabKey() {
		return net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
				.getResourceKey(tab).orElseThrow();
	}

	/** Visibility flags of the tab being built (vanilla keeps them private). */
	public java.util.Set<CreativeModeTab.TabVisibility> getFlags() {
		return java.util.EnumSet.of(CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
	}

	/** Forge let mods rebuild a tab only for players who may see it. */
	public boolean hasPermissions() {
		return true;
	}

	/** Stacks recorded per tab; the creative-tab bridge drains this. */
	public static final java.util.Map<CreativeModeTab, java.util.List<ItemStack>> INSERTIONS =
			new java.util.LinkedHashMap<>();

	/** Adds a stack to the tab. */
	public void accept(ItemStack stack, CreativeModeTab.TabVisibility visibility) {
		INSERTIONS.computeIfAbsent(tab, t -> new java.util.ArrayList<>()).add(stack);
	}

	public void accept(ItemStack stack) {
		accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
	}

	/**
	 * Replays the recorded insertions into Fabric's item groups.
	 *
	 * <p>Forge fired this event while building a tab's contents. Fabric builds tabs through
	 * {@code ItemGroupEvents}, so the bridge runs the listeners once per registered tab, then hands
	 * the collected stacks to a modify-entries listener for that tab. Called from mod init, after
	 * items exist and before the groups are first built.
	 */
	public static void bridgeToFabric(net.minecraftforge.eventbus.api.IEventBus modBus) {
		var registry = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB;
		for (var entry : registry.entrySet()) {
			var key = entry.getKey();
			var tab = entry.getValue();
			var event = new BuildCreativeModeTabContentsEvent(tab);
			INSERTIONS.remove(tab);
			modBus.post(event);
			var stacks = INSERTIONS.get(tab);
			if (stacks == null || stacks.isEmpty()) continue;
			net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(key).register(entries -> {
				for (ItemStack stack : stacks)
					entries.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
			});
		}
	}

	/** Convenience for {@code ItemLike} call sites. */
	public void accept(net.minecraft.world.level.ItemLike item, CreativeModeTab.TabVisibility visibility) {
		accept(new ItemStack(item), visibility);
	}

}
