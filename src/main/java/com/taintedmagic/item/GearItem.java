package com.taintedmagic.item;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import com.leclowndu93150.thaumaturge.content.equipment.FortressArmorItem;
import com.taintedmagic.TMDataComponents;
import com.taintedmagic.event.GearEvents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Goggles-free gear, baubles, blades and tools. Everything they do is read from components on the stack (vis discount,
 * self repair, damage ward, Thaumaturge's warp/runic/revealing), so a datapack or a recipe patch can change any piece.
 * Armour pieces use {@link GearArmorItem}, which shares these helpers.
 */
public class GearItem extends Item implements IVisDiscountGear {
    public GearItem(Properties props) {
        super(props);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return visDiscount(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        selfRepair(stack, level, owner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        gearTooltip(stack, out);
    }

    static int visDiscount(ItemStack stack) {
        return stack.getOrDefault(TMDataComponents.VIS_DISCOUNT.get(), 0);
    }

    static void selfRepair(ItemStack stack, Level level, Entity owner) {
        if (level.isClientSide()) {
            return;
        }
        Integer every = stack.get(TMDataComponents.SELF_REPAIR.get());
        if (every != null && stack.isDamaged() && owner.tickCount % every == 0) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    static void gearTooltip(ItemStack stack, List<Component> out) {
        if (stack.is(GearEvents.FORTRESS_ARMOR)) {
            if (FortressArmorItem.hasGoggles(stack)) {
                out.add(Component.translatable("item.thaumaturge.goggles_revealing").withStyle(ChatFormatting.DARK_PURPLE));
            }
            int mask = FortressArmorItem.mask(stack);
            if (mask >= 0 && mask <= 2) {
                out.add(Component.translatable("item.thaumaturge.fortress_helm.mask." + mask).withStyle(ChatFormatting.GOLD));
            }
        }
        int discount = visDiscount(stack);
        if (discount > 0) {
            out.add(Component.translatable("tooltip.taintedmagic.vis_discount", discount).withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (stack.has(TMDataComponents.SELF_REPAIR.get())) {
            out.add(Component.translatable("tooltip.taintedmagic.self_repair").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
