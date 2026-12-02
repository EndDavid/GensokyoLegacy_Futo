package dev.xkmc.gensokyolegacy.content.item.character;

import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Touhou hats: plain equipable items (not armor) worn in the vanilla head
 * armor slot, plus the curios head slot when curios is present.
 */
public class TouhouHatItem extends Item implements Equipable, dev.emi.trinkets.api.Trinket {

	private final Supplier<Multimap<Attribute, AttributeModifier>> defaultModifiers = Suppliers.memoize(() -> {
		ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
		addModifiers(builder);
		return builder.build();
	});

	public TouhouHatItem(Properties properties) {
		super(properties.stacksTo(1));
		DispenserBlock.registerBehavior(this, ArmorItem.DISPENSE_ITEM_BEHAVIOR);
	}

	protected void addModifiers(ImmutableMultimap.Builder<Attribute, AttributeModifier> builder) {
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
		return slot == EquipmentSlot.HEAD ? defaultModifiers.get() : super.getDefaultAttributeModifiers(slot);
	}

	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
			net.minecraft.world.entity.EquipmentSlot slot, UUID id, ItemStack stack) {
		Multimap<Attribute, AttributeModifier> map = LinkedHashMultimap.create();
		defaultModifiers.get().forEach((attr, mod) ->
				map.put(attr, new AttributeModifier(id, mod.getName(), mod.getAmount(), mod.getOperation())));
		return map;
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.HEAD;
	}

	@Override
	public SoundEvent getEquipSound() {
		return SoundEvents.ARMOR_EQUIP_LEATHER;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		return swapWithEquipmentSlot(this, level, player, hand);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
		if (entity instanceof Player player && slotId == 39) tick(stack, level, player);
	}


	protected void tick(ItemStack stack, Level level, Player player) {
	}

	public boolean support(DyeColor color) {
		return false;
	}

	/**
	 * True when this hat is drawn from an item model's {@code HEAD} perspective instead of from a
	 * {@code ModelPart} layer. Upstream such a hat's {@code models/item/<name>.json} is a
	 * {@code forge:separate_transforms} model whose head perspective names the geometry file, and it
	 * is drawn the way vanilla draws any non-armor helmet-slot item.
	 *
	 * <p>Fabric has no {@code separate_transforms} loader, so the port splits the model in two
	 * instead: the real hat item keeps the flat inventory icon, and {@link #getHeadModelStack()}
	 * names a hidden holder item whose item model is the head geometry file — the same file, with
	 * the same {@code display.head} transform (see {@code strange_glasses_head} for the glasses).
	 *
	 * @see "doc/design/item/hats.md"
	 */
	public boolean isModeledHat() {
		return false;
	}

	/**
	 * The stack whose item model carries this hat's head geometry, or {@code null} when the hat draws
	 * its own item model. Only consulted for {@link #isModeledHat()} hats; the stack must resolve to
	 * upstream's head-perspective geometry, including its {@code display.head} transform.
	 */
	@Nullable
	public ItemStack getHeadModelStack() {
		return null;
	}

	@Nullable
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
		return null;
	}

	public DamageSource modifyDamageType(ItemStack stack, LivingEntity le, IDanmakuEntity danmaku, DamageSource type) {
		return type;
	}

	public void onHurtTarget(ItemStack head, DamageSource source, LivingEntity target) {
	}

	/**
	 * All hats worn by the entity: the vanilla head armor slot plus curios head slots.
	 */
	public static List<ItemStack> getEquippedHats(LivingEntity le) {
		List<ItemStack> ans = new ArrayList<>(2);
		ItemStack head = le.getItemBySlot(EquipmentSlot.HEAD);
		if (head.getItem() instanceof TouhouHatItem) ans.add(head);
		// Curios slots are deferred; only the vanilla head slot is scanned (see docs/04).
		return ans;
	}


	// --- Trinkets: worn in the hat slot; the tick path is the same one the vanilla head slot uses.
	@Override
	public boolean canEquip(ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
							net.minecraft.world.entity.LivingEntity entity) {
		return dev.xkmc.gensokyolegacy.compat.trinkets.GLTrinkets.HAT
				.equals(slot.inventory().getSlotType().getName());
	}

	@Override
	public void tick(ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
					 net.minecraft.world.entity.LivingEntity entity) {
		if (entity instanceof Player player) tick(stack, player.level(), player);
	}

	@Override
	public com.google.common.collect.Multimap<Attribute, AttributeModifier> getModifiers(
			ItemStack stack, dev.emi.trinkets.api.SlotReference slot,
			net.minecraft.world.entity.LivingEntity entity, UUID id) {
		return getAttributeModifiers(EquipmentSlot.HEAD, id, stack);
	}

}
