package com.taintedmagic.item;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Armour and goggles. Same component-driven behaviour as {@link GearItem}, on a vanilla armour item. */
public class GearArmorItem extends ArmorItem implements IVisDiscountGear {
    public GearArmorItem(Holder<ArmorMaterial> material, Type type, Properties props) {
        super(material, type, props);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return GearItem.visDiscount(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        GearItem.selfRepair(stack, level, owner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        GearItem.gearTooltip(stack, out);
    }
}
