package com.taintedmagic;

import com.leclowndu93150.thaumaturge.content.equipment.GearWarp;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.taintedmagic.item.GearItem;
import com.taintedmagic.item.SashItem;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.core.Holder;
import com.taintedmagic.item.GearArmorItem;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

import com.taintedmagic.event.GearEvents;

/**
 * The armor group (config {@code features.armor}): fortress sets, goggles, Voidwalker gear and Crimson Plating.
 * This class only loads when the group is on, so a switched-off group registers nothing.
 */
public final class TMArmor {
    // ---- armour (phase 3) -----------------------------------------------------------------------------------
    // Warp, vis discount, self repair, damage wards, revealing and runic charge are all stack components, so each
    // piece is a plain GearItem and a datapack or recipe patch can retune it.
    public static final DeferredItem<GearArmorItem> SHADOW_FORTRESS_HELMET = shadowFortress("helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<GearArmorItem> SHADOW_FORTRESS_CHESTPLATE = shadowFortress("chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<GearArmorItem> SHADOW_FORTRESS_LEGGINGS = shadowFortress("leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<GearArmorItem> VOID_FORTRESS_HELMET = voidFortress("helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<GearArmorItem> VOID_FORTRESS_CHESTPLATE = voidFortress("chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<GearArmorItem> VOID_FORTRESS_LEGGINGS = voidFortress("leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<GearArmorItem> WARPED_GOGGLES = armor("warped_goggles", TMMaterials.WARPED_GOGGLES,
            TMMaterials.WARPED_GOGGLES_DURABILITY, ArmorItem.Type.HELMET, p -> GearWarp.with(p, 1).rarity(Rarity.UNCOMMON)
            .component(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE));
    public static final DeferredItem<GearArmorItem> VOID_GOGGLES = armor("void_goggles", TMMaterials.VOID_GOGGLES,
            TMMaterials.VOID_GOGGLES_DURABILITY, ArmorItem.Type.HELMET, p -> GearWarp.with(p, 5).rarity(Rarity.RARE)
            .component(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE)
            .component(TMDataComponents.VIS_DISCOUNT.get(), 10).component(TMDataComponents.SELF_REPAIR.get(), 20));
    // Voidwalker boots: step assist, speed, jump, no fall damage. Plain attributes on top of the armour's own.
    public static final DeferredItem<GearArmorItem> VOIDWALKER_BOOTS = armor("voidwalker_boots", TMMaterials.VOIDWALKER,
            TMMaterials.VOIDWALKER_DURABILITY, ArmorItem.Type.BOOTS, p -> GearWarp.with(p, 5).rarity(Rarity.EPIC)
            .attributes(TMMaterials.armorAttributes(TMMaterials.VOIDWALKER, ArmorItem.Type.BOOTS)
                    .withModifierAdded(Attributes.STEP_HEIGHT, new AttributeModifier(TaintedMagic.id("voidwalker_step"), 0.4,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
                    .withModifierAdded(Attributes.MOVEMENT_SPEED, new AttributeModifier(TaintedMagic.id("voidwalker_speed"), 0.4,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET)
                    .withModifierAdded(Attributes.JUMP_STRENGTH, new AttributeModifier(TaintedMagic.id("voidwalker_jump"), 0.35,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
                    .withModifierAdded(Attributes.FALL_DAMAGE_MULTIPLIER, new AttributeModifier(TaintedMagic.id("voidwalker_fall"), -1.0,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.FEET))
            .component(TMDataComponents.VIS_DISCOUNT.get(), 5).component(TMDataComponents.SELF_REPAIR.get(), 20)
            .component(TMDataComponents.DAMAGE_WARD.get(), new TMDataComponents.DamageWard(0.02F, 0.02F, 0.02F)));
    public static final DeferredItem<SashItem> VOIDWALKER_SASH = TMRegistry.tab(TMRegistry.lazyItem("voidwalker_sash", SashItem::new,
            TMRegistry.props(p -> GearWarp.with(p, 2).stacksTo(1).rarity(Rarity.EPIC).component(TTDataComponents.RUNIC_CHARGE.get(), 20)
                    .component(TMDataComponents.SASH_SPEED.get(), true))));
    public static final DeferredItem<Item> CRIMSON_PLATING = TMRegistry.item("crimson_plating", p -> p.rarity(Rarity.UNCOMMON));

    private TMArmor() {
    }

    /** Loads the class (which registers the items) and the armour events. */
    public static void init() {
        GearEvents.register();
    }

    private static DeferredItem<GearArmorItem> armor(String name, Holder<ArmorMaterial> material, int durability, ArmorItem.Type type,
                                                     UnaryOperator<Item.Properties> props) {
        return TMRegistry.tab(TMRegistry.lazyItem(name, p -> new GearArmorItem(material, type, p),
                () -> props.apply(new Item.Properties().durability(type.getDurability(durability)))));
    }

    // Shadow Fortress: warp 5, 5% discount and a strong ward against magic, fire and blasts on every piece.
    private static DeferredItem<GearArmorItem> shadowFortress(String piece, ArmorItem.Type type) {
        return armor("shadow_fortress_" + piece, TMMaterials.SHADOW_FORTRESS, TMMaterials.SHADOW_FORTRESS_DURABILITY, type,
                p -> GearWarp.with(p, 5).rarity(Rarity.EPIC)
                .component(TMDataComponents.VIS_DISCOUNT.get(), 5)
                .component(TMDataComponents.DAMAGE_WARD.get(), new TMDataComponents.DamageWard(0.04F, 0.06F, 0.06F)));
    }

    // Void Fortress: warp 3, 5% discount, mends itself like void metal, lighter ward.
    private static DeferredItem<GearArmorItem> voidFortress(String piece, ArmorItem.Type type) {
        return armor("void_fortress_" + piece, TMMaterials.VOID_FORTRESS, TMMaterials.VOID_FORTRESS_DURABILITY, type,
                p -> GearWarp.with(p, 3).rarity(Rarity.RARE)
                .component(TMDataComponents.VIS_DISCOUNT.get(), 5).component(TMDataComponents.SELF_REPAIR.get(), 20)
                .component(TMDataComponents.DAMAGE_WARD.get(), new TMDataComponents.DamageWard(0.03F, 0.04F, 0.04F)));
    }
}
