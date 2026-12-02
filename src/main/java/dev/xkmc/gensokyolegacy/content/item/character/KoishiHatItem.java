package dev.xkmc.gensokyolegacy.content.item.character;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2library.base.effects.EffectUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class KoishiHatItem extends TouhouHatItem {

	private ItemStack headModel;

	public KoishiHatItem(Properties properties) {
		super(properties);
	}

	@Override
	public SoundEvent getEquipSound() {
		return SoundEvents.ARMOR_EQUIP_IRON;
	}

	@Override
	public boolean isModeledHat() {
		return true;
	}

	/**
	 * Upstream drew this hat's head from the {@code HEAD} perspective of its
	 * {@code separate_transforms} item model, i.e. {@code custom/koishi_hat_head}. That loader does
	 * not exist on Fabric, so the geometry is carried by the hidden {@code koishi_hat_head} item
	 * (whose item model is just that file) while the real hat keeps the flat icon.
	 */
	@Override
	public @Nullable ItemStack getHeadModelStack() {
		if (headModel == null) headModel = new ItemStack(GLItems.KOISHI_HAT_HEAD.get());
		return headModel;
	}

	@Override
	protected void tick(ItemStack stack, Level level, Player player) {
		if (player.getCooldowns().isOnCooldown(this)) return;
		EffectUtil.refreshEffect(player, new MobEffectInstance(GLEffects.UNCONSCIOUS.get(), 40, 0,
				true, true), EffectUtil.AddReason.SELF, player);
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.KOISHI_HAT_LORE.get());
	}

	@Override
	public boolean support(DyeColor color) {
		return color == DyeColor.RED || color == DyeColor.BLUE;
	}

}
