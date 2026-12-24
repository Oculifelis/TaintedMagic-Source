package com.taintedmagic;

import com.taintedmagic.event.GearEvents;
import com.taintedmagic.item.GearItem;
import com.taintedmagic.item.SashItem;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The armor group (config {@code features.armor}): fortress sets, goggles, Voidwalker gear and Crimson Plating.
 * This class only loads when the group is on, so a switched-off group registers nothing.
 */
public final class TMArmor {
    // Warp, vis discount, self repair, damage wards, revealing and runic charge are all stack components, so each
    // piece is a plain GearItem and a datapack or recipe patch can retune it.
    public static final DeferredItem<GearItem> SHADOW_FORTRESS_HELMET = shadowFortress("helmet", ArmorType.HELMET);
    public static final DeferredItem<GearItem> SHADOW_FORTRESS_CHESTPLATE = shadowFortress("chestplate", ArmorType.CHESTPLATE);
    public static final DeferredItem<GearItem> SHADOW_FORTRESS_LEGGINGS = shadowFortress("leggings", ArmorType.LEGGINGS);
    public static final DeferredItem<GearItem> VOID_FORTRESS_HELMET = voidFortress("helmet", ArmorType.HELMET);
    public static final DeferredItem<GearItem> VOID_FORTRESS_CHESTPLATE = voidFortress("chestplate", ArmorType.CHESTPLATE);
    public static final DeferredItem<GearItem> VOID_FORTRESS_LEGGINGS = voidFortress("leggings", ArmorType.LEGGINGS);
    public static final DeferredItem<GearItem> WARPED_GOGGLES = gear("warped_goggles",
            p -> p.humanoidArmor(TMMaterials.WARPED_GOGGLES, ArmorType.HELMET).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<GearItem> VOID_GOGGLES = gear("void_goggles",
            p -> p.humanoidArmor(TMMaterials.VOID_GOGGLES, ArmorType.HELMET).rarity(Rarity.RARE));
    // Voidwalker boots: step assist, speed, jump, no fall damage. Plain attributes on top of the armour's own.
    public static final DeferredItem<GearItem> VOIDWALKER_BOOTS = gear("voidwalker_boots",
            p -> p.humanoidArmor(TMMaterials.VOIDWALKER, ArmorType.BOOTS).rarity(Rarity.EPIC));
    public static final DeferredItem<SashItem> VOIDWALKER_SASH = TMRegistry.tab(TMRegistry.ITEMS.registerItem("voidwalker_sash",
            SashItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> CRIMSON_PLATING = TMRegistry.item("crimson_plating", p -> p.rarity(Rarity.UNCOMMON));

    private TMArmor() {
    }

    /** Loads the class (which registers the items) and the armour events. */
    public static void init() {
        GearEvents.register();
    }

    private static DeferredItem<GearItem> gear(String name, UnaryOperator<Item.Properties> props) {
        return TMRegistry.tab(TMRegistry.ITEMS.registerItem(name, GearItem::new, props));
    }

    // Shadow Fortress: warp 5, 5% discount and a strong ward against magic, fire and blasts on every piece.
    private static DeferredItem<GearItem> shadowFortress(String piece, ArmorType type) {
        return gear("shadow_fortress_" + piece, p -> p.humanoidArmor(TMMaterials.SHADOW_FORTRESS, type).rarity(Rarity.EPIC));
    }

    // Void Fortress: warp 3, 5% discount, mends itself like void metal, lighter ward.
    private static DeferredItem<GearItem> voidFortress(String piece, ArmorType type) {
        return gear("void_fortress_" + piece, p -> p.humanoidArmor(TMMaterials.VOID_FORTRESS, type).rarity(Rarity.RARE));
    }
}
